"""Actual Chromium navigation; no trace, screenshot or credential-bearing output."""
import os
import sys

from playwright.sync_api import sync_playwright

MOODLE = "http://moodle.test:18080"
IDENTITY = "http://localhost:18082"
START = IDENTITY + "/auth/lab/start"
CALLBACK = IDENTITY + "/auth/lab/callback"
STAGE = "startup"
FORM_ACTION_BLOCKED = False


def stage(value):
    global STAGE
    STAGE = value


def observe_console(message):
    global FORM_ACTION_BLOCKED
    # Keep only a boolean classification; the console text can contain credentials.
    if "form-action" in message.text and message.type == "error":
        FORM_ACTION_BLOCKED = True


def login(page, username):
    stage("login-page")
    page.goto(MOODLE + "/my/", wait_until="domcontentloaded")
    page.locator("#username").fill(username)
    page.locator("#password").fill(os.environ["MOODLE_FIXTURE_PASSWORD"])
    stage("login-submit")
    page.locator("#loginbtn").click()
    stage("login-dashboard")
    page.wait_for_url(MOODLE + "/my/**", wait_until="domcontentloaded")
    page.locator('a[href*="/login/logout.php"]').first.wait_for(state="attached")


def main():
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(headless=True)
        try:
            for username in ("lab_manager_001", "lab_manager_002"):
                context = browser.new_context()
                try:
                    page = context.new_page()
                    page.set_default_timeout(20000)
                    page.on("console", observe_console)
                    login(page, username)
                    stage("authorize-get")
                    response = page.goto(START, wait_until="domcontentloaded")
                    assert response.status == 200
                    assert page.url.startswith(MOODLE + "/local/lmscontrol/authorize.php?")
                    stage("binding-cookie")
                    bindings = [c for c in context.cookies([CALLBACK]) if c["name"] == "LMS_LAB_BINDING"]
                    assert len(bindings) == 1
                    assert bindings[0]["httpOnly"] and bindings[0]["sameSite"] == "Lax"
                    assert bindings[0]["domain"] == "localhost"
                    assert bindings[0]["path"] == "/auth/lab/callback"
                    # Top-level cross-site POST consent followed by 303 GET to localhost.
                    # A real browser decides whether to send the Lax cookie.
                    stage("consent-submit")
                    page.get_by_role("button", name="Confirmar autorização").click()
                    stage("callback-navigation")
                    page.wait_for_url(IDENTITY + "/auth/lab/verified", wait_until="domcontentloaded")
                    stage("callback-result")
                    assert "Nao representa uma sessao autenticada" in page.locator("body").inner_text()
                    assert not any(c["name"] == "LMS_LAB_BINDING" for c in context.cookies([CALLBACK]))
                    stage("session-denial")
                    assert page.goto(IDENTITY + "/api/v1/auth/session").status == 403
                finally:
                    context.close()

            context = browser.new_context()
            try:
                page = context.new_page()
                login(page, "lab_student_001")
                stage("student-denial")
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
        print(f"Chromium diagnostic: stage={STAGE}; error={type(error).__name__}; "
              f"form_action_blocked={str(FORM_ACTION_BLOCKED).lower()}", file=sys.stderr)
        sys.exit(1)
