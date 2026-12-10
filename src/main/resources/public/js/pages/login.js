/* ==========================================================================
   UniConnect - js/pages/login.js
   Split login / register page (spec B). Left: campus illustration on a navy
   gradient with tagline + bg-network canvas. Right: form card with tabs
   "Sign in" / "Create student account". Inline field errors come from the API
   `fields` map and are linked with aria-describedby.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui;

  var ROLE_LABEL = { STUDENT: 'Student', TEACHER: 'Teacher', ADMIN: 'Admin' };

  function render(container, ctx) {
    var tabs = [];
    var panels = [];
    var net = [];

    /* ---------------- sign-in form ---------------- */
    var fEmail = ui.field({ name: 'email', label: 'Email address', type: 'email', required: true, autocomplete: 'username', placeholder: 'you@university.edu' });
    var fPass = ui.field({ name: 'password', label: 'Password', type: 'password', required: true, autocomplete: 'current-password' });
    var toggleBtn = h('button', { type: 'button', class: 'btn btn--ghost btn--sm input-group__btn', aria: { label: 'Show password', pressed: 'false' },
      onclick: function () {
        var show = fPass.input.type === 'password';
        fPass.input.type = show ? 'text' : 'password';
        toggleBtn.textContent = show ? 'Hide' : 'Show';
        toggleBtn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
        toggleBtn.setAttribute('aria-pressed', show ? 'true' : 'false');
      } }, 'Show');
    var passLabelWrap = fPass.el;
    var group = h('div', { class: 'input-group' }, fPass.input, toggleBtn);   // moves the input into the group
    fPass.el.insertBefore(group, fPass.el.children[1]);
    var loginAlert = h('div', { class: 'alert alert--error', role: 'alert', hidden: true });
    var loginBtn = h('button', { type: 'submit', class: 'btn btn--primary btn--lg btn--block' }, 'Sign in');
    var loginForm = h('form', { class: 'form', novalidate: true, aria: { label: 'Sign in' }, onsubmit: onLogin },
      loginAlert, fEmail.el, passLabelWrap, loginBtn);

    /* ---------------- register form ---------------- */
    var R = {
      name: ui.field({ name: 'name', label: 'Full name', required: true, autocomplete: 'name' }),
      email: ui.field({ name: 'email', label: 'Email address', type: 'email', required: true, autocomplete: 'email' }),
      studentId: ui.field({ name: 'studentId', label: 'Student ID', required: true, placeholder: '252-15-100' }),
      department: ui.field({ name: 'department', label: 'Department code', required: true, placeholder: 'CSE', hint: 'For example CSE, EEE or BBA.' }),
      semester: ui.field({ name: 'semester', label: 'Semester', type: 'number', min: 1, max: 12, required: true, inputmode: 'numeric' }),
      password: ui.field({ name: 'password', label: 'Password', type: 'password', required: true, autocomplete: 'new-password', hint: 'Choose a strong password you do not use elsewhere.' })
    };
    var regAlert = h('div', { class: 'alert alert--error', role: 'alert', hidden: true });
    var regBtn = h('button', { type: 'submit', class: 'btn btn--primary btn--lg btn--block' }, 'Create account');
    var regForm = h('form', { class: 'form', novalidate: true, aria: { label: 'Create student account' }, onsubmit: onRegister },
      regAlert, R.name.el, R.email.el,
      h('div', { class: 'form-row form-row--2' }, R.studentId.el, R.department.el),
      h('div', { class: 'form-row form-row--2' }, R.semester.el, R.password.el),
      regBtn);

    /* ---------------- tabs ---------------- */
    var demoSlot = h('div', { class: 'login__demo' });
    var signinPanel = h('div', { class: 'tab-panel', id: 'panel-signin', role: 'tabpanel', aria: { labelledby: 'tab-signin' } }, loginForm, demoSlot);
    var registerPanel = h('div', { class: 'tab-panel', id: 'panel-register', role: 'tabpanel', aria: { labelledby: 'tab-register' }, hidden: true }, regForm);
    panels = [signinPanel, registerPanel];
    function selectTab(i, focus) {
      tabs.forEach(function (t, k) {
        t.setAttribute('aria-selected', k === i ? 'true' : 'false');
        t.tabIndex = k === i ? 0 : -1;
        panels[k].hidden = k !== i;
      });
      if (focus) tabs[i].focus();
    }
    function tabBtn(id, label, i) {
      var b = h('button', { type: 'button', class: 'tab', role: 'tab', id: id, aria: { selected: i === 0 ? 'true' : 'false', controls: i === 0 ? 'panel-signin' : 'panel-register' },
        tabindex: i === 0 ? '0' : '-1',
        onclick: function () { selectTab(i, false); },
        onkeydown: function (e) {
          var n = null;
          if (e.key === 'ArrowRight' || e.key === 'ArrowDown') n = (i + 1) % 2;
          else if (e.key === 'ArrowLeft' || e.key === 'ArrowUp') n = (i + 1) % 2;
          else if (e.key === 'Home') n = 0; else if (e.key === 'End') n = 1;
          if (n !== null) { e.preventDefault(); selectTab(n, true); }
        } }, label);
      tabs.push(b);
      return b;
    }
    var tablist = h('div', { class: 'tabs', role: 'tablist', aria: { label: 'Account' } },
      tabBtn('tab-signin', 'Sign in', 0), tabBtn('tab-register', 'Create student account', 1));

    /* ---------------- layout ---------------- */
    var asideCanvas = h('canvas', { class: 'login__canvas', aria: { hidden: 'true' } });
    var mainCanvas = h('canvas', { class: 'login__canvas login__canvas--light', aria: { hidden: 'true' } });
    var card = h('div', { class: 'card login__card' },
      h('h1', { class: 'login__title' }, 'Welcome to UniConnect'),
      h('p', { class: 'muted' }, 'Sign in to book faculty appointments, send inquiries and read university notices.'),
      tablist, signinPanel, registerPanel);
    container.appendChild(h('div', { class: 'login' },
      h('aside', { class: 'login__aside', aria: { label: 'UniConnect' } },
        h('div', { class: 'login__art', aria: { hidden: 'true' } }), asideCanvas,
        h('div', { class: 'login__brand' },
          h('img', { src: 'assets/img/logo.svg?v=1', alt: '', width: 56, height: 56 }),
          h('span', { class: 'login__brand-name' }, 'UniConnect')),
        h('p', { class: 'login__tagline' }, 'Connect. Communicate. Collaborate.'),
        h('p', { class: 'login__lead' }, 'Your academic workspace for faculty appointments, inquiries and notices.')),
      h('section', { class: 'login__main', aria: { label: 'Account access' } }, mainCanvas, card)));

    /* ---------------- behaviour ---------------- */
    function showAlert(box, msg) { box.textContent = msg; box.hidden = !msg; }

    function onLogin(e) {
      e.preventDefault();
      showAlert(loginAlert, '');
      var fields = { email: fEmail, password: fPass };
      var errs = {};
      if (!fEmail.input.value.trim()) errs.email = 'Enter your email address.';
      if (!fPass.input.value) errs.password = 'Enter your password.';
      if (Object.keys(errs).length) { ui.showFieldErrors(fields, errs); return; }
      ui.setLoading(loginBtn, true, 'Signing in…');
      UC.api.post('/api/auth/login', { email: fEmail.input.value.trim(), password: fPass.input.value }).then(function (res) {
        UC.app.signedIn(res.user);
        ui.toast('Welcome back, ' + res.user.name + '.', 'success');
      }, function (err) {
        ui.setLoading(loginBtn, false);
        ui.showFieldErrors(fields, err.fields);
        showAlert(loginAlert, err.message || 'We could not sign you in. Please try again.');
        if (!Object.keys(err.fields || {}).length) fEmail.input.focus();
      });
    }

    function onRegister(e) {
      e.preventDefault();
      showAlert(regAlert, '');
      var errs = {};
      if (!R.name.input.value.trim()) errs.name = 'Enter your full name.';
      if (!R.email.input.value.trim()) errs.email = 'Enter your email address.';
      if (!R.studentId.input.value.trim()) errs.studentId = 'Enter your student ID.';
      if (!R.department.input.value.trim()) errs.department = 'Enter your department code.';
      var sem = parseInt(R.semester.input.value, 10);
      if (!(sem >= 1)) errs.semester = 'Enter your current semester.';
      if (!R.password.input.value) errs.password = 'Choose a password.';
      if (Object.keys(errs).length) { ui.showFieldErrors(R, errs); return; }
      ui.setLoading(regBtn, true, 'Creating account…');
      UC.api.post('/api/auth/register', {
        name: R.name.input.value.trim(), email: R.email.input.value.trim(), password: R.password.input.value,
        studentId: R.studentId.input.value.trim(), department: R.department.input.value.trim().toUpperCase(), semester: sem
      }).then(function (res) {
        UC.app.signedIn(res.user);
        ui.toast('Your account is ready, ' + res.user.name + '.', 'success');
      }, function (err) {
        ui.setLoading(regBtn, false);
        ui.showFieldErrors(R, err.fields);
        showAlert(regAlert, err.message || 'We could not create your account. Please try again.');
      });
    }

    /* demo credentials hint (only when GET /api/config says so) */
    UC.api.get('/api/config').then(function (cfg) {
      if (!cfg || !cfg.showDemoCredentials || !cfg.demoCredentials || !cfg.demoCredentials.length || !demoSlot.isConnected) return;
      var list = h('ul', null, cfg.demoCredentials.map(function (c) {
        return h('li', null,
          h('span', null, h('strong', null, ROLE_LABEL[c.role] || c.role), ' ', h('code', null, c.email), ' / ', h('code', null, c.password)),
          h('button', { type: 'button', class: 'btn btn--secondary btn--sm', aria: { label: 'Fill the sign-in form with the ' + (ROLE_LABEL[c.role] || c.role) + ' demo account' },
            onclick: function () { selectTab(0, false); fEmail.input.value = c.email; fPass.input.value = c.password; fEmail.clearError(); fPass.clearError(); loginBtn.focus(); } }, 'Use'));
      }));
      demoSlot.appendChild(h('div', { class: 'demo-box', role: 'note' }, h('strong', null, 'Demo credentials'), list));
    }, function () { /* hint is optional */ });

    /* canvases + focus once the intro is out of the way */
    function mountNetworks() {
      net.push(UC.bgNetwork.mount(asideCanvas, { variant: 'navy' }));
      net.push(UC.bgNetwork.mount(mainCanvas, { variant: 'light' }));
    }
    requestAnimationFrame(function () { if (container.isConnected) mountNetworks(); });
    function focusFirst() { if (container.isConnected) { try { fEmail.input.focus({ preventScroll: true }); } catch (e) { fEmail.input.focus(); } } }
    if (!UC.intro.onDone(focusFirst)) focusFirst();

    return function cleanup() { net.forEach(function (n) { n.destroy(); }); net = []; };
  }

  UC.pages.register('login', { roles: null, title: 'Sign in', layout: 'bleed', manualFocus: true, render: render });
})();
