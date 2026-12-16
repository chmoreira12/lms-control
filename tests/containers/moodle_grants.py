"""One-time authorization grant tests against actual Moodle browser sessions."""
import base64
import concurrent.futures
import hashlib
import http.cookiejar
import json
import os
import re
import secrets
import time
import urllib.error
import urllib.parse
import urllib.request

from moodle_eligibility import browser, login
from smoke import BASE

SECRET = os.environ["LMS_BRIDGE_SECRET"]


def challenge(verifier):
    return base64.urlsafe_b64encode(hashlib.sha256(verifier.encode("ascii")).digest()).decode().rstrip("=")


def request(path, fields, jar=None, secret=None):
    req = urllib.request.Request(
        BASE + "/local/lmscontrol/" + path + ".php",
        data=urllib.parse.urlencode(fields).encode(), method="POST",
    )
    if secret is not None:
        req.add_header("X-LMS-Bridge-Secret", secret)
    try:
        response = browser(jar if jar is not None else http.cookiejar.CookieJar(), follow=False).open(req, timeout=30)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        assert "no-store" in response.headers.get("Cache-Control", "")
        return response.status, json.loads(response.read())


def issue(jar, key, verifier):
    status, payload = request("issue", {"sesskey": key, "challenge": challenge(verifier)}, jar)
    assert status == 200, f"Expected grant issuance, HTTP {status}"
    assert set(payload) == {"code", "expires_in"}
    assert re.fullmatch("[a-f0-9]{64}", payload["code"])
    assert payload["expires_in"] == 60
    return payload["code"]


def redeem(code, verifier, secret=SECRET):
    return request("redeem", {"code": code, "verifier": verifier}, secret=secret)


def main():
    verifier = secrets.token_urlsafe(32)
    jar, key, logout = login("lab_manager_001")
    assert request("issue", {"sesskey": key, "challenge": challenge(verifier)})[0] == 401
    assert request("issue", {"sesskey": "invalid", "challenge": challenge(verifier)}, jar)[0] == 403
    assert request("issue", {"sesskey": key, "challenge": "invalid"}, jar)[0] == 403

    student, student_key, _ = login("lab_student_001")
    assert request("issue", {"sesskey": student_key, "challenge": challenge(verifier),
                            "userid": "2", "role": "manager"}, student)[0] == 403

    code = issue(jar, key, verifier)
    assert redeem(code, verifier, None)[0] == 401
    assert redeem(code, verifier, "0" * 64)[0] == 401
    assert redeem(code, secrets.token_urlsafe(32))[0] == 403
    status, result = redeem(code, verifier)
    assert status == 200 and result["scope"] == "system" and result["userid"] > 0
    assert set(result) == {"userid", "scope", "handle", "expires_at"}
    assert re.fullmatch(r"[a-f0-9]{64}", result["handle"])
    assert int(time.time()) < result["expires_at"] <= int(time.time()) + 900
    assert redeem(code, verifier)[0] == 403
    print("Grant: authentication, PKCE and single use verified")

    category, category_key, _ = login("lab_manager_002")
    category_code = issue(category, category_key, verifier)
    status, result = redeem(category_code, verifier)
    assert status == 200 and result["scope"] == "category"

    code = issue(jar, key, verifier)
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        results = list(pool.map(lambda _: redeem(code, verifier)[0], range(2)))
    assert sorted(results) == [200, 403], f"Unexpected concurrency results: {results}"
    print("Grant: concurrent redemption allows exactly one success")

    expired = issue(category, category_key, verifier)
    expiry_start = time.monotonic()
    revoked = issue(jar, key, verifier)
    # Another session for the same actor must not keep the original grant valid.
    other_jar, other_key, _ = login("lab_manager_001")
    with browser(jar).open(logout, timeout=30) as response:
        response.read()
    assert redeem(revoked, verifier)[0] == 403
    fresh = issue(other_jar, other_key, verifier)
    assert redeem(fresh, verifier)[0] == 200
    print("Grant: exact originating session revoked after logout")

    time.sleep(max(0, 62 - (time.monotonic() - expiry_start)))
    assert redeem(expired, verifier)[0] == 403
    print("Grant: expired grant denied")


if __name__ == "__main__":
    main()
