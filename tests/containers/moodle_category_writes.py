"""Real category writes in fresh disposable LMSLAB. Never run in an institution."""
import http.cookiejar
import json
import sys
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor
from moodle_gateway_flow import EDGE, ACADEMIC, IDENTITY, MOODLE, authorize, request
from moodle_categories_flow import all_categories
from moodle_eligibility import browser, login
from moodle_session_handles import lab_cli, acquire
from moodle_grants import request as backchannel, SECRET

URL = EDGE + "/api/v1/categories/operations"
STAGE = "startup"


def command(action, **fields):
    return {"operationId": str(uuid.uuid4()), "action": action, **fields}


def post(jar, data, expected=200, origin=EDGE, csrf="category-write", url=URL):
    headers = {"Content-Type": "application/json", "X-Actor-Id": "1", "X-LMS-Gateway-Academic-Secret": "forged"}
    if origin is not None:
        headers["Origin"] = origin
    if csrf is not None:
        headers["X-LMS-CSRF"] = csrf
    req = urllib.request.Request(url, data=json.dumps(data).encode(), headers=headers, method="POST")
    try:
        response = browser(jar, follow=False).open(req, timeout=65)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        assert response.status == expected, "Unexpected operation HTTP status"
        body = response.read()
        return json.loads(body) if body and response.status in (200, 202) else None


def submit(jar, data, status="SUCCEEDED"):
    result = post(jar, data)
    assert result["operationId"] == data["operationId"] and result["action"] == data["action"]
    assert result["status"] == status
    assert (result["categoryId"] is not None) == (status == "SUCCEEDED")
    return result


def item(jar, ident):
    return next(c for c in all_categories(jar) if c["id"] == ident)


def main():
    global STAGE
    STAGE = "anonymous"
    empty = http.cookiejar.CookieJar()
    initial = command("CREATE", parentId=0, name="Unauthorized")
    post(empty, initial, 403)
    request(empty, URL, 403)
    request(empty, IDENTITY + "/internal/v1/academic/category-operation", 401, {"token": "x" * 43, "operationId": initial["operationId"]})
    request(empty, EDGE + "/internal/v1/academic/category-operation", 403, {"token": "x" * 43, "operationId": initial["operationId"]})
    STAGE = "csrf"
    globaljar, globalkey, _ = login("lab_manager_001")
    authorize(globaljar)
    post(globaljar, initial, 403, origin=None)
    post(globaljar, initial, 403, origin=MOODLE)
    post(globaljar, initial, 403, csrf=None)
    post(globaljar, initial, 403, url=ACADEMIC + "/api/v1/categories/operations")
    post(globaljar, dict(initial, actorId=1), 400)
    STAGE = "create"
    suffix = uuid.uuid4().hex[:12]
    root = command("CREATE", parentId=0, name="Write Lab " + suffix)
    receipt = submit(globaljar, root)
    category = receipt["categoryId"]
    assert item(globaljar, category)["name"] == root["name"]
    assert submit(globaljar, root)["categoryId"] == category
    post(globaljar, dict(root, name="Different payload"), 409)
    assert len([c for c in all_categories(globaljar) if c["name"] == root["name"]]) == 1
    _, status = request(globaljar, URL + "?operationId=" + root["operationId"], 200)
    assert json.loads(status)["categoryId"] == category
    STAGE = "rename"
    rename = command("RENAME", categoryId=category, name="Renamed Lab " + suffix)
    submit(globaljar, rename)
    assert item(globaljar, category)["name"] == rename["name"]
    STAGE = "move"
    destination = submit(globaljar, command("CREATE", parentId=0, name="Destination Lab " + suffix))["categoryId"]
    child = submit(globaljar, command("CREATE", parentId=category, name="Child Lab " + suffix))["categoryId"]
    submit(globaljar, command("MOVE", categoryId=category, parentId=child), "REJECTED")
    submit(globaljar, command("MOVE", categoryId=category, parentId=destination))
    assert item(globaljar, category)["parentId"] == destination
    assert item(globaljar, child)["parentId"] == category
    STAGE = "cascade-capability"
    coursekey = "LMS-CASCADE-" + suffix
    lab_cli("""
require_once($CFG->dirroot . '/course/lib.php');
\\core\\session\\manager::set_user(get_admin());
create_course((object)['fullname' => 'Synthetic cascade course', 'shortname' => '""" + coursekey + """',
    'category' => """ + str(child) + """, 'visible' => 1]);
""")
    rolecontext = """
$role = $DB->get_field('role', 'id', ['shortname' => 'manager'], MUST_EXIST);
$course = $DB->get_field('course', 'id', ['shortname' => '""" + coursekey + """'], MUST_EXIST);
$context = context_course::instance($course)->id;
"""
    try:
        lab_cli(rolecontext + "assign_capability('moodle/course:visibility', CAP_PROHIBIT, $role, $context, true);")
        submit(globaljar, command("VISIBILITY", categoryId=category, visible=False), "REJECTED")
        assert item(globaljar, category)["visible"]
    finally:
        lab_cli(rolecontext + "unassign_capability('moodle/course:visibility', $role, $context);")
    STAGE = "visibility"
    submit(globaljar, command("VISIBILITY", categoryId=category, visible=False))
    assert not item(globaljar, category)["visible"] and not item(globaljar, child)["visible"]
    lab_cli("if ((int)$DB->get_field('course', 'visible', ['shortname' => '" + coursekey + "']) !== 0) exit(3);")
    submit(globaljar, command("VISIBILITY", categoryId=category, visible=True))
    assert item(globaljar, category)["visible"] and item(globaljar, child)["visible"]
    lab_cli("if ((int)$DB->get_field('course', 'visible', ['shortname' => '" + coursekey + "']) !== 1) exit(3);")

    STAGE = "scope"
    scoped, _, logout = login("lab_manager_002")
    authorize(scoped)
    branch = next(c for c in all_categories(scoped) if c["name"] == "Lab Category 1")["id"]
    own = submit(scoped, command("CREATE", parentId=branch, name="Scoped Lab " + suffix))["categoryId"]
    submit(scoped, command("RENAME", categoryId=own, name="Scoped Rename " + suffix))
    assert item(scoped, own)["name"] == "Scoped Rename " + suffix
    submit(scoped, command("CREATE", parentId=0, name="Forbidden root"), "REJECTED")
    submit(scoped, command("RENAME", categoryId=category, name="Forbidden rename"), "REJECTED")
    submit(scoped, command("MOVE", categoryId=own, parentId=destination), "REJECTED")
    submit(scoped, command("VISIBILITY", categoryId=own, visible=False), "REJECTED")
    request(scoped, URL + "?operationId=" + root["operationId"], 404)
    post(scoped, root, 409)
    _, history = request(scoped, URL, 200)
    assert all(row["operationId"] != root["operationId"] for row in json.loads(history))
    assert item(globaljar, category)["name"] == rename["name"]
    STAGE = "audit"
    # Inspect only synthetic operation receipts inside Moodle via the guarded CLI.
    lab_cli("""
$actor = $DB->get_field('user', 'id', ['username' => 'lab_manager_001'], MUST_EXIST);
$row = $DB->get_record('local_lmscontrol_catop', ['operationkey' => '""" + rename["operationId"] + """'], '*', MUST_EXIST);
if ((int)$row->userid !== (int)$actor || $row->status !== 'SUCCEEDED'
    || json_decode($row->beforedata, true)['name'] === json_decode($row->afterdata, true)['name']) exit(3);
""")
    STAGE = "logout"
    with browser(scoped).open(logout, timeout=30) as response:
        response.read()
    post(scoped, command("RENAME", categoryId=own, name="Expired"), 403)
    STAGE = "remote-idempotency"
    authority = acquire(globaljar, globalkey)
    remote = command("CREATE", parentId=destination, name="Receipt Lab " + suffix)
    fields = {"handle": authority["handle"], "command": json.dumps(remote)}
    assert backchannel("category_operation", fields, secret=None)[0] == 401
    with ThreadPoolExecutor(max_workers=2) as pool:
        receipts = list(pool.map(lambda _: backchannel("category_operation", fields, secret=SECRET), range(2)))
    assert receipts[0][0] == receipts[1][0] == 200
    assert receipts[0][1] == receipts[1][1] and receipts[0][1]["status"] == "SUCCEEDED"
    assert len([c for c in all_categories(globaljar) if c["name"] == remote["name"]]) == 1
    assert backchannel("category_operation", {"handle": authority["handle"], "operationId": remote["operationId"]}, secret=SECRET) == receipts[0]
    print("Category authority: concurrent direct receipt replay and course cascade verified")
    STAGE = "performance"
    durations = []
    for _ in range(10):
        started = time.monotonic()
        request(globaljar, EDGE + "/api/v1/categories", 200)
        durations.append(time.monotonic() - started)
    assert max(durations) < 30
    print("Category writes: create, rename, move, visibility, replay, scoped denial, audit and logout verified")
    print(f"Category read smoke: 10 requests; mean={sum(durations)/len(durations):.3f}s; max={max(durations):.3f}s")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Category write diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
