/* ==========================================================================
   UniConnect - js/pages/inbox.js
   Academic inquiries: thread list, thread view with replies, and (students) a new-inquiry form.
   Routes: #/inbox and #/inbox/:id. #/inbox?to=<teacherId> opens the new-inquiry form.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;

  function otherName(t, user) { return user.role === 'STUDENT' ? t.teacherName : t.studentName; }

  function threadRow(t, user, active) {
    var last = t.messages.length ? t.messages[t.messages.length - 1] : null;
    return h('li', { class: 'list__item' + (t.unread ? ' is-unread' : '') },
      ui.avatar(otherName(t, user)),
      h('div', { class: 'list__main' },
        h('a', { class: 'list__title', href: '#/inbox/' + t.id, aria: { current: active ? 'true' : null } }, t.subject),
        h('div', { class: 'list__meta' }, otherName(t, user) + (last ? ' - ' + UC.fmt.dateTime(last.sentAt) : '')),
        last ? h('div', { class: 'list__meta' }, last.body.length > 70 ? last.body.slice(0, 70) + '...' : last.body) : null),
      t.unread ? h('span', { class: 'pill pill--static' }, 'New') : null);
  }

  function newInquiry(preselect, onDone) {
    var teacher = ui.field({ name: 'teacherId', label: 'Teacher', as: 'select', required: true, options: [{ value: '', label: 'Loading teachers...' }] });
    var subject = ui.field({ name: 'subject', label: 'Subject', required: true, maxlength: 120 });
    var body = ui.field({ name: 'body', label: 'Your question', as: 'textarea', required: true, maxlength: 1000 });
    UC.api.get('/api/teachers').then(function (list) {
      UC.dom.clear(teacher.input);
      teacher.input.appendChild(h('option', { value: '' }, 'Choose a teacher'));
      list.forEach(function (t) { teacher.input.appendChild(h('option', { value: t.id }, t.name + ' (' + t.department + ')')); });
      if (preselect) teacher.input.value = String(preselect);
    }, kit.fail);
    return kit.formModal({ title: 'New inquiry', fields: { teacherId: teacher, subject: subject, body: body }, submitLabel: 'Send inquiry',
      onSubmit: function () {
        var errors = {};
        if (!teacher.input.value) errors.teacherId = 'Choose a teacher.';
        if (!subject.input.value.trim()) errors.subject = 'Enter a subject.';
        if (!body.input.value.trim()) errors.body = 'Write your question.';
        if (Object.keys(errors).length) throw kit.invalid(errors);
        return UC.api.post('/api/messages', { teacherId: Number(teacher.input.value), subject: subject.input.value.trim(), body: body.input.value.trim() });
      } }).closed.then(function (thread) { if (thread && thread.id) onDone(thread); });
  }

  function threadView(thread, user, reload) {
    var reply = ui.field({ name: 'body', label: 'Reply', as: 'textarea', required: true, maxlength: 1000 });
    var send = h('button', { type: 'submit', class: 'btn btn--primary' }, 'Send reply');
    var form = h('form', { class: 'form', novalidate: true, onsubmit: function (e) {
      e.preventDefault();
      if (!reply.input.value.trim()) { reply.setError('Write a message first.'); return; }
      ui.setLoading(send, true, 'Sending...');
      UC.api.post('/api/messages/' + thread.id + '/reply', { body: reply.input.value.trim() }).then(function () {
        reload();
      }, function (err) { ui.setLoading(send, false); ui.showFieldErrors({ body: reply }, err.fields); if (!err.fields) kit.fail(err); });
    } }, reply.el, send);
    return h('section', { class: 'card stack' },
      h('h2', { class: 'card__title' }, thread.subject),
      h('p', { class: 'muted' }, 'Conversation between ' + thread.studentName + ' and ' + thread.teacherName),
      h('ul', { class: 'list', aria: { label: 'Messages' } }, thread.messages.map(function (m) {
        var mine = m.senderId === user.id;
        return h('li', { class: 'list__item' + (mine ? '' : ' is-unread') }, ui.avatar(m.senderName),
          h('div', { class: 'list__main' },
            h('p', { class: 'list__title' }, mine ? 'You' : m.senderName),
            h('div', { class: 'list__meta' }, UC.fmt.dateTime(m.sentAt)),
            h('p', null, m.body)));
      })), form);
  }

  function render(container, ctx) {
    var user = ctx.user;
    var listBox = h('div', null, ui.skeleton(3));
    var detail = h('div', { class: 'stack' });
    var actions = user.role === 'STUDENT'
      ? [h('button', { type: 'button', class: 'btn btn--primary', onclick: function () { start(); } }, 'New inquiry')] : [];
    container.appendChild(ui.pageHead('Inbox', 'Academic inquiries and replies.', actions));
    container.appendChild(h('div', { class: 'layout-sidebar' }, detail, h('div', null, listBox)));

    function start(to) {
      newInquiry(to, function (t) { UC.app.navigate('/inbox/' + t.id); });
    }

    function showDetail() {
      UC.dom.clear(detail);
      if (!ctx.params.id) {
        detail.appendChild(ui.emptyState('no-messages', 'Select a conversation',
          user.role === 'STUDENT' ? 'Open a thread, or start a new inquiry for a teacher.' : 'Open a thread to read and reply.'));
        return Promise.resolve();
      }
      return UC.api.get('/api/messages/' + encodeURIComponent(ctx.params.id)).then(function (t) {
        detail.appendChild(threadView(t, user, function () { return Promise.all([showDetail(), loadList()]); }));
      }, function (err) { detail.appendChild(ui.errorState(err, showDetail)); });
    }

    function loadList() {
      return UC.api.get('/api/messages').then(function (items) {
        UC.dom.clear(listBox);
        if (!items.length) { listBox.appendChild(h('p', { class: 'muted' }, 'No conversations yet.')); return; }
        listBox.appendChild(h('section', { class: 'card card--flush' }, h('ul', { class: 'list', aria: { label: 'Conversations' } },
          items.map(function (t) { return threadRow(t, user, String(t.id) === String(ctx.params.id)); }))));
      }, function (err) { UC.dom.clear(listBox); listBox.appendChild(ui.errorState(err, loadList)); });
    }

    return showDetail().then(loadList).then(function () {
      if (user.role === 'STUDENT' && ctx.query && ctx.query.to) start(ctx.query.to);
    });
  }

  UC.pages.register('inbox', { roles: ['STUDENT', 'TEACHER'], title: 'Inbox', render: render });
})();
