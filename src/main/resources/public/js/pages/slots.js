/* ==========================================================================
   UniConnect - js/pages/slots.js
   Teacher: add, edit, block and delete consultation slots.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;

  function slotForm(existing) {
    var date = ui.field({ name: 'date', label: 'Date', type: 'date', required: true, min: kit.todayISO(), value: existing && existing.date });
    var start = ui.field({ name: 'start', label: 'Start', type: 'time', required: true, value: existing && existing.start });
    var end = ui.field({ name: 'end', label: 'End', type: 'time', required: true, value: existing && existing.end });
    var fields = { date: date, start: start, end: end };
    var status = null;
    if (existing && existing.status !== 'BOOKED') {
      status = ui.field({ name: 'status', label: 'Availability', as: 'select', value: existing.status,
        options: [{ value: 'AVAILABLE', label: 'Available' }, { value: 'BLOCKED', label: 'Blocked (hidden from students)' }] });
      fields.status = status;
    }
    return kit.formModal({ title: existing ? 'Edit slot' : 'Add consultation slot', fields: fields, submitLabel: existing ? 'Save changes' : 'Add slot',
      onSubmit: function () {
        var errors = {};
        if (!date.input.value) errors.date = 'Choose a date.';
        if (!start.input.value) errors.start = 'Choose a start time.';
        if (!end.input.value) errors.end = 'Choose an end time.';
        if (!errors.start && !errors.end && end.input.value <= start.input.value) errors.end = 'End must be after the start.';
        if (Object.keys(errors).length) throw kit.invalid(errors);
        var payload = { date: date.input.value, start: start.input.value, end: end.input.value };
        if (status) payload.status = status.input.value;
        return existing ? UC.api.put('/api/teacher/slots/' + existing.id, payload) : UC.api.post('/api/teacher/slots', payload);
      } });
  }

  function render(container) {
    var list = h('div', { aria: { live: 'polite' } }, ui.skeleton(3));
    container.appendChild(ui.pageHead('Consultation slots', 'Times when students can request a meeting with you.', [
      h('button', { type: 'button', class: 'btn btn--primary', onclick: function () {
        slotForm().closed.then(function (ok) { if (ok) { ui.toast('Slot added.', 'success'); load(); } });
      } }, 'Add slot')]));
    container.appendChild(list);

    function load() {
      return UC.api.get('/api/teacher/slots').then(function (slots) {
        UC.dom.clear(list);
        if (!slots.length) { list.appendChild(ui.emptyState('no-appointments', 'No slots yet', 'Add your first consultation slot so students can book you.')); return; }
        var sorted = slots.slice().sort(function (a, b) { return (a.date + a.start).localeCompare(b.date + b.start); });
        list.appendChild(h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
          h('caption', { class: 'visually-hidden' }, 'Your consultation slots'),
          h('thead', null, h('tr', null, ['Date', 'Time', 'Status', 'Actions'].map(function (c) { return h('th', { scope: 'col' }, c); }))),
          h('tbody', null, sorted.map(function (s) {
            var booked = s.status === 'BOOKED';
            return h('tr', null,
              h('td', { 'data-label': 'Date' }, UC.fmt.date(s.date)),
              h('td', { 'data-label': 'Time' }, UC.fmt.timeRange(s.start, s.end)),
              h('td', { 'data-label': 'Status' }, ui.badge(s.status)),
              h('td', { class: 'col-actions', 'data-label': 'Actions' },
                h('button', { type: 'button', class: 'btn btn--ghost btn--sm', disabled: booked, onclick: function () {
                  slotForm(s).closed.then(function (ok) { if (ok) { ui.toast('Slot updated.', 'success'); load(); } });
                } }, 'Edit'),
                h('button', { type: 'button', class: 'btn btn--ghost btn--sm', disabled: booked, onclick: function () {
                  kit.act({ title: 'Delete this slot?', message: UC.fmt.slot(s), confirmLabel: 'Delete', danger: true },
                    function () { return UC.api.del('/api/teacher/slots/' + s.id); }, 'Slot deleted.').then(function (ok) { if (ok) load(); });
                } }, 'Delete')));
          })))));
      }, function (err) { UC.dom.clear(list); list.appendChild(ui.errorState(err, load)); });
    }
    return load();
  }

  UC.pages.register('slots', { roles: ['TEACHER'], title: 'Consultation slots', render: render });
})();
