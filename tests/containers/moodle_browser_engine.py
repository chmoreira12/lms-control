"""Actual Chromium navigation; no trace, screenshot or credential-bearing output."""
import os
import sys

from playwright.sync_api import sync_playwright

MOODLE = "http://moodle.test:18080"
IDENTITY = "http://localhost:18082"
START = IDENTITY + "/auth/lab/start"
CALLBACK = IDENTITY + "/auth/lab/callback"


def login(page, username):
    page.goto(MOODLE + "/my/", wait_until="domcontentloaded")
    page.locator("#username").fill(username)
    page.locator("#password").fill(os.environ["MOODLE_FIXTURE_PASSWORD"])
    page.locator("#loginbtn").click()
    page.wait_for_url(MOODLE + "/my/**", wait_until="domcontentloaded")
    assert page.locator('a[href*="/login/logout.php"]').count() > 0


def main():
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(headless=True)
        try:
            for username in ("lab_manager_001", "lab_manager_002"):
                context = browser.new_context()
                try:
                    page = context.new_page()
                    page.set_default_timeout(20000)
                    login(page, username)
                    response = page.goto(START, wait_until="domcontentloaded")
                    assert response.status == 200
                    assert page.url.startswith(MOODLE + "/local/lmscontrol/authorize.php?")
                    bindings = [c for c in context.cookies([CALLBACK]) if c["name"] == "LMS_LAB_BINDING"]
                    assert len(bindings) == 1
                    assert bindings[0]["httpOnly"] and bindings[0]["sameSite"] == "Lax"
                    assert bindings[0]["domain"] == "localhost"
                    assert bindings[0]["path"] == "/auth/lab/callback"
                    # Top-level cross-site POST consent followed by 303 GET to localhost.
                    # A real browser decides whether to send the Lax cookie.
                    page.get_by_role("button", name="Confirmar autorização").click()
                    page.wait_for_url(IDENTITY + "/auth/lab/verified", wait_until="domcontentloaded")
                    assert "Nao representa uma sessao autenticada" in page.locator("body").inner_text()
                    assert not any(c["name"] == "LMS_LAB_BINDING" for c in context.cookies([CALLBACK]))
                    assert page.goto(IDENTITY + "/api/v1/auth/session").status == 403
                finally:
                    context.close()

            context = browser.new_context()
            try:
                page = context.new_page()
                login(page, "lab_student_001")
                assert page.goto(START, wait_until="domcontentloaded").status == 403
                assert page.url.startswith(MOODLE + "/local/lmscontrol/authorize.php?")
            finally:
                context.close()
        finally:
            browser.close()
    print("Chromium: actual SameSite navigation, both manager scopes and student denial verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        # Do not print Playwright's exception message: it may contain a callback URL.
        print("Chromium lab test failed: " + type(error).__name__, file=sys.stderr)
        sys.exit(1)
