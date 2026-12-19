# Optional end-to-end browser test (Playwright). Start the server with fresh data first:
#   java -jar target/skillbridge.jar --data=test-data
#   pip install playwright && playwright install chromium
#   python tools/ui_test.py
# Screenshots are written to /tmp/shots (change the paths for Windows).
import asyncio, sys, json
from playwright.async_api import async_playwright
B = "http://localhost:8080"
errors = []
def hook(page, label):
    page.on("console", lambda m: errors.append(f"[{label}] console.{m.type}: {m.text}") if m.type in ("error", "warning") else None)
    page.on("pageerror", lambda e: errors.append(f"[{label}] pageerror: {e}"))
    page.on("requestfailed", lambda r: None if "fonts.g" in r.url else errors.append(f"[{label}] failed: {r.url}"))
    page.on("response", lambda r: errors.append(f"[{label}] HTTP {r.status} {r.url}") if r.status >= 500 else None)

async def full(page, path):
    h = await page.evaluate("document.body.scrollHeight")
    for y in range(0, h, 500):
        await page.evaluate(f"window.scrollTo(0,{y})"); await page.wait_for_timeout(60)
    await page.wait_for_timeout(800); await page.evaluate("window.scrollTo(0,0)")
    await page.screenshot(path=path, full_page=True)

async def main():
    async with async_playwright() as p:
        br = await p.chromium.launch(args=["--no-sandbox"])
        ctx = await br.new_context(viewport={"width": 1366, "height": 860})
        page = await ctx.new_page(); hook(page, "desktop")
        steps = []
        def ok(msg): steps.append("PASS " + msg)

        # Landing
        await page.goto(B + "/"); await page.wait_for_timeout(1600)
        assert "Someone Is Waiting" in await page.inner_text("h1")
        score = await page.inner_text("#pair-score"); ok(f"landing hero pair score = {score}")
        n = await page.inner_text("#st-students"); ok(f"landing stats students = {n}")
        assert await page.locator("#featured-skills a").count() > 0; ok("featured skills rendered")
        assert await page.locator("#featured-students article").count() == 3; ok("featured students rendered")
        await full(page, "/tmp/shots/01-landing.png")
        # nav links on landing
        for href in ["/about", "/docs", "/discover", "/login", "/register"]:
            r = await page.request.get(B + href); assert r.status == 200, href
        ok("public nav targets return 200")

        # Discover as guest
        await page.goto(B + "/discover"); await page.wait_for_selector("#results article")
        await page.fill("#search", "photo"); await page.wait_for_timeout(700)
        names = await page.locator("#results .person-name").all_inner_texts(); ok(f"guest search 'photo' -> {names}")
        await page.click("#clear-filters"); await page.wait_for_timeout(500)
        await page.click('#categories [data-cat="MUSIC"]'); await page.wait_for_timeout(600)
        names = await page.locator("#results .person-name").all_inner_texts(); ok(f"category MUSIC -> {names}")
        await page.select_option("#level", "ADVANCED"); await page.wait_for_timeout(600)
        names = await page.locator("#results .person-name").all_inner_texts(); ok(f"MUSIC + ADVANCED -> {names}")

        # Login (invalid then valid)
        await page.goto(B + "/login"); await page.fill("#email", "aarav@skillbridge.edu"); await page.fill("#password", "badpass1")
        await page.click("#login-btn"); await page.wait_for_selector("#login-alert .alert")
        ok("invalid login shows: " + (await page.inner_text("#login-alert")).strip())
        await page.click("#use-demo"); await page.click("#login-btn"); await page.wait_for_url(B + "/dashboard")
        await page.wait_for_selector("#recommended .ring"); await page.wait_for_timeout(1300)
        stats = await page.locator("#stat-cards .stat-value").all_inner_texts(); ok(f"dashboard stats {stats}")
        await full(page, "/tmp/shots/02-dashboard.png")

        # Notifications dropdown
        await page.click("#bell-btn"); await page.wait_for_selector("#notif-dropdown .notif")
        ok(f"notifications listed: {await page.locator('#notif-dropdown .notif').count()}")
        await page.screenshot(path="/tmp/shots/03-notifications.png")
        await page.click("#mark-all"); await page.wait_for_timeout(400)
        assert await page.locator("#bell-count.hidden").count() == 1; ok("mark all read clears badge")
        await page.click("body", position={"x": 5, "y": 400})

        # Matches page + tabs + modal
        await page.goto(B + "/matches"); await page.wait_for_selector(".match-card"); await page.wait_for_timeout(1200)
        first = await page.locator(".match-card .person-name").first.inner_text(); ok(f"top match = {first}")
        await full(page, "/tmp/shots/04-matches.png")
        await page.click('#match-tabs [data-cat="PARTIAL"]'); await page.wait_for_timeout(600)
        ok(f"partial tab cards = {await page.locator('.match-card').count()}")
        await page.click('#match-tabs [data-cat=""]'); await page.wait_for_timeout(600)
        await page.click("#how-btn"); await page.wait_for_selector(".modal pre"); await page.click(".modal [data-close]"); ok("algorithm modal opens/closes")
        # Send request to Meera via match card
        await page.locator(".match-card").first.locator("[data-request]").click()
        await page.wait_for_selector("#req-form")
        offer = await page.eval_on_selector("#rq-offer", "e => e.value"); ok(f"request form pre-selects offered skill = {offer}")
        await page.fill("#rq-msg", "Would love to swap Java for UI/UX!")
        await page.screenshot(path="/tmp/shots/05-request-form.png")
        await page.click("#rq-submit"); await page.wait_for_selector(".toast"); ok("request sent toast: " + await page.locator(".toast").last.inner_text())
        # duplicate via view details -> request again
        await page.wait_for_timeout(500)
        await page.locator(".match-card").first.locator("[data-request]").click(); await page.wait_for_selector("#req-form")
        await page.click("#rq-submit"); await page.wait_for_function("document.querySelector('#rq-error').textContent.length > 0")
        ok("duplicate request error: " + await page.inner_text("#rq-error"))
        await page.click(".modal [data-close]")

        # Requests: accept Rohan's pending request
        await page.goto(B + "/requests"); await page.wait_for_selector(".request-card")
        await full(page, "/tmp/shots/06-requests.png")
        await page.locator('[data-act="accept"]').first.click(); await page.wait_for_timeout(900)
        assert "exchanges" in page.url; ok("accept switched to exchanges tab")
        cards = await page.locator("#panel article").count(); ok(f"exchanges listed = {cards}")
        # record a session on first active exchange
        await page.locator('[data-ex="progress"]').first.click(); await page.fill("#note", "Intro to Python"); await page.click("#save-note"); await page.wait_for_timeout(700)
        ok("session recorded")
        # complete + feedback
        await page.locator('[data-ex="complete"]').first.click(); await page.click(".modal [data-ok]"); await page.wait_for_timeout(900)
        await page.locator('[data-ex="feedback"]').first.click(); await page.click("#send-fb"); 
        ok("feedback without stars blocked: " + await page.inner_text("#fb-err"))
        await page.click('[data-star="5"]'); await page.fill("#fb", "Great learner!"); await page.click("#send-fb"); await page.wait_for_timeout(900)
        ok("feedback submitted, chip: " + str(await page.locator("text=Feedback submitted").count()))
        await full(page, "/tmp/shots/07-exchanges.png")
        # sent tab + cancel
        await page.click('#req-tabs [data-tab="sent"]'); await page.wait_for_timeout(300)
        cancel = page.locator('[data-act="cancel"]').first
        await cancel.click(); await page.click(".modal [data-ok]"); await page.wait_for_timeout(800)
        ok("cancelled a sent request; cancelled badges = " + str(await page.locator(".badge.cancelled").count()))

        # Profile: update + add/remove skill + duplicate
        await page.goto(B + "/profile"); await page.wait_for_selector("#teach-panel form")
        await page.fill("#p-bio", "Updated bio from UI test"); await page.click("#save-profile"); await page.wait_for_timeout(700); ok("profile saved")
        await page.fill("#t-name", "Go Programming"); await page.click("#teach-panel button[type=submit]"); await page.wait_for_timeout(700)
        assert await page.locator("#teach-panel .chip", has_text="Go Programming").count() == 1; ok("skill added")
        await page.fill("#t-name", "java"); await page.click("#teach-panel button[type=submit]"); await page.wait_for_timeout(300)
        ok("duplicate skill blocked: " + await page.inner_text("#teach-panel [data-error]"))
        await page.locator('#teach-panel .chip:has-text("Go Programming") [data-remove]').click(); await page.click(".modal [data-ok]"); await page.wait_for_timeout(700)
        assert await page.locator("#teach-panel .chip", has_text="Go Programming").count() == 0; ok("skill removed")
        await full(page, "/tmp/shots/08-profile.png")

        # Discover logged in: profile modal
        await page.goto(B + "/discover"); await page.wait_for_selector("#results article")
        await page.locator("[data-view]").first.click(); await page.wait_for_selector(".modal .ring, .modal .alert, .modal-foot")
        await page.wait_for_timeout(600); await page.screenshot(path="/tmp/shots/09-profile-modal.png"); await page.keyboard.press("Escape"); ok("profile modal opens")

        # About & docs
        await page.goto(B + "/about"); await page.wait_for_selector("#oop-table tr"); ok(f"OOP rows = {await page.locator('#oop-table tr').count()-1}")
        await full(page, "/tmp/shots/10-about.png")
        await page.goto(B + "/docs"); await page.wait_for_timeout(600); await full(page, "/tmp/shots/11-docs.png")

        # broken images / links check across pages
        for path in ["/", "/dashboard", "/discover", "/matches", "/requests", "/profile", "/about", "/docs"]:
            await page.goto(B + path); await page.wait_for_timeout(500)
            hrefs = await page.eval_on_selector_all("a[href^='/']", "els => [...new Set(els.map(e => e.getAttribute('href').split('#')[0].split('?')[0]))]")
            for h in hrefs:
                if not h: continue
                r = await page.request.get(B + h)
                if r.status != 200: errors.append(f"broken link on {path}: {h} -> {r.status}")
        ok("internal links checked")

        # Logout
        await page.click("#user-btn"); await page.click("#logout-btn"); await page.wait_for_url("**/login?loggedOut=1"); ok("logout works")
        await page.goto(B + "/dashboard"); await page.wait_for_url("**/login?next=*"); ok("dashboard redirects when logged out")

        # Register
        await page.goto(B + "/register"); await page.click("#register-btn"); ok("empty register shows errors: " + str(await page.locator(".input.invalid").count()))
        await page.fill("#name", "Test Student"); await page.fill("#email", "aarav@skillbridge.edu"); await page.fill("#department", "CSE")
        await page.fill("#password", "Passw0rd1"); await page.fill("#confirm", "Passw0rd1"); await page.click("#register-btn"); await page.wait_for_selector("#register-alert .alert")
        ok("duplicate email: " + (await page.inner_text("#register-alert")).strip())
        await page.fill("#email", "test.student@college.edu"); await page.click("#register-btn"); await page.wait_for_url("**/profile?welcome=1"); ok("registration -> profile")
        await page.wait_for_selector("#welcome-tip .alert")
        await page.goto(B + "/matches"); await page.wait_for_selector(".empty"); ok("new user matches empty state: " + await page.inner_text(".empty h3"))

        # Mobile
        m = await br.new_context(viewport={"width": 390, "height": 844}, is_mobile=True, has_touch=True)
        mp = await m.new_page(); hook(mp, "mobile")
        for path, name in [("/", "m-landing"), ("/discover", "m-discover"), ("/login", "m-login")]:
            await mp.goto(B + path); await mp.wait_for_timeout(1400)
            w = await mp.evaluate("document.documentElement.scrollWidth"); 
            if w > 392: errors.append(f"mobile horizontal overflow on {path}: {w}px")
            await full(mp, f"/tmp/shots/{name}.png")
        await mp.goto(B + "/login"); await mp.click("#use-demo"); await mp.click("#login-btn"); await mp.wait_for_url(B + "/dashboard"); await mp.wait_for_timeout(1400)
        for path, name in [("/dashboard", "m-dashboard"), ("/matches", "m-matches"), ("/requests", "m-requests"), ("/profile", "m-profile")]:
            await mp.goto(B + path); await mp.wait_for_timeout(1400)
            w = await mp.evaluate("document.documentElement.scrollWidth")
            if w > 392: errors.append(f"mobile horizontal overflow on {path}: {w}px")
            await full(mp, f"/tmp/shots/{name}.png")
        await mp.click("#nav-toggle"); await mp.wait_for_timeout(300); await mp.screenshot(path="/tmp/shots/m-menu.png")
        ok("mobile pages rendered")
        # tablet
        t = await br.new_context(viewport={"width": 820, "height": 1180}); tp = await t.new_page(); hook(tp, "tablet")
        await tp.goto(B + "/"); await tp.wait_for_timeout(1400); await full(tp, "/tmp/shots/t-landing.png")
        w = await tp.evaluate("document.documentElement.scrollWidth")
        if w > 822: errors.append(f"tablet overflow {w}")
        ok("tablet landing rendered")
        await br.close()
        print("\n".join(steps)); print("\nERRORS:" if errors else "\nNO CONSOLE/NETWORK ERRORS"); print("\n".join(errors))
asyncio.run(main())
