"""Real Moodle, Gateway, Identity and Academic containers; no credential-bearing logs."""
import copy
import http.cookiejar
import json
import sys
import urllib.error
import urllib.parse
import urllib.request
from playwright.sync_api import sync_playwright

from moodle_eligibility import browser, login
from moodle_browser_flow import Consent
from moodle_browser_engine import login as chromium_login

EDGE = "http://localhost:18083"
IDENTITY = "http://localhost:18082"
ACADEMIC = "http://localhost:18081"
MOODLE = "http://moodle.test:18080"
CHECK = EDGE + "/api/v1/access/check"
STAGE = "startup"


def request(jar, url, expected, fields=None, headers=None):
    data = urllib.parse.urlencode(fields).encode() if fields is not None else None
    req = urllib.request.Request(url, data=data, headers=headers or {})
    try:
        response = browser(jar, follow=False).open(req, timeout=40)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        assert response.status == expected, "Unexpected HTTP status"
        return response.headers, response.read().decode("utf-8")


def authorize(jar):
    headers, _ = request(jar, EDGE + "/auth/lab/start", 303,
                         headers={"X-LMS-Gateway-Secret": "forged", "X-Actor-Id": "1"})
    target = headers["Location"]
    parsed = urllib.parse.urlparse(target)
    assert parsed.netloc == "moodle.test:18080"
    fields = urllib.parse.parse_qs(parsed.query)
    assert fields["edge"] == ["gateway"]
    assert set(fields) == {"state", "challenge", "expires", "signature", "edge"}
    # Removing the signed audience cannot switch a callback to the direct Identity origin.
    fields.pop("edge")
    altered = urllib.parse.urlunparse(parsed._replace(query=urllib.parse.urlencode(fields, doseq=True)))
    request(jar, altered, 400)
    headers, html = request(jar, target, 200)
    assert "form-action 'self' http://localhost:18083;" in headers["Content-Security-Policy"]
    form = Consent()
    form.feed(html)
    headers, _ = request(jar, MOODLE + form.action, 303, form.fields)
    callback = headers["Location"]
    assert callback.startswith(EDGE + "/auth/lab/callback?")
    headers, _ = request(jar, callback, 303)
    assert headers["Location"] == "/auth/lab/verified"
    session = next(c for c in headers.get_all("Set-Cookie") if c.startswith("LMS_LAB_SESSION="))
    assert "Path=/;" in session and "HttpOnly" in session and "SameSite=Lax" in session


def check(jar, scope):
    _, body = request(jar, CHECK, 200, headers={
        "X-LMS-Gateway-Academic-Secret": "forged", "X-Actor-Id": "1",
        "X-User-Id": "1", "Authorization": "Bearer forged"})
    assert json.loads(body) == {"authenticated": True, "scope": scope}
    _, body = request(jar, EDGE + "/auth/lab/session", 200)
    assert json.loads(body) == {"authenticated": True, "scope": scope}


def main():
    global STAGE
    STAGE = "anonymous"
    empty = http.cookiejar.CookieJar()
    request(empty, CHECK, 401, headers={"X-Actor-Id": "1", "X-LMS-Academic-Secret": "forged"})
    request(empty, EDGE + "/internal/v1/academic/actor", 403, {"token": "x" * 43})
    request(empty, IDENTITY + "/internal/v1/academic/actor", 401, {"token": "x" * 43})
    request(empty, IDENTITY + "/auth/lab/start", 400)
    request(empty, ACADEMIC + "/api/v1/access/check", 403)
    request(empty, EDGE + "/api/v1/courses", 403)
    STAGE = "system"
    jar, _, _ = login("lab_manager_001")
    authorize(jar)
    check(jar, "system")
    request(jar, ACADEMIC + "/api/v1/access/check", 403)
    request(jar, IDENTITY + "/auth/lab/session", 400)
    STAGE = "csrf"
    request(jar, EDGE + "/auth/lab/logout", 403, {}, {"Origin": MOODLE, "X-LMS-CSRF": "logout"})
    check(jar, "system")
    STAGE = "logout"
    stale = http.cookiejar.CookieJar()
    for cookie in jar:
        stale.set_cookie(copy.copy(cookie))
    request(jar, EDGE + "/auth/lab/logout", 204, {}, {"Origin": EDGE, "X-LMS-CSRF": "logout"})
    request(stale, CHECK, 401)
    STAGE = "category"
    jar, _, logout = login("lab_manager_002")
    authorize(jar)
    check(jar, "category")
    with browser(jar).open(logout, timeout=30) as response:
        response.read()
    request(jar, CHECK, 401)
    STAGE = "chromium"
    with sync_playwright() as playwright:
        instance = playwright.chromium.launch(headless=True)
        context = instance.new_context()
        try:
            page = context.new_page()
            page.set_default_timeout(20000)
            chromium_login(page, "lab_manager_002")
            assert page.goto(EDGE + "/auth/lab/start").status == 200
            page.get_by_role("button", name="Confirmar autorização").click()
            page.wait_for_url(EDGE + "/auth/lab/verified")
            response = page.goto(CHECK)
            assert response.status == 200
            assert response.json() == {"authenticated": True, "scope": "category"}
            assert context.request.post(EDGE + "/auth/lab/logout",
                headers={"Origin": EDGE, "X-LMS-CSRF": "logout"}).status == 204
            assert page.goto(CHECK).status == 401
        finally:
            context.close()
            instance.close()
    print("Gateway: authenticated browser routing, live resource actor resolution and negative boundaries verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Gateway diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
