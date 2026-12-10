/* ==========================================================================
   UniConnect - js/bg-network.js
   "Connected network" canvas: softly drifting nodes joined by thin lines.

     var handle = UC.bgNetwork.mount(canvas, { variant: 'light' | 'navy' });
     handle.destroy();     // cancels the frame, observers and listeners

   Rules (spec D): rAF capped at 30 fps, devicePixelRatio capped at 2, node count
   scaled by area (24..70, halved when hardwareConcurrency <= 2), paused while the
   tab is hidden or the canvas is off-screen, ONE static frame (no loop) under
   prefers-reduced-motion, debounced resize, colours read from CSS variables
   (alpha 10-18% on light, 25-40% on navy). If canvas is unsupported the element
   is removed so the CSS gradient behind it remains.
   ========================================================================== */
(function () {
  'use strict';
  var UC = (window.UC = window.UC || {});

  var FRAME_MS = 1000 / 30;
  var ALPHA = {
    light: { node: 0.18, line: 0.14 },
    navy:  { node: 0.40, line: 0.30 }
  };

  function cssColor(name, fallback) {
    var raw = '';
    try { raw = getComputedStyle(document.documentElement).getPropertyValue(name).trim(); } catch (e) { /* ignore */ }
    var m = /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(raw);
    if (!m) return fallback;
    var h = m[1];
    if (h.length === 3) h = h[0] + h[0] + h[1] + h[1] + h[2] + h[2];
    return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16)];
  }

  function reducedMotion() {
    return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
  }

  function mount(canvas, options) {
    var variant = options && options.variant === 'navy' ? 'navy' : 'light';
    var ctx = null;
    try { ctx = canvas && canvas.getContext && canvas.getContext('2d'); } catch (e) { ctx = null; }
    if (!ctx) {                                   // fallback: plain gradient from the parent
      if (canvas && canvas.parentNode) canvas.parentNode.removeChild(canvas);
      return { destroy: function () {} };
    }

    canvas.setAttribute('aria-hidden', 'true');
    canvas.setAttribute('role', 'presentation');
    canvas.style.pointerEvents = 'none';

    var nodeRgb = cssColor('--net-node-' + variant, [201, 216, 234]);
    var lineRgb = cssColor('--net-line-' + variant, [143, 184, 222]);
    var alpha = ALPHA[variant];

    var w = 0, h = 0, dpr = 1, nodes = [], linkDist = 140;
    var raf = 0, last = 0, destroyed = false;
    var onScreen = true, tabVisible = !document.hidden, still = reducedMotion();
    var resizeTimer = 0, io = null, ro = null, mq = null;
    var slow = (navigator.hardwareConcurrency || 4) <= 2;

    function rand(a, b) { return a + Math.random() * (b - a); }

    function targetCount() {
      var n = Math.round((w * h) / 30000);
      n = Math.max(24, Math.min(70, n));
      return slow ? Math.max(12, Math.round(n / 2)) : n;
    }

    function layout() {
      var rect = canvas.getBoundingClientRect();
      var nw = Math.round(rect.width), nh = Math.round(rect.height);
      if (!nw || !nh) return false;
      dpr = Math.min(window.devicePixelRatio || 1, 2);
      if (nw === w && nh === h && canvas.width === Math.round(nw * dpr)) return true;   // unchanged
      canvas.width = Math.round(nw * dpr);
      canvas.height = Math.round(nh * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      var oldW = w, oldH = h;
      w = nw; h = nh;
      linkDist = Math.max(90, Math.min(160, Math.sqrt(w * h) / 6));
      var want = targetCount();
      nodes.forEach(function (n) {                // keep nodes inside the new box
        if (oldW) { n.x = n.x / oldW * w; n.y = n.y / oldH * h; }
      });
      while (nodes.length < want) {
        nodes.push({ x: rand(0, w), y: rand(0, h), vx: rand(-9, 9), vy: rand(-7, 7), r: rand(1.3, 2.4) });
      }
      if (nodes.length > want) nodes.length = want;
      return true;
    }

    function draw() {
      ctx.clearRect(0, 0, w, h);
      var i, j, a, b, dx, dy, d, t;
      ctx.lineWidth = 1;
      for (i = 0; i < nodes.length; i++) {
        a = nodes[i];
        for (j = i + 1; j < nodes.length; j++) {
          b = nodes[j];
          dx = a.x - b.x; dy = a.y - b.y;
          if (dx > linkDist || dx < -linkDist || dy > linkDist || dy < -linkDist) continue;
          d = Math.sqrt(dx * dx + dy * dy);
          if (d >= linkDist) continue;
          t = 1 - d / linkDist;
          ctx.strokeStyle = 'rgba(' + lineRgb[0] + ',' + lineRgb[1] + ',' + lineRgb[2] + ',' + (alpha.line * t).toFixed(3) + ')';
          ctx.beginPath(); ctx.moveTo(a.x, a.y); ctx.lineTo(b.x, b.y); ctx.stroke();
        }
      }
      ctx.fillStyle = 'rgba(' + nodeRgb[0] + ',' + nodeRgb[1] + ',' + nodeRgb[2] + ',' + alpha.node + ')';
      for (i = 0; i < nodes.length; i++) {
        a = nodes[i];
        ctx.beginPath(); ctx.arc(a.x, a.y, a.r, 0, 6.2832); ctx.fill();
      }
    }

    function step(dt) {
      for (var i = 0; i < nodes.length; i++) {
        var n = nodes[i];
        n.x += n.vx * dt; n.y += n.vy * dt;
        if (n.x < 0) { n.x = 0; n.vx = Math.abs(n.vx); } else if (n.x > w) { n.x = w; n.vx = -Math.abs(n.vx); }
        if (n.y < 0) { n.y = 0; n.vy = Math.abs(n.vy); } else if (n.y > h) { n.y = h; n.vy = -Math.abs(n.vy); }
      }
    }

    function frame(ts) {
      raf = 0;
      if (destroyed || still || !onScreen || !tabVisible) return;
      raf = requestAnimationFrame(frame);
      if (ts - last < FRAME_MS) return;           // 30 fps cap
      var dt = Math.min((ts - last) / 1000, 0.1);
      last = ts;
      step(dt);
      draw();
    }

    function sync() {                             // start/stop the loop from the current flags
      if (destroyed) return;
      if (still || !onScreen || !tabVisible) {
        if (raf) { cancelAnimationFrame(raf); raf = 0; }
        return;
      }
      if (!raf) { last = 0; raf = requestAnimationFrame(frame); }
    }

    function refresh() {
      if (destroyed) return;
      if (layout()) { draw(); }
      sync();
    }

    function onResize() {
      clearTimeout(resizeTimer);
      resizeTimer = setTimeout(refresh, 150);     // debounced
    }
    function onVisibility() { tabVisible = !document.hidden; sync(); }
    function onMotionChange() { still = reducedMotion(); if (still) { draw(); } sync(); }

    window.addEventListener('resize', onResize);
    document.addEventListener('visibilitychange', onVisibility);
    if (window.matchMedia) {
      mq = window.matchMedia('(prefers-reduced-motion: reduce)');
      if (mq.addEventListener) mq.addEventListener('change', onMotionChange);
    }
    if ('IntersectionObserver' in window) {
      io = new IntersectionObserver(function (entries) {
        onScreen = entries[entries.length - 1].isIntersecting;
        if (onScreen && !w) { refresh(); } else { sync(); }
      });
      io.observe(canvas);
    }
    if ('ResizeObserver' in window) {
      ro = new ResizeObserver(onResize);
      ro.observe(canvas);
    }

    refresh();                                    // first (static, when reduced) frame

    return {
      destroy: function () {
        if (destroyed) return;
        destroyed = true;
        if (raf) cancelAnimationFrame(raf);
        raf = 0;
        clearTimeout(resizeTimer);
        window.removeEventListener('resize', onResize);
        document.removeEventListener('visibilitychange', onVisibility);
        if (mq && mq.removeEventListener) mq.removeEventListener('change', onMotionChange);
        if (io) io.disconnect();
        if (ro) ro.disconnect();
        io = ro = mq = null;
        nodes = [];
        try { ctx.clearRect(0, 0, canvas.width, canvas.height); } catch (e) { /* ignore */ }
      }
    };
  }

  UC.bgNetwork = { mount: mount };
})();
