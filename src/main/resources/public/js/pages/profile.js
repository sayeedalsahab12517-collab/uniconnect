/* ==========================================================================
   UniConnect - js/pages/profile.js
   Teacher: edit designation, office and biography.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui;

  function render(container, ctx) {
    var u = ctx.user;
    var designation = ui.field({ name: 'designation', label: 'Designation', required: true, maxlength: 60, value: u.designation });
    var office = ui.field({ name: 'office', label: 'Office / room', maxlength: 40, value: u.office });
    var bio = ui.field({ name: 'bio', label: 'Biography', as: 'textarea', rows: 6, maxlength: 600, value: u.bio,
      hint: 'Shown to students on your faculty profile.' });
    var fields = { designation: designation, office: office, bio: bio };
    var save = h('button', { type: 'submit', class: 'btn btn--primary' }, 'Save profile');
    var form = h('form', { class: 'card form', novalidate: true, onsubmit: function (e) {
      e.preventDefault();
      ui.setLoading(save, true, 'Saving...');
      UC.api.put('/api/teachers/me', { designation: designation.input.value.trim(), office: office.input.value.trim(), bio: bio.input.value.trim() })
        .then(function (data) {
          ui.setLoading(save, false);
          UC.app.setUser(data.user);
          ui.toast('Profile saved.', 'success');
        }, function (err) {
          ui.setLoading(save, false);
          if (!ui.showFieldErrors(fields, err.fields)) ui.toast(err.message, 'error');
        });
    } }, designation.el, office.el, bio.el,
      h('p', { class: 'muted' }, 'Name, e-mail and employee ID (' + u.employeeId + ') are managed by the administrator.'), save);
    container.appendChild(ui.pageHead('My profile', 'How students see you in the faculty directory.'));
    container.appendChild(form);
  }

  UC.pages.register('profile', { roles: ['TEACHER'], title: 'My profile', render: render });
})();
