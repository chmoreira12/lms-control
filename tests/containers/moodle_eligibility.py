"""Real Moodle session and capability checks; disposable lab only."""
import copy
import http.cookiejar
import json
import os
import urllib.error
import urllib.parse
import urllib.request
from html.parser import HTMLParser

from smoke import BASE, LoginForm

ENDPOINT = BASE + "/local/lmscontrol/eligibility.php"


class LogoutLink(HTMLParser):
    url = None

    def handle_starttag(self, tag, attrs):
        if tag == "a":
            url = dict(attrs).get("href", "")
            parsed = urllib.parse.urlparse(url)
            if parsed.path == "/login/logout.php" and "sesskey" in urllib.parse.parse_qs(parsed.query):
                self.url = urllib.parse.urljoin(BASE, url)


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def browser(jar, follow=True):
    handlers = [urllib.request.HTTPCookieProcessor(jar)]
    if not follow:
        handlers.append(NoRedirect())
    return urllib.request.build_opener(*handlers)


def login(username):
    jar = http.cookiejar.CookieJar()
    opener = browser(jar)
    with opener.open(BASE + "/my/", timeout=30) as response:
        form = LoginForm()
        form.feed(response.read().decode("utf-8"))
    assert form.token, "Missing login token"
    data = urllib.parse.urlencode({
        "username": username,
        "password": os.environ["MOODLE_FIXTURE_PASSWORD"],
        "logintoken": form.token,
    }).encode()
    with opener.open(BASE + "/login/index.php", data=data, timeout=30) as response:
        response.read()
    with opener.open(BASE + "/my/", timeout=30) as response:
        assert "/my/" in response.geturl(), "Expected authenticated dashboard"
        links = LogoutLink()
        links.feed(response.read().decode("utf-8"))
    assert links.url, "Missing authenticated logout link"
    key = urllib.parse.parse_qs(urllib.parse.urlparse(links.url).query)["sesskey"][0]
    return jar, key, links.url


def eligibility(jar, expected_status, expected_payload, fields=None, method="POST"):
    data = urllib.parse.urlencode(fields or {}).encode() if method == "POST" else None
    req = urllib.request.Request(ENDPOINT, data=data, method=method)
    opener = browser(jar, follow=False)
    try:
        response = opener.open(req, timeout=30)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        assert response.status == expected_status, f"Expected HTTP {expected_status}, got {response.status}"
        assert "no-store" in response.headers.get("Cache-Control", ""), "Missing cache protection"
        assert json.loads(response.read()) == expected_payload, "Unexpected eligibility response"


def main():
    denied = {"eligible": False}
    eligibility(http.cookiejar.CookieJar(), 401, denied)
    eligibility(http.cookiejar.CookieJar(), 405, denied, method="GET")
    for username, scope in (
        ("lab_manager_001", "system"),
        ("lab_manager_002", "category"),
        ("lab_manager_003", "category"),
        ("lab_teacher_001", None),
        ("lab_student_001", None),
    ):
        jar, key, logout_url = login(username)
        eligibility(jar, 403, denied, {"sesskey": "invalid"})
        if scope:
            eligibility(jar, 200, {"eligible": True, "scope": scope}, {"sesskey": key})
        else:
            # The submitted user/role fields must not replace the real browser actor.
            eligibility(jar, 403, denied, {"sesskey": key, "userid": "2", "role": "manager"})
        if username == "lab_manager_001":
            stale = http.cookiejar.CookieJar()
            for cookie in jar:
                stale.set_cookie(copy.copy(cookie))
            with browser(jar).open(logout_url, timeout=30) as response:
                response.read()
            eligibility(stale, 401, denied, {"sesskey": key})
        print(f"Moodle eligibility: {username} expected scope verified")
    print("Anonymous, method, CSRF, forged actor and logged-out session checks passed")


if __name__ == "__main__":
    main()
