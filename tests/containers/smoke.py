"""Local infrastructure smoke checks; run only after the disposable lab is installed."""
import http.cookiejar
import os
import subprocess
import urllib.parse
import urllib.request
from html.parser import HTMLParser

BASE = "http://moodle.test:18080"
TOPICS = {
    "lms.batch.item-requested.v1",
    "lms.batch.item-outcome.v1",
    "lms.audit.operation.v1",
}


def compose(*args):
    return subprocess.check_output(["docker", "compose", *args], text=True)


def check_kafka():
    expected = TOPICS | {f"{topic}.dlt" for topic in TOPICS}
    result = compose(
        "exec", "-T", "kafka", "/opt/kafka/bin/kafka-topics.sh",
        "--bootstrap-server", "kafka:29092", "--list",
    )
    missing = expected - set(result.splitlines())
    if missing:
        raise AssertionError(f"Missing topics: {sorted(missing)}")
    print("Kafka: six expected topics present")


class LoginForm(HTMLParser):
    token = None

    def handle_starttag(self, tag, attrs):
        attributes = dict(attrs)
        if tag == "input" and attributes.get("name") == "logintoken":
            self.token = attributes.get("value")


def check_login(username, password):
    opener = urllib.request.build_opener(
        urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar())
    )
    with opener.open(f"{BASE}/my/", timeout=30) as response:
        assert "/login/index.php" in response.geturl(), "Anonymous access was not redirected"
        form = LoginForm()
        form.feed(response.read().decode("utf-8"))
    assert form.token, "Moodle login token not found"
    data = urllib.parse.urlencode(
        {"username": username, "password": password, "logintoken": form.token}
    ).encode()
    with opener.open(f"{BASE}/login/index.php", data=data, timeout=30) as response:
        response.read()
    with opener.open(f"{BASE}/my/", timeout=30) as response:
        page = response.read().decode("utf-8")
        assert "/my/" in response.geturl(), "Authenticated dashboard was not reached"
        assert "/login/logout.php" in page, "Authenticated logout link missing"
    print(f"Moodle: authenticated dashboard reached for {username}")


def main():
    check_kafka()
    for username in ("lab_manager_001", "lab_manager_002", "lab_student_001"):
        check_login(username, os.environ["MOODLE_FIXTURE_PASSWORD"])


if __name__ == "__main__":
    main()
