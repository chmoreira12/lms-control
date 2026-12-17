"""Extended fixture acceptance: real pagination and hidden-category permissions.
This script adds only named synthetic fixtures to the disposable lab.
"""
import sys
from moodle_categories_flow import all_categories, page
from moodle_gateway_flow import authorize
from moodle_eligibility import login
from moodle_session_handles import lab_cli

STAGE = "startup"
CREATE = """
\\core\\session\\manager::set_user(get_admin());
for ($i = 1; $i <= 55; $i++) {
    $key = sprintf('LMS-PAGE-%03d', $i);
    if (!$DB->record_exists('course_categories', ['idnumber' => $key])) {
        core_course_category::create((object)['name' => sprintf('Pagination Lab %03d', $i),
            'idnumber' => $key, 'parent' => 0]);
    }
}
$parent = $DB->get_field('course_categories', 'id', ['idnumber' => 'LMS-PAGE-001'], MUST_EXIST);
$hidden = $DB->get_record('course_categories', ['idnumber' => 'LMS-HIDDEN-LAB']);
if (!$hidden) {
    core_course_category::create((object)['name' => 'Hidden Lab Category',
        'idnumber' => 'LMS-HIDDEN-LAB', 'parent' => $parent, 'visible' => 0]);
}
"""
HIDDEN_CONTEXT = """
$role = $DB->get_field('role', 'id', ['shortname' => 'manager'], MUST_EXIST);
$category = $DB->get_record('course_categories', ['idnumber' => 'LMS-HIDDEN-LAB'], '*', MUST_EXIST);
if ((int)$category->visible !== 0) { exit(3); }
$context = context_coursecat::instance($category->id)->id;
"""


def main():
    global STAGE
    STAGE = "create-fixtures"
    lab_cli(CREATE)
    STAGE = "pagination"
    jar, _, _ = login("lab_manager_001")
    authorize(jar)
    first = page(jar)
    assert len(first["items"]) == 50
    assert first["nextAfter"] == first["items"][-1]["id"]
    all_items = all_categories(jar)
    assert len(all_items) > 50
    names = {item["name"] for item in all_items}
    assert {f"Pagination Lab {i:03d}" for i in range(1, 56)} <= names
    STAGE = "hidden-allow"
    visible = all_categories(jar)
    hidden = [c for c in visible if c["name"] == "Hidden Lab Category"]
    assert len(hidden) == 1 and hidden[0]["visible"] is False
    STAGE = "hidden-deny"
    try:
        lab_cli(HIDDEN_CONTEXT + "assign_capability('moodle/category:viewhiddencategories', CAP_PROHIBIT, $role, $context, true);")
        assert not any(c["name"] == "Hidden Lab Category" for c in all_categories(jar))
    finally:
        lab_cli(HIDDEN_CONTEXT + "unassign_capability('moodle/category:viewhiddencategories', $role, $context);")
    assert any(c["name"] == "Hidden Lab Category" for c in all_categories(jar))
    print("Categories extended: real pagination and hidden-category capability verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Categories extended diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
