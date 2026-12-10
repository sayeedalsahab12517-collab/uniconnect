/* ==========================================================================
   UniConnect - js/intro.js
   Cinematic splash controller. The timeline itself is pure CSS (css/intro.css)
   so it keeps running at 60 fps and hides itself after 4.5 s even if this file
   never loads. This script only adds: once-per-session logic, Skip button +
   Enter / Space / Escape, focus handling, aria-hidden on the page behind, and
   removal of the overlay from the DOM.

     UC.intro.shouldPlay()   -> boolean (false once seen this session / page load)
     UC.intro.play(opts?)    -> (re)creates the overlay and plays it; opts.force skips the once-check
     UC.intro.cancel()       -> remove at once without animation (signed-in users)
     UC.intro.onDone(fn)     -> run fn when the intro closes; returns false when no intro is active
     UC.intro.active         -> boolean
   ========================================================================== */
(function () {
  'use strict';
  var UC = (window.UC = window.UC || {});
  var KEY = 'uc.intro.seen';
  var DONE_EVENTS = { 'uc-intro-exit': 1, 'uc-intro-rm': 1, 'uc-intro-skip': 1, 'uc-intro-failsafe': 1 };

  var root = document.documentElement;
  var overlay = document.getElementById('uc-intro');
  var template = overlay ? overlay.cloneNode(true) : null;   // pristine copy for "Replay intro"
  var playedThisLoad = false;
  var current = null;                                          // state of the running intro
  var doneCallbacks = [];

  function seen() {
    try { return window.sessionStorage.getItem(KEY) === '1'; } catch (e) { return false; }
  }
  function markSeen() {
    playedThisLoad = true;
    try { window.sessionStorage.setItem(KEY, '1'); } catch (e) { /* blocked: once per page load */ }
  }
  function reduced() {
    return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
  }
  function shouldPlay() { return !playedThisLoad && !seen(); }

  function setBehind(hidden) {
    var page = document.getElementById('page');
    if (!page) return;
    if (hidden) { page.setAttribute('aria-hidden', 'true'); if ('inert' in page) page.inert = true; }
    else { page.removeAttribute('aria-hidden'); if ('inert' in page) page.inert = false; }
  }

  function finish(state, silent) {
    if (!state || state.done) return;
    state.done = true;
    clearTimeout(state.timer);
    document.removeEventListener('keydown', state.onKey, true);
    state.el.removeEventListener('animationend', state.onEnd);
    state.el.classList.add('is-finished');                     // pointer-events:none first ...
    if (state.el.parentNode) state.el.parentNode.removeChild(state.el);   // ... then gone for good
    setBehind(false);
    root.classList.remove('intro-active');
    if (current === state) current = null;
    UC.intro.active = false;
    if (silent) { doneCallbacks = []; return; }
    var cbs = doneCallbacks; doneCallbacks = [];
    if (cbs.length) {
      cbs.forEach(function (fn) { try { fn(); } catch (e) { /* ignore */ } });
    } else if (state.prev && document.body.contains(state.prev) && state.prev.focus) {
      try { state.prev.focus(); } catch (e) { /* ignore */ }   // focus restored (replay case)
    }
  }

  function skip(state) {
    if (!state || state.done || state.skipping) return;
    state.skipping = true;
    state.el.classList.add('is-skipping');
    clearTimeout(state.timer);
    state.timer = setTimeout(function () { finish(state); }, 350);
  }

  function attach(el, prev) {
    var state = { el: el, prev: prev, done: false, skipping: false, timer: 0 };
    var btn = el.querySelector('#uc-intro-skip') || el.querySelector('.intro__skip');
    state.onKey = function (e) {
      var k = e.key;
      if (k === 'Enter' || k === ' ' || k === 'Spacebar' || k === 'Escape' || k === 'Esc') {
        e.preventDefault(); e.stopPropagation(); skip(state);
      } else if (k === 'Tab') {
        e.preventDefault(); if (btn) btn.focus();               // simple focus trap: only the Skip button
      }
    };
    state.onEnd = function (e) {
      if (e.target === el && DONE_EVENTS[e.animationName]) finish(state);
    };
    document.addEventListener('keydown', state.onKey, true);
    el.addEventListener('animationend', state.onEnd);
    if (btn) btn.addEventListener('click', function () { skip(state); });
    // JS backstop (CSS fail-safe hides it at 4.5 s regardless)
    state.timer = setTimeout(function () { finish(state); }, reduced() ? 1500 : 4700);
    root.classList.add('intro-active');
    setBehind(true);
    UC.intro.active = true;
    if (btn) { try { btn.focus({ preventScroll: true }); } catch (e) { btn.focus(); } }
    current = state;
    return state;
  }

  function play(opts) {
    opts = opts || {};
    if (current) return;
    if (!opts.force && !shouldPlay()) return;
    var prev = document.activeElement;
    var el = document.getElementById('uc-intro');
    if (!el) {                                                  // replay: re-create the overlay
      if (!template) return;
      el = template.cloneNode(true);
      document.body.insertBefore(el, document.getElementById('page'));
    }
    markSeen();
    attach(el, prev);
  }

  UC.intro = {
    active: false,
    shouldPlay: shouldPlay,
    play: function (opts) { play(Object.assign({ force: true }, opts)); },
    cancel: function () { if (current) finish(current, true); else if (overlay && overlay.parentNode) overlay.parentNode.removeChild(overlay); root.classList.remove('intro-active'); setBehind(false); UC.intro.active = false; },
    onDone: function (fn) { if (!current) return false; doneCallbacks.push(fn); return true; }
  };

  /* ---- boot: the overlay is already in the HTML so it paints with the first frame ---- */
  if (overlay) {
    if (shouldPlay()) { markSeen(); attach(overlay, null); }
    else if (overlay.parentNode) { overlay.parentNode.removeChild(overlay); }   // already seen this session
  }
})();
