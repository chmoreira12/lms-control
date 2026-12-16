"""Test-only bridge from a Java-owned challenge to a real lab browser session.

Reads the challenge on stdin. Writes only a disposable grant code on stdout.
Never log stdout or use this helper against a real Moodle.
"""
import re
import sys

from moodle_eligibility import login, browser
from moodle_grants import request


def main():
    challenge = sys.stdin.readline().strip()
    if not re.fullmatch(r"[A-Za-z0-9_-]{43}", challenge):
        raise SystemExit("Invalid test challenge")
    if len(sys.argv) != 2 or sys.argv[1] not in ("system", "category", "logout"):
        raise SystemExit("Invalid test scenario")
    username = "lab_manager_002" if sys.argv[1] == "category" else "lab_manager_001"
    jar, key, logout = login(username)
    status, payload = request("issue", {"sesskey": key, "challenge": challenge}, jar)
    if status != 200 or not re.fullmatch(r"[a-f0-9]{64}", payload.get("code", "")):
        raise SystemExit("Grant issue failed")
    if sys.argv[1] == "logout":
        with browser(jar).open(logout, timeout=30) as response:
            response.read()
    print(payload["code"])


if __name__ == "__main__":
    main()
