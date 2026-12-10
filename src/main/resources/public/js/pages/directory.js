/* ==========================================================================
   UniConnect - js/pages/directory.js
   Faculty directory: search by name, filter by department, sort. Student/teacher/admin may browse.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;

  function teacherCard(t) {
    return h('a', { class: 'card card--hover teacher-card', href: '#/teacher/' + t.id },
      h('div', { class: 'list__item' },
        ui.avatar(t.name),
        h('div', { class: 'list__main' },
          h('p', { class: 'list__title' }, t.name),
          h('div', { class: 'list__meta' }, t.designation + ' - ' + t.department))),
      t.headOfDepartment ? h('span', { class: 'pill pill--gold pill--static' }, 'Head of department') : null,
      h('div', { class: 'list__meta' }, t.office ? 'Office: ' + t.office : 'Office not listed'),
      h('div', { class: 'list__meta' }, t.openSlots + (t.openSlots === 1 ? ' open slot' : ' open slots')));
  }

  function render(container) {
    var name = ui.field({ name: 'name', label: 'Search by name', type: 'search', placeholder: 'e.g. Nasrin' });
    var dept = ui.field({ name: 'department', label: 'Department', as: 'select', options: [{ value: '', label: 'All departments' }] });
    var sort = ui.field({ name: 'sort', label: 'Sort by', as: 'select',
      options: [{ value: 'name', label: 'Name' }, { value: 'department', label: 'Department' }] });
    var results = h('div', { class: 'grid grid--auto', aria: { live: 'polite' } }, ui.skeleton(3));
    var count = h('p', { class: 'muted', role: 'status' });

    container.appendChild(ui.pageHead('Faculty directory', 'Find a teacher and book a consultation slot.'));
    container.appendChild(h('form', { class: 'card form-row form-row--3', role: 'search', onsubmit: function (e) { e.preventDefault(); load(); } },
      name.el, dept.el, sort.el));
    container.appendChild(count);
    container.appendChild(results);

    function load() {
      return UC.api.get('/api/teachers', { name: name.input.value.trim(), department: dept.input.value, sort: sort.input.value })
        .then(function (list) {
          UC.dom.clear(results);
          count.textContent = list.length + (list.length === 1 ? ' teacher found' : ' teachers found');
          if (!list.length) {
            results.appendChild(ui.emptyState('no-messages', 'No teachers match your search', 'Try a shorter name or choose all departments.'));
            return;
          }
          list.forEach(function (t) { results.appendChild(teacherCard(t)); });
        }, function (err) { UC.dom.clear(results); results.appendChild(ui.errorState(err, load)); });
    }

    name.input.addEventListener('input', kit.debounce(load, 250));
    dept.input.addEventListener('change', load);
    sort.input.addEventListener('change', load);

    return UC.api.get('/api/departments').then(function (list) {
      list.forEach(function (d) { dept.input.appendChild(h('option', { value: d.code }, d.code + ' - ' + d.name)); });
    }, function () { return null; }).then(load);
  }

  UC.pages.register('directory', { roles: null, title: 'Faculty directory', render: render });
})();
