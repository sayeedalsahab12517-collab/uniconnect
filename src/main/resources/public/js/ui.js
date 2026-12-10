/* ==========================================================================
   UniConnect - js/ui.js
   DOM builder, formatters and reusable UI pieces (toast, modal, confirm, badge,
   skeleton, empty state, hero, count-up, form fields). Documented in the header
   of js/app.js. Text is ALWAYS inserted with textContent / text nodes - never
   innerHTML - so user data cannot inject markup.
   ========================================================================== */
(function () {
  'use strict';
  var UC = (window.UC = window.UC || {});
  var IMG_V = '?v=1';

  function reduced() {
    return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
  }

  /* ------------------------------------------------------------------ dom */
  var URL_ATTRS = { href: 1, src: 1, action: 1, formaction: 1 };
  var PROP_ATTRS = { value: 1, checked: 1, selected: 1, disabled: 1, readOnly: 1, required: 1, multiple: 1, hidden: 1 };

  function append(el, child) {
    if (child === null || child === undefined || child === false || child === true) return;
    if (Array.isArray(child)) { child.forEach(function (c) { append(el, c); }); return; }
    if (child.nodeType) { el.appendChild(child); return; }
    el.appendChild(document.createTextNode(String(child)));
  }

  /** h('div', {class:'card', dataset:{id:1}, aria:{label:'x'}, onclick:fn}, 'text', childNode, [..]) */
  function h(tag, attrs) {
    var el = document.createElement(tag);
    if (attrs && typeof attrs === 'object' && !attrs.nodeType && !Array.isArray(attrs)) {
      Object.keys(attrs).forEach(function (k) {
        var v = attrs[k];
        if (v === null || v === undefined || v === false) return;
        if (k === 'class' || k === 'className') {
          el.className = Array.isArray(v) ? v.filter(Boolean).join(' ') : String(v);
        } else if (k === 'dataset') {
          Object.keys(v).forEach(function (d) { if (v[d] !== null && v[d] !== undefined) el.dataset[d] = String(v[d]); });
        } else if (k === 'aria') {
          Object.keys(v).forEach(function (a) { if (v[a] !== null && v[a] !== undefined && v[a] !== false) el.setAttribute('aria-' + a, String(v[a])); });
        } else if (k === 'style' && typeof v === 'object') {
          Object.keys(v).forEach(function (s) { el.style[s] = v[s]; });
        } else if (k.slice(0, 2) === 'on' && typeof v === 'function') {
          el.addEventListener(k.slice(2).toLowerCase(), v);
        } else if (k === 'for') {
          el.htmlFor = String(v);
        } else if (PROP_ATTRS[k]) {
          el[k] = v;
          if (k === 'hidden' || k === 'disabled' || k === 'required') el.setAttribute(k, '');
        } else if (v === true) {
          el.setAttribute(k, '');
        } else {
          var sv = String(v);
          if (URL_ATTRS[k.toLowerCase()] && /^\s*(javascript|data|vbscript):/i.test(sv)) return;   // never allow script URLs
          el.setAttribute(k, sv);
        }
      });
      for (var i = 2; i < arguments.length; i++) append(el, arguments[i]);
    } else {
      for (var j = 1; j < arguments.length; j++) append(el, arguments[j]);   // attrs omitted
    }
    return el;
  }
  function clear(node) { while (node && node.firstChild) node.removeChild(node.firstChild); return node; }
  function qs(sel, root) { return (root || document).querySelector(sel); }
  function qsa(sel, root) { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); }
  UC.dom = { h: h, clear: clear, qs: qs, qsa: qsa };

  /* ------------------------------------------------------------------ fmt */
  var MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  var DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  var LONG_MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  var LONG_DAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];

  function parseDate(s) {          // 'YYYY-MM-DD' (or ISO date-time) -> local Date, no timezone shift
    if (s instanceof Date) return s;
    var m = /^(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2}))?/.exec(String(s || ''));
    if (!m) return null;
    return new Date(+m[1], +m[2] - 1, +m[3], m[4] ? +m[4] : 0, m[5] ? +m[5] : 0);
  }
  function time(s) {               // 'HH:mm' -> '9:05 AM'
    var m = /^(\d{1,2}):(\d{2})/.exec(String(s || ''));
    if (!m) return s ? String(s) : '';
    var hh = +m[1], ap = hh >= 12 ? 'PM' : 'AM';
    return ((hh % 12) || 12) + ':' + m[2] + ' ' + ap;
  }
  function date(s) {               // '2026-12-05' -> 'Sat, 5 Dec 2026'
    var d = parseDate(s);
    return d ? DAYS[d.getDay()] + ', ' + d.getDate() + ' ' + MONTHS[d.getMonth()] + ' ' + d.getFullYear() : (s ? String(s) : '');
  }
  function dateTime(s) {           // '2026-12-01T10:30:00' -> '1 Dec 2026, 10:30 AM'
    var d = parseDate(s);
    if (!d) return s ? String(s) : '';
    var hh = String(d.getHours()).padStart(2, '0'), mm = String(d.getMinutes()).padStart(2, '0');
    return d.getDate() + ' ' + MONTHS[d.getMonth()] + ' ' + d.getFullYear() + ', ' + time(hh + ':' + mm);
  }
  function longDate(d) {           // 'Wednesday, 2 December 2026'
    d = d || new Date();
    return LONG_DAYS[d.getDay()] + ', ' + d.getDate() + ' ' + LONG_MONTHS[d.getMonth()] + ' ' + d.getFullYear();
  }
  function timeRange(a, b) { return time(a) + ' - ' + time(b); }
  function slot(sl) { return sl ? date(sl.date) + ', ' + timeRange(sl.start, sl.end) : ''; }
  function initials(name) {
    var p = String(name || '?').replace(/^(dr|prof|mr|mrs|ms)\.?\s+/i, '').trim().split(/\s+/);
    return ((p[0] || '?')[0] + (p.length > 1 ? p[p.length - 1][0] : '')).toUpperCase();
  }
  UC.fmt = { date: date, time: time, dateTime: dateTime, longDate: longDate, timeRange: timeRange, slot: slot, initials: initials };

  /* ------------------------------------------------------------------ ui */
  var ui = {};
  var uid = 0;
  function nextId(prefix) { uid += 1; return (prefix || 'uc') + '-' + uid; }
  ui.nextId = nextId;

  /* --- toast ------------------------------------------------------------ */
  ui.toast = function (message, type) {
    var region = document.getElementById('toast-region');
    if (!region) return null;
    type = type || 'info';
    var el = h('div', { class: 'toast toast--' + type, role: type === 'error' ? 'alert' : 'status' },
      h('span', { class: 'toast__msg' }, message),
      h('button', { type: 'button', class: 'toast__close', aria: { label: 'Dismiss message' }, onclick: function () { dismiss(); } }, '×'));
    var timer = 0, gone = false;
    function dismiss() {
      if (gone) return; gone = true; clearTimeout(timer);
      if (reduced()) { remove(); return; }
      el.classList.add('is-leaving');
      setTimeout(remove, 200);
    }
    function remove() { if (el.parentNode) el.parentNode.removeChild(el); }
    region.appendChild(el);
    while (region.children.length > 4) region.removeChild(region.firstChild);
    timer = setTimeout(dismiss, type === 'error' ? 8000 : 4500);
    return { dismiss: dismiss };
  };

  /* --- modal ------------------------------------------------------------ */
  var FOCUSABLE = 'a[href],button:not([disabled]),input:not([disabled]):not([type="hidden"]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])';
  var modalStack = [];

  /**
   * ui.modal({title, body, footer, wide, danger, closeLabel, initialFocus, dismissable=true})
   * body: Node|string; footer: array of Nodes (buttons). Returns {el, close(result), closed:Promise<result>}.
   * Escape and backdrop click close with result undefined (unless dismissable:false).
   */
  ui.modal = function (opts) {
    opts = opts || {};
    var titleId = nextId('modal-title'), bodyId = nextId('modal-body');
    var opener = document.activeElement;
    var resolve, closed = new Promise(function (r) { resolve = r; });
    var done = false;
    var dismissable = opts.dismissable !== false;

    var closeBtn = dismissable ? h('button', { type: 'button', class: 'modal__close', aria: { label: 'Close dialog' }, onclick: function () { api.close(); } }, '×') : null;
    var dialog = h('div', { class: ['modal', opts.wide ? 'modal--wide' : '', opts.danger ? 'modal--danger' : ''], role: opts.role || 'dialog',
        aria: { modal: 'true', labelledby: titleId, describedby: bodyId }, tabindex: '-1' },
      h('div', { class: 'modal__header' }, h('h2', { class: 'modal__title', id: titleId }, opts.title || ''), closeBtn),
      h('div', { class: 'modal__body', id: bodyId }, opts.body),
      opts.footer && opts.footer.length ? h('div', { class: 'modal__footer' }, opts.footer) : null);
    var backdrop = h('div', { class: 'modal-backdrop' }, dialog);
    var pageEl = document.getElementById('page');

    function items() {
      return Array.prototype.filter.call(dialog.querySelectorAll(FOCUSABLE), function (n) { return n.offsetParent !== null || n === document.activeElement; });
    }
    function onKey(e) {
      if (modalStack[modalStack.length - 1] !== api) return;
      if (e.key === 'Escape' && dismissable) { e.preventDefault(); e.stopPropagation(); api.close(); return; }
      if (e.key !== 'Tab') return;
      var list = items();
      if (!list.length) { e.preventDefault(); dialog.focus(); return; }
      var first = list[0], last = list[list.length - 1];
      if (e.shiftKey && (document.activeElement === first || document.activeElement === dialog)) { e.preventDefault(); last.focus(); }
      else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
      else if (!dialog.contains(document.activeElement)) { e.preventDefault(); first.focus(); }
    }
    backdrop.addEventListener('mousedown', function (e) { if (e.target === backdrop && dismissable) api.close(); });

    var api = {
      el: dialog,
      closed: closed,
      close: function (result) {
        if (done) return; done = true;
        document.removeEventListener('keydown', onKey, true);
        modalStack.splice(modalStack.indexOf(api), 1);
        if (backdrop.parentNode) backdrop.parentNode.removeChild(backdrop);
        if (!modalStack.length) {
          document.body.classList.remove('has-modal');
          if (pageEl) { pageEl.removeAttribute('aria-hidden'); if ('inert' in pageEl) pageEl.inert = false; }
        }
        if (opener && opener.focus && document.body.contains(opener)) { try { opener.focus(); } catch (e) { /* ignore */ } }
        if (opts.onClose) opts.onClose(result);
        resolve(result);
      }
    };

    document.body.appendChild(backdrop);
    document.body.classList.add('has-modal');
    if (pageEl) { pageEl.setAttribute('aria-hidden', 'true'); if ('inert' in pageEl) pageEl.inert = true; }
    modalStack.push(api);
    document.addEventListener('keydown', onKey, true);
    var target = opts.initialFocus || dialog.querySelector('[data-autofocus]') || dialog.querySelector('input,select,textarea') || dialog.querySelector('.modal__footer .btn') || dialog;
    target.focus();
    return api;
  };

  /** ui.confirm({title,message,confirmLabel,cancelLabel,danger}) -> Promise<boolean> */
  ui.confirm = function (opts) {
    opts = opts || {};
    var m;
    var cancel = h('button', { type: 'button', class: 'btn btn--secondary', dataset: { autofocus: '1' }, onclick: function () { m.close(false); } }, opts.cancelLabel || 'Cancel');
    var ok = h('button', { type: 'button', class: 'btn ' + (opts.danger ? 'btn--danger' : 'btn--primary'), onclick: function () { m.close(true); } }, opts.confirmLabel || 'Confirm');
    m = ui.modal({
      title: opts.title || 'Are you sure?', danger: !!opts.danger, role: opts.danger ? 'alertdialog' : 'dialog',
      body: h('p', null, opts.message || ''), footer: [cancel, ok], initialFocus: cancel
    });
    return m.closed.then(function (r) { return r === true; });
  };

  /* --- badge / skeleton / empty / error --------------------------------- */
  var STATUS_LABEL = {
    PENDING: 'Pending', APPROVED: 'Approved', REJECTED: 'Rejected', RESCHEDULE_PROPOSED: 'Reschedule proposed',
    CANCELLED: 'Cancelled', COMPLETED: 'Completed', AVAILABLE: 'Available', BOOKED: 'Booked', BLOCKED: 'Blocked'
  };
  /** ui.badge('PENDING'[, label]) -> <span class="badge badge--pending">Pending</span> (PENDING pulses via CSS) */
  ui.badge = function (status, label) {
    var key = String(status || '').toUpperCase();
    var text = label || STATUS_LABEL[key] || (key.charAt(0) + key.slice(1).toLowerCase().replace(/_/g, ' '));
    return h('span', { class: 'badge badge--' + (key.toLowerCase() || 'neutral') }, text);
  };

  ui.skeleton = function (n) {
    var g = h('div', { class: 'skeleton-group', role: 'status' }, h('span', { class: 'visually-hidden' }, 'Loading…'));
    for (var i = 0; i < (n || 3); i++) g.appendChild(h('div', { class: 'skeleton', aria: { hidden: 'true' } }));
    return g;
  };

  /** ui.emptyState('no-appointments'|'no-notices'|'no-messages', title, text, actionNode?) */
  ui.emptyState = function (imgName, title, text, action) {
    var safe = String(imgName || '').replace(/[^a-z-]/g, '');
    return h('div', { class: 'empty', role: 'status' },
      safe ? h('img', { class: 'empty__img', src: 'assets/img/' + safe + '.svg' + IMG_V, alt: '', aria: { hidden: 'true' }, width: 220, height: 160 }) : null,
      h('h2', { class: 'empty__title' }, title || ''),
      text ? h('p', { class: 'empty__text' }, text) : null,
      action || null);
  };

  /** ui.errorState(err, retryFn?) - friendly failure card with an optional "Try again" button */
  ui.errorState = function (err, retry) {
    return h('div', { class: 'alert alert--error', role: 'alert' },
      h('div', { class: 'stack-sm' },
        h('strong', null, 'We could not load this page.'),
        h('div', { class: 'alert__body' }, (err && err.message) || 'Please try again.'),
        retry ? h('button', { type: 'button', class: 'btn btn--secondary btn--sm', onclick: retry }, 'Try again') : null));
  };

  /** ui.pageHead(title, subtitle?, actionsArray?) -> .page-head with the page <h1> */
  ui.pageHead = function (title, sub, actions) {
    return h('div', { class: 'page-head' },
      h('div', null, h('h1', null, title), sub ? h('p', { class: 'page-head__sub' }, sub) : null),
      actions && actions.length ? h('div', { class: 'page-actions' }, actions) : null);
  };

  ui.avatar = function (name) { return h('span', { class: 'avatar', aria: { hidden: 'true' } }, UC.fmt.initials(name)); };

  /** ui.setLoading(button, true, 'Saving...') toggles the spinner state and disables the button */
  ui.setLoading = function (btn, on, text) {
    if (!btn) return;
    if (on) {
      btn.dataset.label = btn.textContent;
      btn.classList.add('is-loading'); btn.disabled = true; btn.setAttribute('aria-busy', 'true');
      if (text) btn.textContent = text;
    } else {
      btn.classList.remove('is-loading'); btn.disabled = false; btn.removeAttribute('aria-busy');
      if (btn.dataset.label) { btn.textContent = btn.dataset.label; delete btn.dataset.label; }
    }
  };

  /* --- form fields ------------------------------------------------------- */
  /**
   * ui.field({name,label,type='text',required,hint,placeholder,autocomplete,value,options,rows,min,max,as})
   *   -> {el, input, setError(msg), clearError()}
   * as: 'input' (default) | 'select' (options:[{value,label}]) | 'textarea'. The error element is linked
   * with aria-describedby and aria-invalid; pass API `fields` to ui.showFieldErrors(fieldMap, errorFields).
   */
  ui.field = function (o) {
    var id = o.id || nextId('f-' + o.name), errId = id + '-error', hintId = id + '-hint';
    var kind = o.as || 'input';
    var control;
    var common = { id: id, name: o.name, class: kind === 'select' ? 'select' : kind === 'textarea' ? 'textarea' : 'input', required: !!o.required,
      autocomplete: o.autocomplete, placeholder: o.placeholder, maxlength: o.maxlength, aria: { describedby: (o.hint ? hintId + ' ' : '') + errId } };
    if (kind === 'select') {
      control = h('select', common, (o.options || []).map(function (op) { return h('option', { value: op.value }, op.label); }));
      if (o.value !== undefined && o.value !== null) control.value = String(o.value);
    } else if (kind === 'textarea') {
      common.rows = o.rows || 4; control = h('textarea', common);
      if (o.value) control.value = o.value;
    } else {
      common.type = o.type || 'text'; common.min = o.min; common.max = o.max; common.inputmode = o.inputmode; common.step = o.step;
      control = h('input', common);
      if (o.value !== undefined && o.value !== null) control.value = String(o.value);
    }
    var err = h('div', { class: 'field__error', id: errId });
    var wrap = h('div', { class: 'field' },
      h('label', { class: 'field__label', for: id }, o.label, o.required ? h('span', { class: 'req', aria: { hidden: 'true' } }, '*') : null),
      control,
      o.hint ? h('div', { class: 'field__hint', id: hintId }, o.hint) : null,
      err);
    var api = {
      el: wrap, input: control, error: err,
      setError: function (msg) {
        err.textContent = msg || '';
        wrap.classList.toggle('has-error', !!msg);
        if (msg) control.setAttribute('aria-invalid', 'true'); else control.removeAttribute('aria-invalid');
      },
      clearError: function () { api.setError(''); }
    };
    control.addEventListener('input', function () { if (wrap.classList.contains('has-error')) api.clearError(); });
    return api;
  };

  /** ui.showFieldErrors({email: api}, errorFieldsMap) -> first field with an error (focused) or null */
  ui.showFieldErrors = function (fieldApis, errorFields) {
    var first = null;
    Object.keys(fieldApis).forEach(function (k) { fieldApis[k].clearError(); });
    Object.keys(errorFields || {}).forEach(function (k) {
      if (fieldApis[k]) { fieldApis[k].setError(errorFields[k]); if (!first) first = fieldApis[k]; }
    });
    if (first) first.input.focus();
    return first;
  };

  /* --- count-up --------------------------------------------------------- */
  ui.countUp = function (el, n, ms) {
    var target = Number(n) || 0;
    if (reduced() || target === 0) { el.textContent = String(target); return; }
    var dur = ms || 800, start = 0;
    el.textContent = '0';
    function tick(ts) {
      if (!el.isConnected) return;
      if (!start) start = ts;
      var t = Math.min((ts - start) / dur, 1), eased = 1 - Math.pow(1 - t, 3);
      el.textContent = String(Math.round(target * eased));
      if (t < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  };

  /* --- hero strip -------------------------------------------------------- */
  /** ui.hero(user, subtitle) -> <section class="hero"> with campus art, bg-network canvas, name, role, today's date */
  ui.hero = function (user, subtitle) {
    var canvas = h('canvas', { class: 'hero__canvas', aria: { hidden: 'true' } });
    var first = String((user && user.name) || '').replace(/^(dr|prof)\.?\s+/i, '').split(/\s+/)[0] || 'there';
    var el = h('section', { class: 'hero', aria: { label: 'Welcome' } },
      h('div', { class: 'hero__art', aria: { hidden: 'true' } }),
      canvas,
      h('div', { class: 'hero__scrim', aria: { hidden: 'true' } }),
      h('div', { class: 'hero__content' },
        h('p', { class: 'hero__eyebrow' }, UC.fmt.longDate(new Date())),
        h('h1', { class: 'hero__title' }, 'Welcome, ' + (user && /^(dr|prof)/i.test(user.name || '') ? user.name : first)),
        subtitle ? h('p', { class: 'hero__sub' }, subtitle) : null,
        h('div', { class: 'hero__meta' }, h('span', { class: 'hero__role' }, (user && user.roleLabel) || ''),
          user && user.department ? h('span', { class: 'hero__role' }, user.department) : null)));
    if (UC.bgNetwork && UC.app && UC.app.onCleanup) {
      var handle = null;
      // mount once the element is in the page (canvas needs a measured size)
      requestAnimationFrame(function () {
        if (!canvas.isConnected) return;
        handle = UC.bgNetwork.mount(canvas, { variant: 'navy' });
      });
      UC.app.onCleanup(function () { if (handle) handle.destroy(); handle = { destroy: function () {} }; });
    }
    return el;
  };

  UC.ui = ui;
})();
