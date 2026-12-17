"""Actual category authorization through Gateway/Academic/Identity/Moodle.
Only disposable fixture roles are modified; always restore them.
"""
import http.cookiejar
import json
import sys

from moodle_gateway_flow import EDGE, IDENTITY, ACADEMIC, MOODLE, authorize, request
from moodle_eligibility import login, browser
from moodle_session_handles import lab_cli

URL = EDGE + "/api/v1/categories"
STAGE = "startup"
ROLE_CONTEXT = """
$role = $DB->get_field('role', 'id', ['shortname' => 'manager'], MUST_EXIST);
$user = $DB->get_field('user', 'id', ['username' => 'lab_manager_003'], MUST_EXIST);
$parent = $DB->get_field('course_categories', 'id', ['idnumber' => 'LAB-CAT-2'], MUST_EXIST);
$child = $DB->get_field('course_categories', 'id', ['idnumber' => 'LAB-CAT-2-1'], MUST_EXIST);
$parentcontext = context_coursecat::instance($parent)->id;
$childcontext = context_coursecat::instance($child)->id;
"""


def page(jar, after=None):
    target = URL if after is None else URL + "?after=" + str(after)
    headers, body = request(jar, target, 200, headers={
        "X-Actor-Id": "1", "X-User-Id": "1", "X-LMS-Gateway-Academic-Secret": "forged"})
    assert "no-store" in headers.get("Cache-Control", "")
    result = json.loads(body)
    assert set(result) == {"items", "nextAfter"}
    for item in result["items"]:
        assert set(item) == {"id", "parentId", "name", "visible"}
    return result


def all_categories(jar):
    items, cursor = [], None
    for _ in range(25):
        result = page(jar, cursor)
        items.extend(result["items"])
        cursor = result["nextAfter"]
        if cursor is None:
            ids = [c["id"] for c in items]
            assert ids == sorted(set(ids))
            return items
    raise AssertionError("Category pagination did not terminate")


def expected_branch(items, number):
    expected = {f"Lab Category {number}", f"Lab Subcategory {number}.1", f"Lab Subcategory {number}.2"}
    by_name = {item["name"]: item for item in items}
    assert set(by_name) == expected
    root = by_name[f"Lab Category {number}"]
    assert root["parentId"] is None
    for suffix in (1, 2):
        assert by_name[f"Lab Subcategory {number}.{suffix}"]["parentId"] == root["id"]
    return root["id"]


def main():
    global STAGE
    STAGE = "negative-boundaries"
    empty = http.cookiejar.CookieJar()
    request(empty, URL, 403)
    request(empty, ACADEMIC + "/api/v1/categories", 403)
    request(empty, IDENTITY + "/internal/v1/academic/categories", 401, {"token": "x" * 43, "after": "0"})
    request(empty, EDGE + "/internal/v1/academic/categories", 403, {"token": "x" * 43, "after": "0"})
    request(empty, MOODLE + "/local/lmscontrol/categories.php", 401, {"handle": "x" * 64, "after": "0"})

    STAGE = "global"
    globaljar, _, _ = login("lab_manager_001")
    authorize(globaljar)
    globalitems = all_categories(globaljar)
    expected = {f"Lab Category {i}" for i in range(1, 6)}
    expected |= {f"Lab Subcategory {i}.{j}" for i in range(1, 6) for j in (1, 2)}
    assert expected <= {c["name"] for c in globalitems}
    ids = {c["name"]: c["id"] for c in globalitems}
    assert all(c["parentId"] == ids[f"Lab Category {c['name'].split()[-1].split('.')[0]}"]
               for c in globalitems if c["name"].startswith("Lab Subcategory "))
    request(globaljar, URL + "?after=-1", 400)
    request(globaljar, URL + "?after=0&after=1", 400)
    request(globaljar, URL + "?actorId=1", 400)
    request(globaljar, URL, 403, {})
    request(globaljar, ACADEMIC + "/api/v1/categories", 403)

    STAGE = "scope-isolation"
    first, _, logout = login("lab_manager_002")
    authorize(first)
    firstroot = expected_branch(all_categories(first), 1)
    second, _, _ = login("lab_manager_003")
    authorize(second)
    secondroot = expected_branch(all_categories(second), 2)
    request(first, URL + "?after=" + str(secondroot), 403)
    request(second, URL + "?after=" + str(firstroot), 403)
    assert all(item["id"] > firstroot for item in page(first, firstroot)["items"])

    STAGE = "scope-change"
    # Move only the synthetic manager's assignment to a child while keeping category entry eligibility.
    try:
        lab_cli(ROLE_CONTEXT + "role_assign($role, $user, $childcontext); role_unassign($role, $user, $parentcontext);")
        child = all_categories(second)
        assert len(child) == 1 and child[0]["name"] == "Lab Subcategory 2.1" and child[0]["parentId"] is None
        # Prohibit the operation capability while the central-entry capability remains available.
        lab_cli(ROLE_CONTEXT + "assign_capability('moodle/category:manage', CAP_PROHIBIT, $role, $childcontext, true);")
        assert all_categories(second) == []
    finally:
        lab_cli(ROLE_CONTEXT + "unassign_capability('moodle/category:manage', $role, $childcontext); "
                "role_assign($role, $user, $parentcontext); role_unassign($role, $user, $childcontext);")
    expected_branch(all_categories(second), 2)

    STAGE = "logout"
    with browser(first).open(logout, timeout=30) as response:
        response.read()
    request(first, URL, 403)
    request(second, EDGE + "/auth/lab/logout", 204, {}, {
        "Origin": EDGE, "X-LMS-CSRF": "logout"})
    request(second, URL, 403)
    print("Categories: real hierarchy, context isolation, live capability changes, parent redaction and logout verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Category diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
