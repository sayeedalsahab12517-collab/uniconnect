/* ==========================================================================
   UniConnect - js/app.js     (application shell: router, navbar, startup)

   SHELL API (everything hangs off the global `UC`; load order in index.html:
   api.js, ui.js, bg-network.js, intro.js, app.js, pages/*.js)

   -- Pages --------------------------------------------------------------
   UC.pages.register(name, { roles, title, layout, manualFocus, render(container, ctx) })
       name    one of: login dashboard directory teacher appointments inbox notices
               notifications schedule slots profile admin-users admin-departments admin-notices
       roles   e.g. ['STUDENT'] or null (= any role). The SAME name may be registered several
               times with different roles (e.g. 'dashboard' once per role); the first match wins.
       title   string or function(ctx) -> string  (document.title + announced heading)
       layout  'bleed' for full-width pages (login); default is the centred .container
       render  may be async; build DOM into `container` (never innerHTML with user text).
               May return a cleanup function. Throw / reject -> friendly error card with Retry.
       ctx     { user, params, query, onCleanup(fn) }   params from the route (:id), query from ?a=b
   Focus moves to the page's first <h1> after every route change (set manualFocus:true to opt out).
   Routes (role guarded in the shell): #/login #/dashboard #/directory #/teacher/:id #/appointments
   #/inbox #/inbox/:id #/notices #/notifications #/schedule #/slots #/profile #/admin/users
   #/admin/departments #/admin/notices. Unregistered pages show a "Page not available" state.

   -- App ----------------------------------------------------------------
   UC.app.state            { user }            current User object (docs/API.md) or null
   UC.app.navigate(path)   '/inbox/4' -> sets location.hash (history entry)
   UC.app.redirect(path)   same but replaces the history entry
   UC.app.signedIn(user)   call after login/register: stores the user, builds the navbar, goes to #/dashboard
   UC.app.setUser(user)    after a profile update (refreshes the navbar name)
   UC.app.signOut()        POST /api/auth/logout then #/login
   UC.app.refreshBadge()   re-reads GET /api/notifications and updates the navbar unread badge
   UC.app.onCleanup(fn)    run fn when the current page is left (timers, canvases, listeners)

   -- API ----------------------------------------------------------------
   UC.api.get(path, query?) / post(path, body?) / put(path, body?) / del(path)  -> Promise<json|null>
   Failure: UC.api.ApiError {status, code, message, fields}. 401 outside /api/auth -> back to #/login.

   -- DOM + formatting -----------------------------------------------------
   UC.dom.h(tag, attrs?, ...children)   attrs: class, dataset{}, aria{}, style{}, on<event>:fn, for, value ...
   UC.dom.clear(node)  UC.dom.qs(sel, root?)  UC.dom.qsa(sel, root?)
   UC.fmt.date('2026-12-05') 'Sat, 5 Dec 2026' | time('09:00') '9:00 AM' | dateTime(iso) | timeRange(a,b) | slot(slotObj)
   UC.fmt.longDate(Date) | initials(name)

   -- UI -------------------------------------------------------------------
   UC.ui.toast(msg, 'success'|'error'|'warning'|'info')
   UC.ui.confirm({title, message, confirmLabel, cancelLabel, danger}) -> Promise<boolean>
   UC.ui.modal({title, body, footer:[buttons], wide, danger, dismissable, initialFocus, onClose}) -> {el, close(result), closed}
   UC.ui.badge(status[, label])         status badge: colour + text, PENDING pulses
   UC.ui.skeleton(n)                    loading placeholders
   UC.ui.emptyState(img, title, text, actionNode?)   img: 'no-appointments' | 'no-notices' | 'no-messages'
   UC.ui.errorState(err, retryFn?)      UC.ui.pageHead(title, sub?, actions?)   UC.ui.avatar(name)
   UC.ui.hero(user, subtitle)           navy hero strip with campus art, bg-network canvas, welcome, role, date
   UC.ui.countUp(el, n)                 animated number (instant under reduced motion)
   UC.ui.field({name,label,type,required,hint,as:'select'|'textarea',options,...}) -> {el,input,setError,clearError}
   UC.ui.showFieldErrors({name: fieldApi}, err.fields)   UC.ui.setLoading(btn, on, text?)   UC.ui.nextId(prefix)
   UC.bgNetwork.mount(canvas, {variant:'light'|'navy'}) -> {destroy()}
   UC.intro.play() / shouldPlay() / cancel() / onDone(fn)
   ========================================================================== */
(function () {
  'use strict';
  var UC = (window.UC = window.UC || {});
  var h = UC.dom.h;
  var IMG_V = '?v=1';

  /* ----------------------------------------------------------- page registry */
  var registry = {};
  UC.pages = {
    register: function (name, def) {
      if (!name || !def || typeof def.render !== 'function') throw new Error('UC.pages.register(name, {render}) needs a render function');
      (registry[name] = registry[name] || []).push(def);
    },
    get: function (name, role) {
      var list = registry[name] || [];
      for (var i = 0; i < list.length; i++) {
        var r = list[i].roles;
        if (!r || !r.length || (role && r.indexOf(role) !== -1)) return list[i];
      }
      return null;
    }
  };

  /* ----------------------------------------------------------- routes */
  var S = 'STUDENT', T = 'TEACHER', A = 'ADMIN';
  var ROUTES = [
    { name: 'login',             path: '/login',             pub: true },
    { name: 'dashboard',         path: '/dashboard',         title: 'Dashboard' },
    { name: 'directory',         path: '/directory',         roles: [S, A], title: 'Faculty directory' },
    { name: 'teacher',           path: '/teacher/:id',       roles: [S, T, A], title: 'Faculty profile' },
    { name: 'appointments',      path: '/appointments',      roles: [S, T], title: 'Appointments' },
    { name: 'inbox',             path: '/inbox/:id',         roles: [S, T], title: 'Inbox' },
    { name: 'inbox',             path: '/inbox',             roles: [S, T], title: 'Inbox' },
    { name: 'notices',           path: '/notices',           title: 'Notices' },
    { name: 'notifications',     path: '/notifications',     title: 'Notifications' },
    { name: 'schedule',          path: '/schedule',          roles: [T], title: 'Class schedule' },
    { name: 'slots',             path: '/slots',             roles: [T], title: 'Consultation slots' },
    { name: 'profile',           path: '/profile',           roles: [T], title: 'My profile' },
    { name: 'admin-users',       path: '/admin/users',       roles: [A], title: 'Users' },
    { name: 'admin-departments', path: '/admin/departments', roles: [A], title: 'Departments' },
    { name: 'admin-notices',     path: '/admin/notices',     roles: [A], title: 'Notices' }
  ].map(function (r) {
    var keys = [];
    var src = r.path.replace(/:([a-z]+)/g, function (_, k) { keys.push(k); return '([^/]+)'; });
    r.re = new RegExp('^' + src + '/?$'); r.keys = keys;
    return r;
  });

  function parseHash() {
    var hash = location.hash || '';
    var raw = hash.replace(/^#/, '');
    var q = raw.indexOf('?');
    var path = (q === -1 ? raw : raw.slice(0, q)) || '/';
    var query = {};
    if (q !== -1) {
      new URLSearchParams(raw.slice(q + 1)).forEach(function (v, k) { query[k] = v; });
    }
    return { path: path, query: query, isRoute: hash === '' || hash.indexOf('#/') === 0 };
  }
  function match(path) {
    for (var i = 0; i < ROUTES.length; i++) {
      var m = ROUTES[i].re.exec(path);
      if (m) {
        var params = {};
        ROUTES[i].keys.forEach(function (k, j) { params[k] = decodeURIComponent(m[j + 1]); });
        return { route: ROUTES[i], params: params };
      }
    }
    return null;
  }

  /* ----------------------------------------------------------- state */
  var state = { user: null };
  var cleanups = [];
  var token = 0;
  var currentPath = '';
  var headerEl = document.getElementById('site-header');
  var appEl = document.getElementById('app');
  var badgeTimer = 0;

  function onCleanup(fn) { if (typeof fn === 'function') cleanups.push(fn); }
  function runCleanups() {
    var list = cleanups; cleanups = [];
    list.forEach(function (fn) { try { fn(); } catch (e) { /* ignore */ } });
  }

  /* ----------------------------------------------------------- navbar */
  var NAV = {
    STUDENT: [
      ['Dashboard', '/dashboard', ['/dashboard']], ['Faculty', '/directory', ['/directory', '/teacher']],
      ['Appointments', '/appointments', ['/appointments']], ['Inbox', '/inbox', ['/inbox']],
      ['Notices', '/notices', ['/notices']], ['Notifications', '/notifications', ['/notifications'], true]
    ],
    TEACHER: [
      ['Dashboard', '/dashboard', ['/dashboard']], ['Appointments', '/appointments', ['/appointments']],
      ['Slots', '/slots', ['/slots']], ['Class schedule', '/schedule', ['/schedule']], ['Inbox', '/inbox', ['/inbox']],
      ['Notices', '/notices', ['/notices']], ['Notifications', '/notifications', ['/notifications'], true],
      ['Profile', '/profile', ['/profile']]
    ],
    ADMIN: [
      ['Dashboard', '/dashboard', ['/dashboard']], ['Users', '/admin/users', ['/admin/users']],
      ['Departments', '/admin/departments', ['/admin/departments']], ['Notices', '/admin/notices', ['/admin/notices', '/notices']]
    ]
  };

  function buildHeader() {
    var u = state.user;
    UC.dom.clear(headerEl);
    if (!u) { headerEl.hidden = true; return; }
    var items = NAV[u.role] || NAV.STUDENT;
    var list = h('ul', { class: 'nav-list' }, items.map(function (it) {
      return h('li', null, h('a', { class: 'nav-link', href: '#' + it[1], dataset: { match: it[2].join(',') } },
        h('span', null, it[0]),
        it[3] ? h('span', { class: 'nav-badge', hidden: true, dataset: { badge: 'unread' } }) : null));
    }));
    var toggle = h('button', { type: 'button', class: 'nav-toggle', aria: { label: 'Menu', expanded: 'false', controls: 'site-nav' },
      onclick: function () {
        var open = headerEl.classList.toggle('is-open');
        toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
      } }, h('span', { class: 'nav-toggle__bars', aria: { hidden: 'true' } }));
    var inner = h('div', { class: 'container site-header__inner' },
      h('a', { class: 'brand', href: '#/dashboard' },
        h('img', { class: 'brand__logo', src: 'assets/img/logo.svg' + IMG_V, alt: '', width: 38, height: 38 }),
        h('span', { class: 'brand__text' }, h('span', { class: 'brand__name' }, 'UniConnect'),
          h('span', { class: 'brand__tag' }, 'Connect. Communicate. Collaborate.'))),
      toggle,
      h('nav', { class: 'site-nav', id: 'site-nav', aria: { label: 'Main' } }, list),
      h('div', { class: 'user-menu' },
        h('div', { class: 'user-chip' }, h('span', { class: 'user-chip__name' }, u.name), h('span', { class: 'user-chip__role' }, u.roleLabel || u.role)),
        h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: signOut }, 'Sign out')));
    headerEl.appendChild(inner);
    headerEl.hidden = false;
    headerEl.classList.remove('is-open');
    markActive();
  }
  function markActive() {
    UC.dom.qsa('.nav-link', headerEl).forEach(function (a) {
      var hit = a.dataset.match.split(',').some(function (p) { return currentPath === p || currentPath.indexOf(p + '/') === 0; });
      if (hit) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current');
    });
    headerEl.classList.remove('is-open');
    var t = UC.dom.qs('.nav-toggle', headerEl); if (t) t.setAttribute('aria-expanded', 'false');
  }

  function refreshBadge() {
    if (!state.user || state.user.role === A) return Promise.resolve();
    return UC.api.get('/api/notifications').then(function (res) {
      var n = (res && res.unread) || 0;
      UC.dom.qsa('[data-badge="unread"]', headerEl).forEach(function (b) {
        b.hidden = n < 1;
        b.textContent = n > 99 ? '99+' : String(n);
        if (n > 0) b.setAttribute('aria-label', n + ' unread'); else b.removeAttribute('aria-label');
      });
    }, function () { /* badge is cosmetic */ });
  }
  function startBadgePolling() {
    clearInterval(badgeTimer);
    badgeTimer = setInterval(function () { if (!document.hidden && state.user) refreshBadge(); }, 60000);
  }

  /* ----------------------------------------------------------- auth actions */
  function signedIn(user) {
    state.user = user;
    buildHeader();
    refreshBadge(); startBadgePolling();
    redirect('/dashboard');
  }
  function setUser(user) { state.user = user; buildHeader(); }
  function signOut() {
    UC.api.post('/api/auth/logout').then(null, function () { /* leave anyway */ }).then(function () {
      state.user = null; clearInterval(badgeTimer); buildHeader();
      UC.ui.toast('You have been signed out.', 'info');
      redirect('/login');
    });
  }
  UC.api.onUnauthorized = function () {
    if (!state.user) return;
    state.user = null; clearInterval(badgeTimer); buildHeader();
    UC.ui.toast('Your session has expired. Please sign in again.', 'warning');
    redirect('/login');
  };

  /* ----------------------------------------------------------- navigation */
  function navigate(path) { location.hash = '#' + path; }
  function redirect(path) {
    history.replaceState(null, '', '#' + path);
    resolve();
  }

  function focusHeading(view) {
    var hd = view.querySelector('h1') || view;
    if (!hd.hasAttribute('tabindex')) hd.setAttribute('tabindex', '-1');
    try { hd.focus({ preventScroll: true }); } catch (e) { hd.focus(); }
    return !!view.querySelector('h1');
  }
  function focusMain() {
    var m = document.getElementById('main-content');
    if (m) { try { m.focus({ preventScroll: true }); } catch (e) { m.focus(); } }
  }

  function unavailable(view, title, text) {
    view.appendChild(UC.ui.emptyState('no-notices', title, text,
      h('a', { class: 'btn btn--primary', href: '#/dashboard' }, 'Back to dashboard')));
    var hd = view.querySelector('.empty__title');
    if (hd) { var h1 = h('h1', { class: 'empty__title' }, hd.textContent); hd.replaceWith(h1); }
    focusHeading(view);
  }

  function resolve() {
    var p = parseHash();
    if (!p.isRoute) return;                                // in-page anchors (e.g. skip link) are not routes
    var m = match(p.path);
    token += 1;
    var my = token;
    runCleanups();
    var user = state.user;
    if (p.path === '/' || p.path === '') { history.replaceState(null, '', user ? '#/dashboard' : '#/login'); return resolve(); }
    var route = m && m.route;
    if (route && !route.pub && !user) { history.replaceState(null, '', '#/login'); return resolve(); }
    if (route && route.name === 'login' && user) { history.replaceState(null, '', '#/dashboard'); return resolve(); }
    if (route && route.roles && user && route.roles.indexOf(user.role) === -1) {
      UC.ui.toast('That page is not available for your role.', 'warning');
      history.replaceState(null, '', '#/dashboard'); return resolve();
    }
    currentPath = p.path;
    headerEl.hidden = !(user && route && route.name !== 'login');
    markActive();
    window.scrollTo(0, 0);

    var def = route ? UC.pages.get(route.name, user && user.role) : null;
    var view = h('div', { class: 'page-view' });
    UC.dom.clear(appEl);
    appEl.appendChild(view);
    appEl.dataset.layout = def && def.layout ? def.layout : 'container';
    if (!route) {
      document.title = 'Page not found - UniConnect';
      unavailable(view, 'Page not found', 'That address does not exist. Use the menu or go back to your dashboard.');
      return;
    }
    var ctx = { user: user, params: m.params, query: p.query, onCleanup: onCleanup };
    var title = def && def.title ? (typeof def.title === 'function' ? def.title(ctx) : def.title) : route.title || 'UniConnect';
    document.title = title + ' - UniConnect';
    if (!def) {
      unavailable(view, 'Page not available', 'This page is not available yet. Please check back soon or return to your dashboard.');
      return;
    }
    function fail(err) {
      if (my !== token) return;
      UC.dom.clear(view);
      view.appendChild(UC.ui.errorState(err, function () { resolve(); }));
      focusHeading(view);
    }
    var out;
    try { out = def.render(view, ctx); } catch (e) { fail(e); return; }
    var gotH1 = false;
    if (!def.manualFocus) gotH1 = focusHeading(view);
    Promise.resolve(out).then(function (cleanup) {
      if (my !== token) { if (typeof cleanup === 'function') { try { cleanup(); } catch (e) { /* ignore */ } } return; }
      if (typeof cleanup === 'function') cleanups.push(cleanup);
      if (!def.manualFocus && !gotH1) focusHeading(view);
      if (state.user && route.name !== 'login') refreshBadge();
    }, fail);
  }

  /* ----------------------------------------------------------- startup */
  function bindChrome() {
    var skip = document.querySelector('.skip-link');
    if (skip) skip.addEventListener('click', function (e) { e.preventDefault(); focusMain(); });
    var replay = document.getElementById('replay-intro');
    if (replay) replay.addEventListener('click', function () { UC.intro.play(); });
    window.addEventListener('hashchange', resolve);
  }

  function start() {
    bindChrome();
    // page modules are deferred scripts that run before DOMContentLoaded: wait for them to register
    var ready = new Promise(function (ok) {
      if (document.readyState === 'complete') ok(); else document.addEventListener('DOMContentLoaded', function () { ok(); });
    });
    var me = UC.api.get('/api/auth/me').then(function (res) { return res && res.user; }, function () { return null; });
    Promise.all([me, ready]).then(function (r) {
      var user = r[0];
      state.user = user || null;
      if (user) {
        UC.intro.cancel();                                  // a valid session skips the splash entirely
        buildHeader(); refreshBadge(); startBadgePolling();
      }
      resolve();
    });
  }

  UC.app = {
    state: state, navigate: navigate, redirect: redirect, signedIn: signedIn, setUser: setUser, signOut: signOut,
    refreshBadge: refreshBadge, onCleanup: onCleanup, focusMain: focusMain
  };

  start();
})();
