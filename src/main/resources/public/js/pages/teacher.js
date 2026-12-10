/* ==========================================================================
   UniConnect - js/pages/teacher.js
   One teacher: profile, class schedule and the consultation slot picker. Students can book a slot.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;
  var DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

  function scheduleTable(entries) {
    if (!entries.length) return h('p', { class: 'muted' }, 'No class schedule has been published yet.');
    var sorted = entries.slice().sort(function (a, b) {
      return DAYS.indexOf(a.dayOfWeek) - DAYS.indexOf(b.dayOfWeek) || a.start.localeCompare(b.start);
    });
    return h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
      h('caption', null, 'Weekly class schedule'),
      h('thead', null, h('tr', null, ['Day', 'Time', 'Course', 'Room'].map(function (c) { return h('th', { scope: 'col' }, c); }))),
      h('tbody', null, sorted.map(function (e) {
        return h('tr', null,
          h('td', { 'data-label': 'Day' }, e.dayOfWeek.charAt(0) + e.dayOfWeek.slice(1).toLowerCase()),
          h('td', { 'data-label': 'Time' }, UC.fmt.timeRange(e.start, e.end)),
          h('td', { 'data-label': 'Course' }, e.courseCode),
          h('td', { 'data-label': 'Room' }, e.room));
      }))));
  }

  function bookModal(teacher, slot) {
    var purpose = ui.field({ name: 'purpose', label: 'Purpose of the meeting', as: 'textarea', required: true, maxlength: 300,
      hint: 'A short reason helps the teacher prepare.' });
    return kit.formModal({
      title: 'Request an appointment',
      fields: { purpose: purpose },
      intro: h('p', null, 'With ', h('strong', null, teacher.name), ' on ', h('strong', null, UC.fmt.slot(slot)), '.'),
      submitLabel: 'Send request',
      onSubmit: function () {
        if (!purpose.input.value.trim()) throw kit.invalid({ purpose: 'Please describe why you want to meet.' });
        return UC.api.post('/api/appointments', { slotId: slot.id, purpose: purpose.input.value.trim() });
      }
    });
  }

  function slotPicker(data, canBook, reload) {
    var slots = data.slots;
    if (!slots.length) return h('p', { class: 'muted' }, 'No consultation slots in the next 30 days.');
    var groups = kit.groupBy(slots.slice().sort(function (a, b) { return (a.date + a.start).localeCompare(b.date + b.start); }),
      function (s) { return s.date; });
    return h('div', { class: 'stack' }, groups.map(function (g) {
      return h('div', null,
        h('h3', { class: 'card__title' }, UC.fmt.date(g[0])),
        h('div', { class: 'slot-grid' }, g[1].map(function (s) {
          var open = s.status === 'AVAILABLE';
          var btn = h('button', { type: 'button', class: 'slot-btn', disabled: !open || !canBook,
            title: open ? 'Request this slot' : 'Already booked',
            aria: { label: UC.fmt.slot(s) + (open ? '' : ' (booked)') },
            onclick: function () {
              bookModal(data.teacher, s).closed.then(function (done) {
                if (done) { UC.ui.toast('Request sent. You will be notified when the teacher responds.', 'success'); reload(); }
              });
            } }, UC.fmt.timeRange(s.start, s.end));
          return btn;
        })));
    }));
  }

  function render(container, ctx) {
    var id = ctx.params.id;
    var body = h('div', { class: 'stack' }, ui.skeleton(3));
    container.appendChild(body);

    function load() {
      return UC.api.get('/api/teachers/' + encodeURIComponent(id)).then(function (data) {
        var t = data.teacher;
        UC.dom.clear(body);
        body.appendChild(ui.pageHead(t.name, t.designation + ' - ' + data.departmentName, [
          h('a', { class: 'btn btn--secondary', href: '#/directory' }, 'Back to directory'),
          ctx.user.role === 'STUDENT' ? h('a', { class: 'btn btn--primary', href: '#/inbox?to=' + t.id }, 'Send an inquiry') : null
        ]));
        body.appendChild(h('section', { class: 'card' },
          h('h2', { class: 'card__title' }, 'About'),
          t.headOfDepartment ? h('span', { class: 'pill pill--gold pill--static' }, 'Head of department') : null,
          h('p', null, t.bio || 'This teacher has not added a biography yet.'),
          h('p', { class: 'muted' }, 'Office: ' + (t.office || 'not listed') + ' - Employee ID: ' + t.employeeId)));
        body.appendChild(h('section', { class: 'stack' }, h('h2', null, 'Consultation slots'),
          h('p', { class: 'muted' }, ctx.user.role === 'STUDENT'
            ? 'Choose a free slot to request an appointment.' : 'Only students can request appointments.'),
          slotPicker(data, ctx.user.role === 'STUDENT', load)));
        body.appendChild(h('section', { class: 'stack' }, h('h2', null, 'Class schedule'), scheduleTable(data.schedule)));
      }, function (err) { UC.dom.clear(body); body.appendChild(ui.errorState(err, load)); });
    }
    return load();
  }

  UC.pages.register('teacher', { roles: null, title: 'Faculty profile', render: render });
})();
