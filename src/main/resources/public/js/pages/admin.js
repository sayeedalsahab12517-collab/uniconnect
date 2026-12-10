/* ==========================================================================
   UniConnect - js/pages/admin.js
   Admin pages: users (create, activate/deactivate, change role) and departments
   (create, delete, courses, head of department). Admin notices live in notices.js.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;
  var ROLE_OPTIONS = [{ value: 'STUDENT', label: 'Student' }, { value: 'TEACHER', label: 'Teacher' }, { value: 'ADMIN', label: 'Admin' }];

  /* ---------------- users ---------------- */
  function roleAttributeFields(role, f) {
    var wanted = role === 'STUDENT' ? ['studentId', 'department', 'semester'] : role === 'TEACHER' ? ['employeeId', 'designation', 'department'] : [];
    Object.keys(f).forEach(function (k) { f[k].el.hidden = wanted.indexOf(k) < 0; });
    return wanted;
  }

  function userForm(departments, existing) {
    var name = ui.field({ name: 'name', label: 'Full name', required: true, maxlength: 80 });
    var email = ui.field({ name: 'email', label: 'E-mail', type: 'email', required: !existing, maxlength: 120 });
    var password = ui.field({ name: 'password', label: 'Temporary password', type: 'password', required: true, autocomplete: 'new-password',
      hint: 'At least 8 characters with a letter and a digit.' });
    var role = ui.field({ name: 'role', label: 'Role', as: 'select', options: ROLE_OPTIONS, value: existing ? existing.role : 'STUDENT' });
    var deptOptions = departments.map(function (d) { return { value: d.code, label: d.code + ' - ' + d.name }; });
    var extra = {
      studentId: ui.field({ name: 'studentId', label: 'Student ID', maxlength: 20 }),
      employeeId: ui.field({ name: 'employeeId', label: 'Employee ID', maxlength: 20 }),
      designation: ui.field({ name: 'designation', label: 'Designation', maxlength: 60 }),
      department: ui.field({ name: 'department', label: 'Department', as: 'select', options: deptOptions }),
      semester: ui.field({ name: 'semester', label: 'Semester', type: 'number', min: 1, max: 12, value: 1 })
    };
    var fields = { role: role, name: name, email: email, password: password };
    if (existing) { fields = { role: role }; name.el.hidden = true; }
    Object.keys(extra).forEach(function (k) { fields[k] = extra[k]; });
    var wanted = roleAttributeFields(role.input.value, extra);
    role.input.addEventListener('change', function () { wanted = roleAttributeFields(role.input.value, extra); });
    var ordered = existing ? { role: role, studentId: extra.studentId, employeeId: extra.employeeId, designation: extra.designation,
      department: extra.department, semester: extra.semester } : fields;
    return kit.formModal({ title: existing ? 'Change role for ' + existing.name : 'Create user', wide: true,
      submitLabel: existing ? 'Change role' : 'Create user', fields: ordered,
      onSubmit: function () {
        var payload = { role: role.input.value };
        wanted.forEach(function (k) { payload[k] = extra[k].input.value.trim(); });
        if (existing) return UC.api.post('/api/admin/users/' + existing.id + '/role', payload);
        payload.name = name.input.value.trim(); payload.email = email.input.value.trim(); payload.password = password.input.value;
        return UC.api.post('/api/admin/users', payload);
      } });
  }

  function renderUsers(container, ctx) {
    var list = h('div', { aria: { live: 'polite' } }, ui.skeleton(4));
    var departments = [];
    container.appendChild(ui.pageHead('Users', 'Create accounts, change roles and deactivate users.', [
      h('button', { type: 'button', class: 'btn btn--primary', onclick: function () {
        userForm(departments).closed.then(function (ok) { if (ok) { ui.toast('User created.', 'success'); load(); } });
      } }, 'Create user')]));
    container.appendChild(list);

    function load() {
      return Promise.all([UC.api.get('/api/admin/users'), UC.api.get('/api/departments')]).then(function (r) {
        departments = r[1];
        UC.dom.clear(list);
        list.appendChild(h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
          h('caption', { class: 'visually-hidden' }, 'All users'),
          h('thead', null, h('tr', null, ['Name', 'E-mail', 'Role', 'Status', 'Actions'].map(function (c) { return h('th', { scope: 'col' }, c); }))),
          h('tbody', null, r[0].map(function (u) {
            var self = u.id === ctx.user.id;
            return h('tr', null,
              h('td', { 'data-label': 'Name' }, u.name),
              h('td', { 'data-label': 'E-mail' }, u.email),
              h('td', { 'data-label': 'Role' }, u.roleLabel),
              h('td', { 'data-label': 'Status' }, ui.badge(u.active ? 'AVAILABLE' : 'BLOCKED', u.active ? 'Active' : 'Deactivated')),
              h('td', { class: 'col-actions', 'data-label': 'Actions' },
                h('button', { type: 'button', class: 'btn btn--ghost btn--sm', disabled: self, onclick: function () {
                  userForm(departments, u).closed.then(function (ok) { if (ok) { ui.toast('Role changed.', 'success'); load(); } });
                } }, 'Change role'),
                h('button', { type: 'button', class: 'btn btn--ghost btn--sm', disabled: self, onclick: function () {
                  var next = !u.active;
                  kit.act({ title: (next ? 'Activate ' : 'Deactivate ') + u.name + '?', message: next ? 'They will be able to sign in again.' : 'They will no longer be able to sign in.',
                    confirmLabel: next ? 'Activate' : 'Deactivate', danger: !next },
                    function () { return UC.api.post('/api/admin/users/' + u.id + (next ? '/activate' : '/deactivate')); },
                    next ? 'User activated.' : 'User deactivated.').then(function (ok) { if (ok) load(); });
                } }, u.active ? 'Deactivate' : 'Activate')));
          })))));
      }, function (err) { UC.dom.clear(list); list.appendChild(ui.errorState(err, load)); });
    }
    return load();
  }

  /* ---------------- departments ---------------- */
  function deptForm(existing) {
    var code = ui.field({ name: 'code', label: 'Code', required: true, maxlength: 10, value: existing && existing.code });
    var name = ui.field({ name: 'name', label: 'Name', required: true, maxlength: 80, value: existing && existing.name });
    return kit.formModal({ title: existing ? 'Edit department' : 'Add department', fields: { code: code, name: name },
      submitLabel: existing ? 'Save changes' : 'Add department',
      onSubmit: function () {
        var errors = {};
        if (!code.input.value.trim()) errors.code = 'Enter a code such as CSE.';
        if (!name.input.value.trim()) errors.name = 'Enter the department name.';
        if (Object.keys(errors).length) throw kit.invalid(errors);
        var payload = { code: code.input.value.trim().toUpperCase(), name: name.input.value.trim() };
        return existing ? UC.api.put('/api/admin/departments/' + existing.id, payload) : UC.api.post('/api/admin/departments', payload);
      } });
  }

  function courseForm(dept) {
    var code = ui.field({ name: 'code', label: 'Course code', required: true, maxlength: 12 });
    var title = ui.field({ name: 'title', label: 'Title', required: true, maxlength: 80 });
    var credits = ui.field({ name: 'creditHours', label: 'Credit hours', type: 'number', min: 1, max: 6, value: 3, required: true });
    return kit.formModal({ title: 'Add course to ' + dept.code, fields: { code: code, title: title, creditHours: credits }, submitLabel: 'Add course',
      onSubmit: function () {
        var errors = {};
        if (!code.input.value.trim()) errors.code = 'Enter the course code.';
        if (!title.input.value.trim()) errors.title = 'Enter the course title.';
        if (Object.keys(errors).length) throw kit.invalid(errors);
        return UC.api.post('/api/admin/departments/' + dept.id + '/courses',
          { code: code.input.value.trim().toUpperCase(), title: title.input.value.trim(), creditHours: Number(credits.input.value) });
      } });
  }

  function deptCard(d, teachers, reload) {
    var done = function (msg) { return function (ok) { if (ok) { ui.toast(msg, 'success'); reload(); } }; };
    var courses = d.courses.length ? h('ul', { class: 'list' }, d.courses.map(function (c) {
      return h('li', { class: 'list__item' }, h('div', { class: 'list__main' },
        h('p', { class: 'list__title' }, c.code + ' - ' + c.title), h('div', { class: 'list__meta' }, c.creditHours + ' credit hours')),
        h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
          kit.act({ title: 'Remove ' + c.code + '?', message: 'The course will be deleted.', confirmLabel: 'Remove', danger: true },
            function () { return UC.api.del('/api/admin/courses/' + c.id); }, 'Course removed.').then(function (ok) { if (ok) reload(); });
        } }, 'Remove'));
    })) : h('p', { class: 'card__body muted' }, 'No courses yet.');
    var faculty = teachers.filter(function (t) { return t.department === d.code; });
    var facultyList = faculty.length ? h('ul', { class: 'list' }, faculty.map(function (t) {
      return h('li', { class: 'list__item' }, ui.avatar(t.name), h('div', { class: 'list__main' },
        h('p', { class: 'list__title' }, t.name), h('div', { class: 'list__meta' }, t.designation + (t.headOfDepartment ? ' - Head of department' : ''))),
        h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
          UC.api.post('/api/admin/teachers/' + t.id + '/head', { headOfDepartment: !t.headOfDepartment }).then(function () {
            ui.toast(t.headOfDepartment ? 'Head of department removed.' : 'Head of department set.', 'success'); reload();
          }, kit.fail);
        } }, t.headOfDepartment ? 'Remove as head' : 'Make head'));
    })) : h('p', { class: 'card__body muted' }, 'No teachers in this department.');
    return h('section', { class: 'card card--flush' },
      h('div', { class: 'card__header' }, h('h2', { class: 'card__title' }, d.code + ' - ' + d.name),
        h('div', null,
          h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () { deptForm(d).closed.then(done('Department updated.')); } }, 'Edit'),
          h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () { courseForm(d).closed.then(done('Course added.')); } }, 'Add course'),
          h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
            kit.act({ title: 'Delete ' + d.code + '?', message: 'Only empty departments can be deleted.', confirmLabel: 'Delete', danger: true },
              function () { return UC.api.del('/api/admin/departments/' + d.id); }, 'Department deleted.').then(function (ok) { if (ok) reload(); });
          } }, 'Delete'))),
      h('h3', { class: 'card__body card__title' }, 'Courses'), courses,
      h('h3', { class: 'card__body card__title' }, 'Faculty'), facultyList);
  }

  function renderDepartments(container) {
    var list = h('div', { class: 'stack', aria: { live: 'polite' } }, ui.skeleton(3));
    container.appendChild(ui.pageHead('Departments', 'Manage departments, courses and the faculty directory.', [
      h('button', { type: 'button', class: 'btn btn--primary', onclick: function () {
        deptForm().closed.then(function (ok) { if (ok) { ui.toast('Department added.', 'success'); load(); } });
      } }, 'Add department')]));
    container.appendChild(list);

    function load() {
      return Promise.all([UC.api.get('/api/departments'), UC.api.get('/api/teachers')]).then(function (r) {
        UC.dom.clear(list);
        if (!r[0].length) { list.appendChild(ui.emptyState('no-notices', 'No departments yet', 'Add the first department.')); return; }
        r[0].forEach(function (d) { list.appendChild(deptCard(d, r[1], load)); });
      }, function (err) { UC.dom.clear(list); list.appendChild(ui.errorState(err, load)); });
    }
    return load();
  }

  UC.pages.register('admin-users', { roles: ['ADMIN'], title: 'Users', render: renderUsers });
  UC.pages.register('admin-departments', { roles: ['ADMIN'], title: 'Departments', render: renderDepartments });
})();
