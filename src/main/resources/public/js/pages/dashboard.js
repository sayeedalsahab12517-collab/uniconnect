/* ==========================================================================
   UniConnect - js/pages/dashboard.js
   The three role dashboards (student, teacher, admin). Each shows the navy hero
   strip, stat tiles from GET /api/dashboard and a few lists. The same page name
   ('dashboard') is registered three times, one per role.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;

  /* ---------- small builders ---------- */

  /** One stat tile that is also a link. `value` is animated with count-up. */
  function statTile(label, value, href, hint) {
    var num = h('span', { class: 'stat__value' }, '0');
    ui.countUp(num, value);
    return h('a', { class: 'card card--hover stat stat-link', href: href },
      num, h('span', { class: 'stat__label' }, label), hint ? h('span', { class: 'stat__hint' }, hint) : null);
  }

  /** Wait for a list request but never fail the whole page: resolves {items} or {error}. */
  function safe(promise) {
    return promise.then(function (items) { return { items: items || [] }; }, function (err) { return { error: err }; });
  }

  function listCard(title, linkText, href, result, emptyText, rowFn) {
    var body;
    if (result.error) body = h('div', { class: 'card__body' }, ui.errorState(result.error));
    else if (!result.items.length) body = h('p', { class: 'card__body muted' }, emptyText);
    else body = h('ul', { class: 'list' }, result.items.map(rowFn));
    return kit.section(title, linkText, href, body);
  }

  function quickLinks(items) {
    return kit.section('Quick actions', null, null,
      h('div', { class: 'card__body stack-sm' }, items.map(function (it) {
        return h('a', { class: 'btn ' + (it[2] ? 'btn--primary' : 'btn--secondary') + ' btn--block', href: it[1] }, it[0]);
      })));
  }

  /** Shared skeleton: hero first (needs no data), then fill `body` once the data arrives. */
  function shell(container, ctx, subtitle) {
    var body = h('div', { class: 'stack' }, ui.skeleton(4));
    var heroEl = ui.hero(ctx.user, subtitle);
    var videoWrap = h('div', { class: 'hero__video-wrap', aria: { hidden: 'true' } },
      h('iframe', {
        src: 'https://www.youtube-nocookie.com/embed/nlV0byZxMWE?autoplay=1&mute=1&loop=1&playlist=nlV0byZxMWE&controls=0&showinfo=0&rel=0&modestbranding=1&playsinline=1&iv_load_policy=3',
        title: 'Campus background video',
        allow: 'autoplay; encrypted-media',
        tabindex: '-1'
      })
    );
    heroEl.insertBefore(videoWrap, heroEl.firstChild);
    container.appendChild(heroEl);
    container.appendChild(body);
    return body;
  }

  /* ---------- student ---------- */
  function renderStudent(container, ctx) {
    var body = shell(container, ctx, 'Book faculty time, send inquiries and keep up with notices.');
    var upcoming = UC.api.get('/api/appointments/mine');
    var notices = UC.api.get('/api/announcements', { unreadOnly: true });
    return Promise.all([UC.api.get('/api/dashboard'), safe(upcoming), safe(notices)]).then(function (r) {
      var d = r[0], s = d.stats || {};
      var today = kit.todayISO();
      var appts = r[1].items ? r[1].items.filter(function (a) {
        return (a.status === 'APPROVED' || a.status === 'RESCHEDULE_PROPOSED') && a.slot && a.slot.date >= today;
      }).sort(function (a, b) { return (a.slot.date + a.slot.start).localeCompare(b.slot.date + b.slot.start); }).slice(0, 5) : [];
      var apptResult = r[1].error ? r[1] : { items: appts };
      UC.dom.clear(body);
      body.appendChild(h('div', { class: 'grid grid--4', role: 'list', aria: { label: 'Your summary' } }, [
        statTile('Pending requests', s.pending || 0, '#/appointments'),
        statTile('Approved appointments', s.approved || 0, '#/appointments'),
        statTile('Unread notifications', s.unreadNotifications || 0, '#/notifications'),
        statTile('Unread announcements', s.unreadAnnouncements || 0, '#/notices')
      ].map(function (t) { t.setAttribute('role', 'listitem'); return t; })));
      body.appendChild(h('div', { class: 'layout-sidebar' },
        listCard('Upcoming appointments', 'View all', '#/appointments', apptResult,
          'No upcoming appointments yet. Pick a teacher and book a consultation slot.', function (a) { return kit.apptItem(a, 'teacher'); }),
        h('div', { class: 'stack' },
          quickLinks([['Find a teacher', '#/directory', true], ['Send an inquiry', '#/inbox'], ['Read notices', '#/notices']]),
          listCard('Unread announcements', 'All notices', '#/notices', r[2], 'You are all caught up.', function (n) {
            return h('li', { class: 'list__item is-unread' }, h('div', { class: 'list__main' },
              h('a', { class: 'list__title', href: '#/notices' }, n.title),
              h('div', { class: 'list__meta' }, n.authorName + ' - ' + UC.fmt.dateTime(n.createdAt))));
          }))));
    });
  }

  /* ---------- teacher ---------- */
  function renderTeacher(container, ctx) {
    var body = shell(container, ctx, 'Review requests, keep your consultation slots open and answer inquiries.');
    return Promise.all([UC.api.get('/api/dashboard'),
      safe(UC.api.get('/api/appointments/mine', { status: 'PENDING' })),
      safe(UC.api.get('/api/appointments/mine', { status: 'APPROVED' }))]).then(function (r) {
      var s = r[0].stats || {};
      var today = kit.todayISO();
      var approved = r[2].items ? { items: r[2].items.filter(function (a) { return a.slot && a.slot.date >= today; })
        .sort(function (a, b) { return (a.slot.date + a.slot.start).localeCompare(b.slot.date + b.slot.start); }).slice(0, 5) } : r[2];
      UC.dom.clear(body);
      body.appendChild(h('div', { class: 'grid grid--4' }, [
        statTile('Pending requests', s.pendingRequests || 0, '#/appointments'),
        statTile('Approved upcoming', s.approvedUpcoming || 0, '#/appointments'),
        statTile('Open slots', s.openSlots || 0, '#/slots'),
        statTile('Unread messages', s.unreadMessages || 0, '#/inbox')
      ]));
      body.appendChild(h('div', { class: 'layout-sidebar' },
        h('div', { class: 'stack' },
          listCard('Requests waiting for you', 'Review queue', '#/appointments', { items: (r[1].items || []).slice(0, 5), error: r[1].error },
            'No pending requests. Nice and quiet.', function (a) { return kit.apptItem(a, 'student'); }),
          listCard('Upcoming approved', null, null, approved, 'Nothing approved yet.', function (a) { return kit.apptItem(a, 'student'); })),
        quickLinks([['Manage consultation slots', '#/slots', true], ['Class schedule', '#/schedule'], ['Open inbox', '#/inbox'], ['Edit my profile', '#/profile']])));
    });
  }

  /* ---------- admin ---------- */
  var STATUS_ORDER = ['PENDING', 'APPROVED', 'RESCHEDULE_PROPOSED', 'COMPLETED', 'REJECTED', 'CANCELLED'];

  function renderAdmin(container, ctx) {
    var body = shell(container, ctx, 'A quick look at users, bookings and campus activity.');
    return Promise.all([UC.api.get('/api/dashboard'), UC.api.get('/api/admin/overview')]).then(function (r) {
      var o = r[1] || {}, u = o.users || {}, byStatus = o.appointmentsByStatus || {};
      var total = STATUS_ORDER.reduce(function (sum, k) { return sum + (byStatus[k] || 0); }, 0);
      UC.dom.clear(body);
      body.appendChild(h('div', { class: 'grid grid--4' }, [
        statTile('Users', u.total || 0, '#/admin/users', (u.students || 0) + ' students, ' + (u.teachers || 0) + ' teachers, ' + (u.admins || 0) + ' admin'),
        statTile('Appointments', total, '#/admin/users', 'All statuses combined'),
        statTile('Announcements', o.announcements || 0, '#/admin/notices'),
        statTile('Departments', o.departments || 0, '#/admin/departments')
      ]));

      var max = Math.max(1, total);
      var bars = STATUS_ORDER.map(function (k) {
        var n = byStatus[k] || 0, fill = h('span', { class: 'bar__fill bar__fill--' + k.toLowerCase() });
        fill.style.width = Math.round((n / max) * 100) + '%';
        var num = h('span', { class: 'bar-row__num' }, '0');
        ui.countUp(num, n);
        return h('li', { class: 'bar-row' }, ui.badge(k), h('span', { class: 'bar', aria: { hidden: 'true' } }, fill), num);
      });
      var feed = (o.recentActivity || []).length
        ? h('ul', { class: 'list' }, o.recentActivity.map(function (a) {
          return h('li', { class: 'list__item' }, h('div', { class: 'list__main' }, h('p', { class: 'list__title' }, a.text),
            h('div', { class: 'list__meta' }, UC.fmt.dateTime(a.when))));
        }))
        : h('p', { class: 'card__body muted' }, 'No recent activity.');
      body.appendChild(h('div', { class: 'layout-sidebar' },
        h('div', { class: 'stack' },
          kit.section('Appointments by status', null, null, h('ul', { class: 'list bar-list' }, bars)),
          kit.section('Recent activity', null, null, feed)),
        quickLinks([['Manage users', '#/admin/users', true], ['Manage departments', '#/admin/departments'], ['Manage notices', '#/admin/notices']])));
    });
  }

  UC.pages.register('dashboard', { roles: ['STUDENT'], title: 'Dashboard', manualFocus: false, render: renderStudent });
  UC.pages.register('dashboard', { roles: ['TEACHER'], title: 'Dashboard', render: renderTeacher });
  UC.pages.register('dashboard', { roles: ['ADMIN'], title: 'Dashboard', render: renderAdmin });
})();
