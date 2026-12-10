/* ==========================================================================
   UniConnect - js/pages/notices.js
   Academic notices (announcements). Everyone reads; teachers and admins post;
   the author or an admin edits/deletes; admins pin. Also registered as admin-notices.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;
  var AUDIENCES = { ADMIN: ['ALL', 'STUDENTS', 'TEACHERS', 'DEPARTMENT'], TEACHER: ['STUDENTS', 'DEPARTMENT'] };
  var AUDIENCE_LABEL = { ALL: 'Everyone', STUDENTS: 'Students', TEACHERS: 'Teachers', DEPARTMENT: 'One department' };

  function editor(user, existing) {
    var audienceOptions = AUDIENCES[user.role].map(function (a) { return { value: a, label: AUDIENCE_LABEL[a] }; });
    var title = ui.field({ name: 'title', label: 'Title', required: true, maxlength: 120, value: existing && existing.title });
    var body = ui.field({ name: 'body', label: 'Notice', as: 'textarea', required: true, rows: 6, maxlength: 2000, value: existing && existing.body });
    var audience = ui.field({ name: 'audience', label: 'Who should see it', as: 'select', options: audienceOptions, value: existing && existing.audience });
    var dept = ui.field({ name: 'departmentCode', label: 'Department code (for "One department")', hint: 'For example CSE or EEE.',
      maxlength: 10, value: (existing && existing.departmentCode) || (user.role === 'TEACHER' ? user.department : '') });
    var pin = h('input', { type: 'checkbox', id: ui.nextId('pin'), class: 'check' });
    if (existing && existing.pinned) pin.checked = true;
    var extra = user.role === 'ADMIN' && !existing
      ? h('div', { class: 'field' }, h('label', null, pin, ' Pin to the top')) : null;
    return kit.formModal({ title: existing ? 'Edit notice' : 'Post a notice', wide: true, submitLabel: existing ? 'Save changes' : 'Post notice',
      fields: { title: title, body: body, audience: audience, departmentCode: dept }, extra: extra,
      onSubmit: function () {
        var payload = { title: title.input.value.trim(), body: body.input.value.trim(), audience: audience.input.value,
          departmentCode: dept.input.value.trim().toUpperCase(), pinned: pin.checked };
        var errors = {};
        if (!payload.title) errors.title = 'Enter a title.';
        if (!payload.body) errors.body = 'Write the notice.';
        if (payload.audience === 'DEPARTMENT' && !payload.departmentCode) errors.departmentCode = 'Enter the department code.';
        if (Object.keys(errors).length) throw kit.invalid(errors);
        return existing ? UC.api.put('/api/announcements/' + existing.id, payload) : UC.api.post('/api/announcements', payload);
      } });
  }

  function noticeCard(n, user, reload) {
    var canManage = user.role === 'ADMIN' || n.authorId === user.id;
    var actions = [];
    if (user.role === 'ADMIN') {
      actions.push(h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
        UC.api.post('/api/announcements/' + n.id + '/pin', { pinned: !n.pinned }).then(function () {
          ui.toast(n.pinned ? 'Notice unpinned.' : 'Notice pinned.', 'success'); reload();
        }, kit.fail);
      } }, n.pinned ? 'Unpin' : 'Pin'));
    }
    if (canManage && user.role !== 'STUDENT') {
      actions.push(h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
        editor(user, n).closed.then(function (ok) { if (ok) { ui.toast('Notice updated.', 'success'); reload(); } });
      } }, 'Edit'));
      actions.push(h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
        kit.act({ title: 'Delete this notice?', message: 'This cannot be undone.', confirmLabel: 'Delete', danger: true },
          function () { return UC.api.del('/api/announcements/' + n.id); }, 'Notice deleted.').then(function (ok) { if (ok) reload(); });
      } }, 'Delete'));
    }
    var card = h('article', { class: 'card' + (n.pinned ? ' card--pinned' : '') + (!n.read ? ' card--unread' : '') },
      h('div', { class: 'card__header' },
        h('h2', { class: 'card__title' }, n.pinned ? h('span', { class: 'pin-mark', title: 'Pinned' }, 'Pinned - ') : null, n.title),
        !n.read ? h('span', { class: 'pill pill--static' }, 'New') : null),
      h('p', { class: 'list__meta' }, n.authorName + ' - ' + UC.fmt.dateTime(n.createdAt) + ' - ' + AUDIENCE_LABEL[n.audience] +
        (n.departmentCode ? ' (' + n.departmentCode + ')' : '')),
      h('p', null, n.body),
      actions.length ? h('div', { class: 'card__footer' }, actions) : null);
    if (!n.read) {
      UC.api.post('/api/announcements/' + n.id + '/read').then(function () { UC.app.refreshBadge(); }, function () { return null; });
    }
    return card;
  }

  function render(container, ctx) {
    var user = ctx.user;
    var query = ui.field({ name: 'q', label: 'Search notices', type: 'search', placeholder: 'Title or text' });
    var unreadOnly = h('input', { type: 'checkbox', class: 'check', id: ui.nextId('unread') });
    var list = h('div', { class: 'stack', aria: { live: 'polite' } }, ui.skeleton(3));
    var actions = user.role === 'STUDENT' ? [] : [h('button', { type: 'button', class: 'btn btn--primary', onclick: function () {
      editor(user).closed.then(function (ok) { if (ok) { ui.toast('Notice posted.', 'success'); load(); } });
    } }, 'Post notice')];
    container.appendChild(ui.pageHead('Academic notices', 'Announcements from teachers and administration. Pinned notices come first.', actions));
    container.appendChild(h('form', { class: 'card form-row form-row--2', role: 'search', onsubmit: function (e) { e.preventDefault(); load(); } },
      query.el, h('div', { class: 'field' }, h('label', null, unreadOnly, ' Show unread only'))));
    container.appendChild(list);

    function load() {
      var params = {};
      if (query.input.value.trim()) params.q = query.input.value.trim();
      if (unreadOnly.checked) params.unreadOnly = true;
      return UC.api.get('/api/announcements', params).then(function (items) {
        UC.dom.clear(list);
        if (!items.length) { list.appendChild(ui.emptyState('no-notices', 'No notices found', 'Try a different search, or check back later.')); return; }
        items.forEach(function (n) { list.appendChild(noticeCard(n, user, load)); });
      }, function (err) { UC.dom.clear(list); list.appendChild(ui.errorState(err, load)); });
    }
    query.input.addEventListener('input', kit.debounce(load, 250));
    unreadOnly.addEventListener('change', load);
    return load();
  }

  UC.pages.register('notices', { roles: null, title: 'Notices', render: render });
  UC.pages.register('admin-notices', { roles: ['ADMIN'], title: 'Notices', render: render });
})();
