/* ==========================================================================
   UniConnect - js/pages/notifications.js
   The signed-in user's notifications; mark one or all as read.
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui, kit = UC.kit;
  var KIND = { APPOINTMENT: 'Appointment', ANNOUNCEMENT: 'Notice', SYSTEM: 'System' };

  function render(container) {
    var list = h('div', { aria: { live: 'polite' } }, ui.skeleton(3));
    var markAll = h('button', { type: 'button', class: 'btn btn--secondary', onclick: function () {
      UC.api.post('/api/notifications/read-all').then(function () { ui.toast('All notifications marked as read.', 'success'); load(); }, kit.fail);
    } }, 'Mark all as read');
    container.appendChild(ui.pageHead('Notifications', 'Updates about your appointments and notices.', [markAll]));
    container.appendChild(list);

    function row(n) {
      return h('li', { class: 'list__item' + (n.read ? '' : ' is-unread') },
        h('div', { class: 'list__main' },
          h('p', { class: 'list__title' }, n.title),
          h('div', { class: 'list__meta' }, (KIND[n.kind] || n.kind) + ' - ' + UC.fmt.dateTime(n.createdAt)),
          h('p', null, n.body)),
        n.read ? null : h('button', { type: 'button', class: 'btn btn--ghost btn--sm', onclick: function () {
          UC.api.post('/api/notifications/' + n.id + '/read').then(load, kit.fail);
        } }, 'Mark read'));
    }

    function load() {
      return UC.api.get('/api/notifications').then(function (data) {
        UC.dom.clear(list);
        markAll.disabled = data.unread === 0;
        if (!data.items.length) { list.appendChild(ui.emptyState('no-notices', 'No notifications yet', 'You will see updates here.')); return; }
        list.appendChild(h('section', { class: 'card card--flush' }, h('ul', { class: 'list' }, data.items.map(row))));
        UC.app.refreshBadge();
      }, function (err) { UC.dom.clear(list); list.appendChild(ui.errorState(err, load)); });
    }
    return load();
  }

  UC.pages.register('notifications', { roles: null, title: 'Notifications', render: render });
})();
