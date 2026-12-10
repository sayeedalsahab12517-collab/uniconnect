/* ==========================================================================
   UniConnect - js/pages/schedule.js
   Teacher: manage the weekly class timetable shown on the public profile.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;
  var DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
  var DAY_OPTIONS = DAYS.map(function (d) { return { value: d, label: d.charAt(0) + d.slice(1).toLowerCase() }; });

  function entryForm(existing) {
    var day = ui.field({ name: 'dayOfWeek', label: 'Day', as: 'select', required: true, options: DAY_OPTIONS, value: existing && existing.dayOfWeek });
    var start = ui.field({ name: 'start', label: 'Start', type: 'time', required: true, value: existing && existing.start });
    var end = ui.field({ name: 'end', label: 'End', type: 'time', required: true, value: existing && existing.end });
    var course = ui.field({ name: 'courseCode', label: 'Course code', required: true, maxlength: 12, value: existing && existing.courseCode });
    var room = ui.field({ name: 'room', label: 'Room', required: true, maxlength: 20, value: existing && existing.room });
    return kit.formModal({ title: existing ? 'Edit class' : 'Add class', submitLabel: existing ? 'Save changes' : 'Add class',
      fields: { dayOfWeek: day, start: start, end: end, courseCode: course, room: room },
      onSubmit: function () {
        var errors = {};
        if (!start.input.value) errors.start = 'Choose a start time.';
        if (!end.input.value) errors.end = 'Choose an end time.';
        if (!errors.start && !errors.end && end.input.value <= start.input.value) errors.end = 'End must be after the start.';
        if (!course.input.value.trim()) errors.courseCode = 'Enter the course code.';
        if (!room.input.value.trim()) errors.room = 'Enter the room.';
        if (Object.keys(errors).length) throw kit.invalid(errors);
        var payload = { dayOfWeek: day.input.value, start: start.input.value, end: end.input.value,
          courseCode: course.input.value.trim().toUpperCase(), room: room.input.value.trim() };
        return existing ? UC.api.put('/api/teacher/schedule/' + existing.id, payload) : UC.api.post('/api/teacher/schedule', payload);
      } });
  }

  function render(container) {
    var list = h('div', { aria: { live: 'polite' } }, ui.skeleton(3));
    container.appendChild(ui.pageHead('Class schedule', 'Your weekly classes, shown on your faculty profile.', [
      h('button', { type: 'button', class: 'btn btn--primary', onclick: function () {
        entryForm().closed.then(function (ok) { if (ok) { ui.toast('Class added.', 'success'); load(); } });
      } }, 'Add class')]));
    container.appendChild(list);

    function load() {
      return UC.api.get('/api/teacher/schedule').then(function (items) {
        UC.dom.clear(list);
        if (!items.length) { list.appendChild(ui.emptyState('no-appointments', 'No classes yet', 'Add your classes so students know when you teach.')); return; }
        var sorted = items.slice().sort(function (a, b) { return DAYS.indexOf(a.dayOfWeek) - DAYS.indexOf(b.dayOfWeek) || a.start.localeCompare(b.start); });
        list.appendChild(h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
          h('caption', { class: 'visually-hidden' }, 'Your class schedule'),
          h('thead', null, h('tr', null, ['Day', 'Time', 'Course', 'Room', 'Actions'].map(function (c) { return h('th', { scope: 'col' }, c); }))),
          h('tbody', null, sorted.map(function (e) {
            return h('tr', null,
              h('td', { 'data-label': 'Day' }, e.dayOfWeek.charAt(0) + e.dayOfWeek.slice(1).toLowerCase()),
              h('td', { 'data-label': 'Time' }, UC.fmt.timeRange(e.start, e.end)),
              h('td', { 'data-label': 'Course' }, e.courseCode),
              h('td', { 'data-label': 'Room' }, e.room),
              h('td', { class: 'col-actions', 'data-label': 'Actions' },
                h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
                  entryForm(e).closed.then(function (ok) { if (ok) { ui.toast('Class updated.', 'success'); load(); } });
                } }, 'Edit'),
                h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
                  kit.act({ title: 'Delete this class?', message: e.courseCode + ' on ' + e.dayOfWeek.toLowerCase(), confirmLabel: 'Delete', danger: true },
                    function () { return UC.api.del('/api/teacher/schedule/' + e.id); }, 'Class deleted.').then(function (ok) { if (ok) load(); });
                } }, 'Delete')));
          })))));
      }, function (err) { UC.dom.clear(list); list.appendChild(ui.errorState(err, load)); });
    }
    return load();
  }

  UC.pages.register('schedule', { roles: ['TEACHER'], title: 'Class schedule', render: render });
})();
