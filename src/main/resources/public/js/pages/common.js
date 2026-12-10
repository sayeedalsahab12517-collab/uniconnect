/* ==========================================================================
   UniConnect - js/pages/common.js
   Small helpers shared by the role pages (UC.kit). Loaded BEFORE the other
   page files. Nothing here touches the network except through UC.api.

     UC.kit.fail(err)                    error toast from an ApiError
     UC.kit.invalid(fields, msg?)        build a client-side VALIDATION ApiError
     UC.kit.todayISO()                   'YYYY-MM-DD' for today (local time)
     UC.kit.debounce(fn, ms)             delay a handler (used by search boxes)
     UC.kit.focus(el)                    move keyboard focus to a container
     UC.kit.pills(options, value, onChange, label)  filter buttons (aria-pressed)
     UC.kit.formModal({...})             modal with a form, inline errors, busy button
     UC.kit.act(confirmOpts, run, okMsg) confirm dialog -> run() -> toast
     UC.kit.apptItem(appt, who)          one row of an appointment list
     UC.kit.groupBy(list, keyFn)         [[key, items], ...] keeping first-seen order
   ========================================================================== */
(function () {
  'use strict';
  var UC = window.UC, h = UC.dom.h, ui = UC.ui;
  var kit = {};

  function pad(n) { return n < 10 ? '0' + n : String(n); }

  kit.fail = function (err) {
    ui.toast((err && err.message) || 'Something went wrong. Please try again.', 'error');
  };

  /** Same shape as a server validation error, so forms handle both the same way. */
  kit.invalid = function (fields, message) {
    return new UC.api.ApiError(400, 'VALIDATION', message || 'Please fix the highlighted fields.', fields);
  };

  kit.todayISO = function () {
    var d = new Date();
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
  };

  kit.nowHM = function () {
    var d = new Date();
    return pad(d.getHours()) + ':' + pad(d.getMinutes());
  };

  kit.debounce = function (fn, ms) {
    var t = 0;
    return function () {
      var args = arguments, self = this;
      clearTimeout(t);
      t = setTimeout(function () { fn.apply(self, args); }, ms);
    };
  };

  kit.focus = function (el) {
    if (!el || !el.isConnected) return;
    if (!el.hasAttribute('tabindex')) el.setAttribute('tabindex', '-1');
    try { el.focus({ preventScroll: true }); } catch (e) { el.focus(); }
  };

  kit.groupBy = function (list, keyFn) {
    var order = [], map = {};
    list.forEach(function (item) {
      var k = keyFn(item);
      if (!map[k]) { map[k] = []; order.push(k); }
      map[k].push(item);
    });
    return order.map(function (k) { return [k, map[k]]; });
  };

  /** Row of filter buttons; exactly one is pressed. options: [{value,label}] */
  kit.pills = function (options, value, onChange, label) {
    var btns = {};
    function set(v) {
      Object.keys(btns).forEach(function (k) { btns[k].setAttribute('aria-pressed', k === v ? 'true' : 'false'); });
    }
    var el = h('div', { class: 'pill-group', role: 'group', aria: { label: label } }, options.map(function (o) {
      var b = h('button', { type: 'button', class: 'pill', aria: { pressed: o.value === value ? 'true' : 'false' },
        onclick: function () { set(o.value); onChange(o.value); } }, o.label);
      btns[o.value] = b;
      return b;
    }));
    return { el: el, set: set };
  };

  /**
   * Modal that wraps a <form>.
   *   fields    {name: fieldApi}  (UC.ui.field results, or objects with el/input/setError/clearError)
   *   onSubmit  function() -> Promise|value. Throw / reject with an ApiError to show errors:
   *             err.fields are placed under the inputs, anything else goes to the alert at the top.
   * Resolves modal.closed with the value the promise gave (true when it gave nothing).
   */
  kit.formModal = function (o) {
    var formId = ui.nextId('form');
    var alertBox = h('div', { class: 'alert alert--error', role: 'alert', hidden: true });
    var m, submit;
    var form = h('form', { class: 'form', id: formId, novalidate: true, onsubmit: function (e) {
      e.preventDefault();
      alertBox.hidden = true; alertBox.textContent = '';
      var p;
      try { p = Promise.resolve(o.onSubmit()); } catch (err) { p = Promise.reject(err); }
      ui.setLoading(submit, true, 'Saving…');
      p.then(function (result) {
        m.close(result === undefined ? true : result);
      }, function (err) {
        ui.setLoading(submit, false);
        var first = ui.showFieldErrors(o.fields, err && err.fields);
        if (!first) { alertBox.textContent = (err && err.message) || 'Something went wrong. Please try again.'; alertBox.hidden = false; }
      });
    } },
      alertBox,
      o.intro || null,
      Object.keys(o.fields).map(function (k) { return o.fields[k].el; }),
      o.extra || null);
    submit = h('button', { type: 'submit', class: 'btn ' + (o.danger ? 'btn--danger' : 'btn--primary'), form: formId }, o.submitLabel || 'Save');
    var cancel = h('button', { type: 'button', class: 'btn btn--secondary', onclick: function () { m.close(); } }, 'Cancel');
    m = ui.modal({ title: o.title, body: form, footer: [cancel, submit], wide: o.wide });
    return m;
  };

  /** confirm dialog, then run() (must return a Promise), then a success toast. Resolves true when it ran OK. */
  kit.act = function (confirmOpts, run, okMsg) {
    return ui.confirm(confirmOpts).then(function (yes) {
      if (!yes) return false;
      return run().then(function () {
        if (okMsg) ui.toast(okMsg, 'success');
        return true;
      }, function (err) { kit.fail(err); return false; });
    });
  };

  /** <li class="list__item"> for dashboards. who = 'student' shows the student, otherwise the teacher. */
  kit.apptItem = function (a, who) {
    var name = who === 'student' ? a.studentName : a.teacherName;
    return h('li', { class: 'list__item' },
      ui.avatar(name),
      h('div', { class: 'list__main' },
        h('p', { class: 'list__title' }, name),
        h('div', { class: 'list__meta' }, UC.fmt.slot(a.slot)),
        a.purpose ? h('div', { class: 'list__meta' }, a.purpose) : null),
      ui.badge(a.status, a.statusLabel));
  };

  /** A card section with a heading and optional link, used on the dashboards. */
  kit.section = function (title, linkText, linkHref, content) {
    return h('section', { class: 'card card--flush dash-section' },
      h('div', { class: 'card__header' }, h('h2', { class: 'card__title' }, title),
        linkText ? h('a', { class: 'btn btn--ghost btn--sm', href: linkHref }, linkText) : null),
      content);
  };

  UC.kit = kit;
})();
