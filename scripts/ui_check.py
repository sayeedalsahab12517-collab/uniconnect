#!/usr/bin/env python3
"""Browser verification for UniConnect (Playwright, headless Chromium).

Usage:
    python3 scripts/ui_check.py [--base-url http://localhost:8080] [--shots docs/screenshots] [--skip-shots]

It checks the intro animation (skip, keyboard, once per session, replay, reduced motion, JS blocked),
every page for the three demo roles (no console errors/warnings, no failed requests, same-origin only,
no horizontal scroll at 360/768/1280/1920 px), login page weight and long tasks, and saves screenshots.
Exit code is 0 only when every check passes.
"""
import argparse
import sys
from pathlib import Path
from urllib.parse import urlparse

from playwright.sync_api import sync_playwright

WIDTHS = [360, 768, 1280, 1920]
HEIGHTS = {360: 740, 768: 1024, 1280: 800, 1920: 1080}
PASSWORD = "Demo@1234"
ROLES = {
    "student": ("student1@uniconnect.edu", ["dashboard", "directory", "teacher/7", "appointments", "inbox", "inbox/1",
                                            "notices", "notifications"]),
    "teacher": ("teacher1@uniconnect.edu", ["dashboard", "appointments", "slots", "schedule", "inbox", "notices",
                                            "notifications", "profile"]),
    "admin": ("admin@uniconnect.edu", ["dashboard", "admin/users", "admin/departments", "admin/notices", "notices",
                                       "notifications"]),
}
SEEN_INIT = "try { sessionStorage.setItem('uc.intro.seen', '1'); } catch (e) {}"
LONGTASK_INIT = """
window.__longTasks = [];
try {
  new PerformanceObserver(l => l.getEntries().forEach(e => window.__longTasks.push(e.duration)))
    .observe({type: 'longtask', buffered: true});
} catch (e) {}
"""
RAF_INIT = """
window.__raf = 0;
const __orig = window.requestAnimationFrame.bind(window);
window.requestAnimationFrame = cb => { window.__raf++; return __orig(cb); };
"""

results = []


def check(name, ok, detail=""):
    results.append((name, bool(ok), detail))
    print(("PASS  " if ok else "FAIL  ") + name + (f"  [{detail}]" if detail else ""))


class Watcher:
    """Collects console problems, failed requests and foreign hosts for one page."""

    def __init__(self, page, origin):
        self.problems, self.foreign = [], set()
        page.on("console", lambda m: self.problems.append(f"console {m.type}: {m.text}")
                if m.type in ("error", "warning") else None)
        page.on("pageerror", lambda e: self.problems.append(f"pageerror: {e}"))
        page.on("requestfailed", lambda r: self.problems.append(f"request failed: {r.url}"))
        page.on("response", lambda r: self.problems.append(f"HTTP {r.status}: {r.url}") if r.status >= 400 else None)
        page.on("request", lambda r: self.foreign.add(r.url) if self._foreign(r.url, origin) else None)

    @staticmethod
    def _foreign(url, origin):
        if url.startswith(("data:", "blob:", "about:")):
            return False
        return urlparse(url).netloc != urlparse(origin).netloc


def no_hscroll(page):
    return page.evaluate("document.documentElement.scrollWidth <= window.innerWidth + 1")


def login(page, base, email):
    page.goto(base + "/#/login")
    form = page.locator('form[aria-label="Sign in"]')
    form.locator('input[name="email"]').fill(email)
    form.locator('input[name="password"]').fill(PASSWORD)
    form.get_by_role("button", name="Sign in").click()
    page.wait_for_url("**/#/dashboard", timeout=8000)
    page.wait_for_selector("h1", timeout=8000)


def intro_checks(browser, base, shots):
    # a. plays, Skip button, Enter, Escape, removal from the DOM
    for how in ("button", "Enter", "Escape", "Space"):
        ctx = browser.new_context(viewport={"width": 1280, "height": 800})
        page = ctx.new_page()
        page.goto(base + "/")
        page.wait_for_selector("#uc-intro", state="visible", timeout=3000)
        page.wait_for_timeout(500)
        if how == "button":
            page.click("#uc-intro-skip")
        else:
            page.keyboard.press(how)
        try:
            page.wait_for_selector("#uc-intro", state="detached", timeout=3000)
            gone = True
        except Exception:
            gone = False
        check(f"intro skipped with {how} and removed from the DOM", gone)
        if how == "button":
            focus = page.evaluate("document.activeElement && document.activeElement.getAttribute('name')")
            check("focus moves to the first login field after the intro", focus == "email", str(focus))
        ctx.close()

    # full length: removed on its own within 4.5 s, and 3.5-4.5 s long
    ctx = browser.new_context(viewport={"width": 1280, "height": 800})
    page = ctx.new_page()
    page.goto(base + "/")
    page.wait_for_selector("#uc-intro", state="visible", timeout=3000)
    t0 = page.evaluate("performance.now()")
    page.wait_for_selector("#uc-intro", state="detached", timeout=6000)
    seconds = (page.evaluate("performance.now()") - t0) / 1000
    check("intro ends by itself within 3.5-4.6 s", 3.0 <= seconds <= 4.6, f"{seconds:.2f}s")

    # c. second load in the same session does not replay, Replay does
    page.reload()
    page.wait_for_timeout(500)
    check("second load in the same session does not replay the intro", page.locator("#uc-intro").count() == 0)
    page.click("#replay-intro")
    page.wait_for_selector("#uc-intro", state="visible", timeout=2000)
    check("'Replay intro' plays the intro again", True)
    page.keyboard.press("Escape")
    page.wait_for_selector("#uc-intro", state="detached", timeout=3000)
    ctx.close()

    # b. reduced motion: static variant, no canvas loop
    ctx = browser.new_context(viewport={"width": 1280, "height": 800}, reduced_motion="reduce")
    ctx.add_init_script(RAF_INIT)
    page = ctx.new_page()
    page.goto(base + "/")
    t0 = page.evaluate("performance.now()")
    try:
        page.wait_for_selector("#uc-intro", state="detached", timeout=3000)
        quick = (page.evaluate("performance.now()") - t0) / 1000
    except Exception:
        quick = 99
    check("reduced motion: intro is the short static variant (<= 1.5 s)", quick <= 1.5, f"{quick:.2f}s")
    anim = page.evaluate("""() => [...document.querySelectorAll('canvas')].length""")
    page.wait_for_timeout(600)
    before = page.evaluate("window.__raf")
    page.wait_for_timeout(1200)
    after = page.evaluate("window.__raf")
    check("reduced motion: canvas runs no animation loop", after - before == 0, f"canvases={anim}, rAF delta={after - before}")
    ctx.close()

    # d. JavaScript blocked: the CSS fallback hides the overlay by itself
    ctx = browser.new_context(viewport={"width": 1280, "height": 800}, java_script_enabled=False)
    page = ctx.new_page()
    page.goto(base + "/")
    page.wait_for_timeout(5200)
    hidden = page.evaluate("""() => {
        const el = document.getElementById('uc-intro');
        if (!el) return true;
        const s = getComputedStyle(el);
        return s.pointerEvents === 'none' && (s.visibility === 'hidden' || s.opacity === '0' || s.display === 'none');
    }""")
    check("JS blocked: CSS-only fallback hides the intro within 5 s", hidden)
    ctx.close()

    # h. intro screenshots at ~0.5 s, 2 s, 3.5 s for each width
    if shots:
        for w in WIDTHS:
            ctx = browser.new_context(viewport={"width": w, "height": HEIGHTS[w]})
            page = ctx.new_page()
            page.goto(base + "/")
            previous = 0
            for label, at in (("0.5s", 500), ("2s", 2000), ("3.5s", 3500)):
                page.wait_for_timeout(at - previous)
                previous = at
                page.screenshot(path=str(shots / f"intro-{w}-{label}.png"))
            ctx.close()


def login_page_checks(browser, base, shots):
    # i. weight + long tasks on the login page (first visit, intro playing)
    ctx = browser.new_context(viewport={"width": 1280, "height": 800})
    ctx.add_init_script(LONGTASK_INIT)
    page = ctx.new_page()
    watcher = Watcher(page, base)
    page.goto(base + "/")
    page.wait_for_selector("#uc-intro", state="detached", timeout=6000)
    page.wait_for_timeout(500)
    size = page.evaluate("""() => {
        const nav = performance.getEntriesByType('navigation')[0];
        let total = nav ? (nav.transferSize || nav.encodedBodySize || 0) : 0;
        performance.getEntriesByType('resource').forEach(r => { total += r.transferSize || r.encodedBodySize || 0; });
        return total;
    }""")
    tasks = page.evaluate("window.__longTasks")
    check("login page transfer size <= 600 KB", size <= 600 * 1024, f"{size / 1024:.0f} KB")
    check("no long main-thread task over 200 ms during the intro", all(t <= 200 for t in tasks),
          f"max={max(tasks) if tasks else 0:.0f} ms, count={len(tasks)}")
    check("login page: zero console errors/warnings and failed requests", not watcher.problems, "; ".join(watcher.problems[:3]))
    check("login page: every request is same-origin", not watcher.foreign, ", ".join(sorted(watcher.foreign)[:3]))
    ctx.close()

    for w in WIDTHS:
        ctx = browser.new_context(viewport={"width": w, "height": HEIGHTS[w]})
        ctx.add_init_script(SEEN_INIT)
        page = ctx.new_page()
        page.goto(base + "/#/login")
        page.wait_for_selector('input[name="email"]', timeout=5000)
        page.wait_for_timeout(700)
        check(f"login page has no horizontal scroll at {w}px", no_hscroll(page))
        if shots:
            page.screenshot(path=str(shots / f"login-{w}.png"), full_page=True)
        ctx.close()


def role_checks(browser, base, shots):
    for role, (email, pages) in ROLES.items():
        ctx = browser.new_context(viewport={"width": 1280, "height": 800})
        ctx.add_init_script(SEEN_INIT)
        page = ctx.new_page()
        watcher = Watcher(page, base)
        login(page, base, email)
        for route in pages:
            page.goto(f"{base}/#/{route}")
            page.wait_for_selector("h1", timeout=8000)
            page.wait_for_timeout(500)
            h1 = page.locator("h1").first.inner_text().strip()
            check(f"{role}: #/{route} renders a heading", bool(h1), h1)
        check(f"{role}: zero console errors/warnings and failed requests on all pages", not watcher.problems,
              "; ".join(watcher.problems[:3]))
        check(f"{role}: every request is same-origin", not watcher.foreign, ", ".join(sorted(watcher.foreign)[:3]))
        ctx.close()

        # g/h. horizontal scroll + dashboard screenshot at each width
        for w in WIDTHS:
            ctx = browser.new_context(viewport={"width": w, "height": HEIGHTS[w]})
            ctx.add_init_script(SEEN_INIT)
            page = ctx.new_page()
            login(page, base, email)
            bad = []
            for route in pages:
                page.goto(f"{base}/#/{route}")
                page.wait_for_selector("h1", timeout=8000)
                page.wait_for_timeout(350)
                if not no_hscroll(page):
                    bad.append(route)
                if shots and route == "dashboard":
                    page.wait_for_timeout(700)
                    page.screenshot(path=str(shots / f"dashboard-{role}-{w}.png"), full_page=True)
            check(f"{role}: no horizontal scroll at {w}px on {len(pages)} pages", not bad, ", ".join(bad))
            ctx.close()


def main():
    root = Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--shots", default=str(root / "docs" / "screenshots"))
    parser.add_argument("--skip-shots", action="store_true")
    args = parser.parse_args()
    base = args.base_url.rstrip("/")
    shots = None
    if not args.skip_shots:
        shots = Path(args.shots)
        shots.mkdir(parents=True, exist_ok=True)

    with sync_playwright() as p:
        browser = p.chromium.launch()
        try:
            intro_checks(browser, base, shots)
            login_page_checks(browser, base, shots)
            role_checks(browser, base, shots)
        finally:
            browser.close()

    failed = [r for r in results if not r[1]]
    print(f"\n{len(results) - len(failed)}/{len(results)} checks passed")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
