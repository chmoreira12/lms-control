"""Exercise actual HTTP redirects and form consent; not a browser-engine test."""
import copy
import http.cookiejar
import urllib.error
import urllib.parse
import urllib.request
from html.parser import HTMLParser

from moodle_eligibility import browser, login

IDENTITY = "http://localhost:18082"
START = IDENTITY + "/auth/lab/start"
CALLBACK = IDENTITY + "/auth/lab/callback"


class Consent(HTMLParser):
    def __init__(self):
        super().__init__()
        self.fields = {}
        self.action = None

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "form":
            self.action = attrs.get("action")
        if tag == "input" and attrs.get("type") == "hidden":
            self.fields[attrs["name"]] = attrs["value"]


def request(jar, url, expected, fields=None, check_cache=True):
    data = urllib.parse.urlencode(fields).encode() if fields is not None else None
    req = urllib.request.Request(url, data=data)
    try:
        response = browser(jar, follow=False).open(req, timeout=30)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        assert response.status == expected, f"Expected HTTP {expected}, got {response.status}"
        if check_cache:
            assert "no-store" in response.headers.get("Cache-Control", "")
        return response.headers, response.read().decode("utf-8")


def start(jar):
    headers, _ = request(jar, START, 303)
    cookie = headers.get("Set-Cookie", "")
    assert "LMS_LAB_BINDING=" in cookie and "HttpOnly" in cookie
    assert "SameSite=Lax" in cookie and "Path=/auth/lab/callback" in cookie
    assert "Max-Age=180" in cookie
    target = headers["Location"]
    parsed = urllib.parse.urlparse(target)
    assert parsed.scheme == "http" and parsed.netloc == "moodle.test:18080"
    assert parsed.path == "/local/lmscontrol/authorize.php"
    assert set(urllib.parse.parse_qs(parsed.query)) == {"state", "challenge", "expires", "signature"}
    return target


def consent(jar, target):
    headers, html = request(jar, target, 200)
    assert "form-action 'self' http://localhost:18082;" in headers.get("Content-Security-Policy", "")
    form = Consent()
    form.feed(html)
    assert form.action == "/local/lmscontrol/authorize.php"
    assert set(form.fields) == {"state", "challenge", "expires", "signature", "sesskey"}
    return form.fields


def main():
    jar, _, _ = login("lab_manager_001")
    target = start(jar)
    request(http.cookiejar.CookieJar(), target, 401)
    request(jar, target + "&redirect_uri=https%3A%2F%2Fexample.invalid", 400)
    fields = consent(jar, target)
    endpoint = "http://moodle.test:18080/local/lmscontrol/authorize.php"
    altered = dict(fields, challenge="x" * 43)
    request(jar, endpoint, 400, altered)
    request(jar, endpoint, 403, dict(fields, sesskey="invalid"))
    headers, _ = request(jar, endpoint, 303, fields)
    callback = headers["Location"]
    assert callback.startswith(CALLBACK + "?")
    assert set(urllib.parse.parse_qs(urllib.parse.urlparse(callback).query)) == {"state", "code"}

    # A different browser cannot consume the transaction.
    headers, _ = request(http.cookiejar.CookieJar(), callback, 303)
    assert headers["Location"] == "/auth/lab/denied"
    # A forged state cannot consume the original transaction.
    params = urllib.parse.parse_qs(urllib.parse.urlparse(callback).query)
    wrong = CALLBACK + "?" + urllib.parse.urlencode({"state": "x" * 43, "code": params["code"][0]})
    headers, _ = request(jar, wrong, 303)
    assert headers["Location"] == "/auth/lab/denied"
    stale = http.cookiejar.CookieJar()
    for cookie in jar:
        stale.set_cookie(copy.copy(cookie))
    headers, _ = request(jar, callback, 303)
    assert headers["Location"] == "/auth/lab/verified"
    assert "Max-Age=0" in headers.get("Set-Cookie", "")
    _, page = request(jar, IDENTITY + headers["Location"], 200)
    assert "Nao representa uma sessao autenticada" in page
    headers, _ = request(stale, callback, 303)
    assert headers["Location"] == "/auth/lab/denied"
    request(jar, IDENTITY + "/api/v1/auth/session", 403, check_cache=False)
    print("Browser flow: signed consent, bound callback, replay denial and no central session verified")

    student, _, _ = login("lab_student_001")
    request(student, start(student), 403)
    manager, _, _ = login("lab_manager_002")
    target = start(manager)
    fields = consent(manager, target)
    headers, _ = request(manager, endpoint, 303, fields)
    headers, _ = request(manager, headers["Location"], 303)
    assert headers["Location"] == "/auth/lab/verified"
    print("Browser flow: student denied and category manager verified")

    revoked, _, logout = login("lab_manager_003")
    fields = consent(revoked, start(revoked))
    headers, _ = request(revoked, endpoint, 303, fields)
    callback = headers["Location"]
    with browser(revoked).open(logout, timeout=30) as response:
        response.read()
    headers, _ = request(revoked, callback, 303)
    assert headers["Location"] == "/auth/lab/denied"
    print("Browser flow: logout before callback denied")


if __name__ == "__main__":
    main()
