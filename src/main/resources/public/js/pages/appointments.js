/* ==========================================================================
   UniConnect - js/pages/appointments.js
   Students: "My appointments" (cancel, accept/decline a proposed time).
   Teachers: the request queue (approve, reject with note, propose another time).
   Both can download their history as CSV.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;
  var FILTERS = [{ value: '', label: 'All' }, { value: 'PENDING', label: 'Pending' }, { value: 'APPROVED', label: 'Approved' },
    { value: 'RESCHEDULE_PROPOSED', label: 'New time proposed' }, { value: 'REJECTED', label: 'Rejected' },
    { value: 'CANCELLED', label: 'Cancelled' }, { value: 'COMPLETED', label: 'Completed' }];

  function cell(label, content) { return h('td', { 'data-label': label }, content); }

  function button(label, cls, fn) { return h('button', { type: 'button', class: 'btn btn--sm ' + cls, onclick: fn }, label); }

  /* ----- student actions ----- */
  function studentActions(a, reload) {
    var out = [];
    if (a.status === 'PENDING' || a.status === 'APPROVED') {
      out.push(button('Cancel', 'btn--danger', function () {
        kit.act({ title: 'Cancel this appointment?', message: 'The teacher will be notified.', confirmLabel: 'Cancel appointment', danger: true },
          function () { return UC.api.post('/api/appointments/' + a.id + '/cancel'); }, 'Appointment cancelled.').then(function (ok) { if (ok) reload(); });
      }));
    }
    if (a.status === 'RESCHEDULE_PROPOSED') {
      out.push(button('Accept new time', 'btn--primary', function () {
        UC.api.post('/api/appointments/' + a.id + '/accept-proposal').then(function () {
          ui.toast('New time accepted.', 'success'); reload();
        }, kit.fail);
      }));
      out.push(button('Decline', 'btn--secondary', function () {
        kit.act({ title: 'Decline the proposed time?', message: 'The appointment will be cancelled.', confirmLabel: 'Decline', danger: true },
          function () { return UC.api.post('/api/appointments/' + a.id + '/decline-proposal'); }, 'Proposal declined.').then(function (ok) { if (ok) reload(); });
      }));
    }
    return out;
  }

  /* ----- teacher actions ----- */
  function rejectModal(a) {
    var note = ui.field({ name: 'note', label: 'Reason for rejecting', as: 'textarea', required: true, maxlength: 300 });
    return kit.formModal({ title: 'Reject request', fields: { note: note }, danger: true, submitLabel: 'Reject request',
      onSubmit: function () {
        if (!note.input.value.trim()) throw kit.invalid({ note: 'Please add a short reason.' });
        return UC.api.post('/api/appointments/' + a.id + '/reject', { note: note.input.value.trim() });
      } });
  }

  function proposeModal(a) {
    var slotField = ui.field({ name: 'slotId', label: 'New consultation slot', as: 'select', required: true,
      options: [{ value: '', label: 'Loading your free slots...' }] });
    var note = ui.field({ name: 'note', label: 'Message to the student', as: 'textarea', maxlength: 300 });
    UC.api.get('/api/teacher/slots').then(function (slots) {
      var free = slots.filter(function (s) { return s.status === 'AVAILABLE' && s.id !== a.slot.id && s.date >= kit.todayISO(); });
      UC.dom.clear(slotField.input);
      slotField.input.appendChild(h('option', { value: '' }, free.length ? 'Choose a slot' : 'You have no other free slots'));
      free.forEach(function (s) { slotField.input.appendChild(h('option', { value: s.id }, UC.fmt.slot(s))); });
    }, kit.fail);
    return kit.formModal({ title: 'Propose another time', fields: { slotId: slotField, note: note }, submitLabel: 'Send proposal',
      onSubmit: function () {
        if (!slotField.input.value) throw kit.invalid({ slotId: 'Choose one of your free slots.' });
        return UC.api.post('/api/appointments/' + a.id + '/propose', { slotId: Number(slotField.input.value), note: note.input.value.trim() });
      } });
  }

  function teacherActions(a, reload) {
    if (a.status !== 'PENDING') return [];
    var done = function (msg) { return function (ok) { if (ok) { ui.toast(msg, 'success'); reload(); } }; };
    return [
      button('Approve', 'btn--primary', function () {
        UC.api.post('/api/appointments/' + a.id + '/approve').then(function () { ui.toast('Appointment approved.', 'success'); reload(); }, kit.fail);
      }),
      button('Propose time', 'btn--secondary', function () { proposeModal(a).closed.then(done('Proposal sent.')); }),
      button('Reject', 'btn--danger', function () { rejectModal(a).closed.then(done('Request rejected.')); })
    ];
  }

  function table(list, role, reload) {
    var who = role === 'STUDENT' ? 'Teacher' : 'Student';
    return h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
      h('caption', { class: 'visually-hidden' }, 'Appointments'),
      h('thead', null, h('tr', null, [who, 'When', 'Purpose', 'Status', 'Actions'].map(function (c) { return h('th', { scope: 'col' }, c); }))),
      h('tbody', null, list.map(function (a) {
        var note = a.teacherNote ? h('div', { class: 'list__meta' }, 'Note: ' + a.teacherNote) : null;
        var proposed = a.proposedSlot ? h('div', { class: 'list__meta' }, 'Proposed: ' + UC.fmt.slot(a.proposedSlot)) : null;
        return h('tr', null,
          cell(who, role === 'STUDENT' ? a.teacherName : a.studentName),
          cell('When', h('span', null, UC.fmt.slot(a.slot), proposed)),
          cell('Purpose', h('span', null, a.purpose, note)),
          cell('Status', ui.badge(a.status, a.statusLabel)),
          h('td', { class: 'col-actions', 'data-label': 'Actions' }, role === 'STUDENT' ? studentActions(a, reload) : teacherActions(a, reload)));
      }))));
  }

  function render(container, ctx) {
    var role = ctx.user.role;
    var status = '';
    var list = h('div', { aria: { live: 'polite' } }, ui.skeleton(3));
    var csv = h('a', { class: 'btn btn--secondary', href: '/api/appointments/export.csv', download: 'appointments.csv' }, 'Download CSV');
    var pills = kit.pills(FILTERS, '', function (v) { status = v; load(); }, 'Filter by status');

    container.appendChild(ui.pageHead(role === 'STUDENT' ? 'My appointments' : 'Appointment requests',
      role === 'STUDENT' ? 'Your requests, their status and history.' : 'Requests from students, newest first.', [csv]));
    container.appendChild(pills.el);
    container.appendChild(list);

    function load() {
      return UC.api.get('/api/appointments/mine', status ? { status: status } : undefined).then(function (items) {
        UC.dom.clear(list);
        if (!items.length) {
          list.appendChild(ui.emptyState('no-appointments', 'No appointments here',
            role === 'STUDENT' ? 'Find a teacher in the directory and request a consultation slot.' : 'New requests will appear here.',
            role === 'STUDENT' ? h('a', { class: 'btn btn--primary', href: '#/directory' }, 'Find a teacher') : null));
          return;
        }
        list.appendChild(table(items, role, load));
        UC.app.refreshBadge();
      }, function (err) { UC.dom.clear(list); list.appendChild(ui.errorState(err, load)); });
    }
    return load();
  }

  UC.pages.register('appointments', { roles: ['STUDENT', 'TEACHER'], title: 'Appointments', render: render });
})();
