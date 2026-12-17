"""Chromium acceptance of authenticated central cookies and rotation."""
import sys
from playwright.sync_api import sync_playwright
from moodle_browser_engine import login, START, IDENTITY

STAGE = "startup"


def main():
    global STAGE
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(headless=True)
        context = browser.new_context()
        try:
            page = context.new_page()
            page.set_default_timeout(20000)
            STAGE = "login"
            login(page, "lab_manager_001")
            previous = None
            for attempt in range(2):
                STAGE = "consent"
                assert page.goto(START, wait_until="domcontentloaded").status == 200
                page.get_by_role("button", name="Confirmar autorização").click()
                page.wait_for_url(IDENTITY + "/auth/lab/verified", wait_until="domcontentloaded")
                STAGE = "cookie"
                cookies = context.cookies([IDENTITY + "/auth/lab/session"])
                matches = [c for c in cookies if c["name"] == "LMS_LAB_SESSION"]
                assert len(matches) == 1
                cookie = matches[0]
                assert cookie["httpOnly"] and cookie["sameSite"] == "Lax"
                assert cookie["domain"] == "localhost" and cookie["path"] == "/auth/lab"
                assert cookie["value"] != previous
                previous = cookie["value"]
                STAGE = "session"
                response = page.goto(IDENTITY + "/auth/lab/session", wait_until="domcontentloaded")
                assert response.status == 200
                assert response.json() == {"authenticated": True, "scope": "system"}
            STAGE = "logout"
            response = context.request.post(IDENTITY + "/auth/lab/logout",
                    headers={"Origin": IDENTITY, "X-LMS-CSRF": "logout"})
            assert response.status == 204
            assert page.goto(IDENTITY + "/auth/lab/session").status == 401
        finally:
            context.close()
            browser.close()
    print("Central session Chromium: consent, HttpOnly cookie, rotation and logout verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Central session diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
