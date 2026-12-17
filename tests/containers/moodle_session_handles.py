"""Live handle revalidation tests. All mutations are restricted to disposable fixtures."""
import hashlib
import secrets
import subprocess

from moodle_eligibility import browser, login
from moodle_grants import SECRET, issue, redeem, request


def acquire(jar, key):
    verifier = secrets.token_urlsafe(32)
    status, actor = redeem(issue(jar, key, verifier), verifier)
    assert status == 200
    return actor


def check(actor, expected=200, secret=SECRET):
    status, result = request("validate", {"handle": actor["handle"]}, secret=secret)
    assert status == expected, f"Expected validation HTTP {expected}, got {status}"
    if expected == 200:
        assert result == {k: actor[k] for k in ("userid", "scope", "expires_at")}


def lab_cli(body):
    # Source is sent over stdin, not exposed as a web endpoint or persisted in the image.
    code = """<?php
define('CLI_SCRIPT', true);
require('/var/www/html/config.php');
if (empty($CFG->lmscontrol_local_lab) || $CFG->wwwroot !== 'http://moodle.test:18080'
        || $CFG->dbhost !== 'moodle-db' || get_site()->shortname !== 'LMSLAB') {
    exit(2);
}
""" + body
    result = subprocess.run(
        ["docker", "compose", "exec", "-T", "-u", "www-data", "moodle", "php"],
        input=code, text=True, capture_output=True, timeout=30,
    )
    assert result.returncode == 0, "Disposable fixture adjustment failed"


def main():
    jar, key, logout = login("lab_manager_001")
    actor = acquire(jar, key)
    check(actor)
    check(actor, 401, secret=None)
    check(actor, 401, secret="0" * 64)
    assert request("validate", {"handle": "0" * 64}, secret=SECRET)[0] == 403
    other, other_key, _ = login("lab_manager_001")
    other_actor = acquire(other, other_key)
    with browser(jar).open(logout, timeout=30) as response:
        response.read()
    check(actor, 403)
    check(other_actor)
    print("Handle: exact originating session invalidated after logout")

    expired = acquire(other, other_key)
    digest = hashlib.sha256(expired["handle"].encode("ascii")).hexdigest()
    # Simulate elapsed time in the persisted fixture, not a reduced production TTL.
    lab_cli("$DB->set_field('local_lmscontrol_handle', 'expiresat', time() - 1, "
            "['handlehash' => '" + digest + "']);")
    check(expired, 403)
    print("Handle: persisted expiry enforced")

    explicit = acquire(other, other_key)
    assert request("revoke", {"handle": explicit["handle"]}, secret="0" * 64)[0] == 401
    check(explicit)
    for _ in range(2):
        assert request("revoke", {"handle": explicit["handle"]}, secret=SECRET) == (200, {"revoked": True})
    check(explicit, 403)
    check(acquire(other, other_key))
    print("Handle: explicit authenticated revocation is idempotent and preserves Moodle login")

    category, cat_key, _ = login("lab_manager_003")
    scoped = acquire(category, cat_key)
    check(scoped)
    role_context = """
$role = $DB->get_field('role', 'id', ['shortname' => 'manager'], MUST_EXIST);
$user = $DB->get_field('user', 'id', ['username' => 'lab_manager_003'], MUST_EXIST);
$category = $DB->get_field('course_categories', 'id', ['idnumber' => 'LAB-CAT-2'], MUST_EXIST);
$context = context_coursecat::instance($category)->id;
"""
    try:
        lab_cli(role_context + "role_unassign($role, $user, $context);")
        check(scoped, 403)
    finally:
        lab_cli(role_context + "role_assign($role, $user, $context);")
    # A denied handle must not reactivate when the permission is restored.
    check(scoped, 403)
    print("Handle: capability removal invalidates handle even after restoration")


if __name__ == "__main__":
    main()
