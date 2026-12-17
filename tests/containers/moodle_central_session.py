"""Central-session live HTTP tests; no credential-bearing output."""
import copy
import http.cookiejar
import json
import sys
import urllib.error
import urllib.request

from moodle_eligibility import browser, login
from moodle_browser_flow import IDENTITY, consent, request, start

SESSION = IDENTITY + "/auth/lab/session"
LOGOUT = IDENTITY + "/auth/lab/logout"
AUTHORIZE = "http://moodle.test:18080/local/lmscontrol/authorize.php"
STAGE = "startup"


def stage(value):
    global STAGE
    STAGE = value


def clone(jar):
    result = http.cookiejar.CookieJar()
    for cookie in jar:
        result.set_cookie(copy.copy(cookie))
    return result


def token(jar):
    matches = [c.value for c in jar if c.name == "LMS_LAB_SESSION"]
    assert len(matches) == 1
    return matches[0]


def authorize(jar):
    fields = consent(jar, start(jar))
    headers, _ = request(jar, AUTHORIZE, 303, fields)
    headers, _ = request(jar, headers["Location"], 303)
    assert headers["Location"] == "/auth/lab/verified"
    cookies = headers.get_all("Set-Cookie", [])
    session_cookie = next(c for c in cookies if c.startswith("LMS_LAB_SESSION="))
    assert "HttpOnly" in session_cookie and "SameSite=Lax" in session_cookie
    assert "Path=/auth/lab;" in session_cookie and "Domain=" not in session_cookie
    assert not any(c.name == "LMS_LAB_BINDING" for c in jar)


def check(jar, scope):
    _, payload = request(jar, SESSION, 200)
    assert json.loads(payload) == {"authenticated": True, "scope": scope}


def logout(jar, expected, origin=None, header=None):
    req = urllib.request.Request(LOGOUT, data=b"", method="POST")
    if origin is not None:
        req.add_header("Origin", origin)
    if header is not None:
        req.add_header("X-LMS-CSRF", header)
    try:
        response = browser(jar, follow=False).open(req, timeout=30)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        assert response.status == expected
        if expected == 204:
            assert "Max-Age=0" in response.headers.get("Set-Cookie", "")
        response.read()


def main():
    stage("anonymous")
    request(http.cookiejar.CookieJar(), SESSION, 401)
    jar, _, _ = login("lab_manager_001")
    stage("issue")
    authorize(jar)
    check(jar, "system")
    old = clone(jar)
    first = token(jar)
    stage("rotation")
    authorize(jar)
    assert token(jar) != first
    request(old, SESSION, 401)
    check(jar, "system")

    stage("csrf")
    logout(jar, 403)
    logout(jar, 403, IDENTITY)
    logout(jar, 403, "http://moodle.test:18080", "logout")
    check(jar, "system")
    request(jar, LOGOUT, 403, check_cache=False)
    stage("logout")
    stale = clone(jar)
    logout(jar, 204, IDENTITY, "logout")
    request(stale, SESSION, 401)
    request(jar, SESSION, 401)
    logout(jar, 204, IDENTITY, "logout")
    # The Moodle session is still active; a fresh consent may establish a new central session.
    authorize(jar)
    check(jar, "system")
    logout(jar, 204, IDENTITY, "logout")

    stage("moodle-logout")
    category, _, moodle_logout = login("lab_manager_002")
    authorize(category)
    check(category, "category")
    with browser(category).open(moodle_logout, timeout=30) as response:
        response.read()
    request(category, SESSION, 401)
    stage("domain-denial")
    request(jar, IDENTITY + "/api/v1/courses", 403, check_cache=False)
    print("Central session HTTP: rotation, CSRF, local/remote logout and Moodle revocation verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Central session diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
