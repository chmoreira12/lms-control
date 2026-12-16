<?php
// CLI-only fixtures for the disposable LMS Control lab; use Moodle's own APIs.
define('CLI_SCRIPT', true);
require_once('/var/www/html/config.php');
require_once($CFG->dirroot . '/course/lib.php');
require_once($CFG->dirroot . '/user/lib.php');
require_once($CFG->libdir . '/enrollib.php');

if (empty($CFG->lmscontrol_local_lab) || $CFG->wwwroot !== 'http://moodle.test:18080'
        || $CFG->dbhost !== 'moodle-db' || get_site()->shortname !== 'LMSLAB') {
    fwrite(STDERR, "Refusing to run outside the disposable LMS Control lab.\n");
    exit(1);
}
if ($argc > 2 || ($argc === 2 && $argv[1] !== '--verify')) {
    fwrite(STDERR, "Usage: php /opt/lms/seed.php [--verify]\n");
    exit(1);
}
$verify = $argc === 2;
$pass = getenv('MOODLE_FIXTURE_PASSWORD');
if (!$verify && (!$pass || !check_password_policy($pass, $message))) {
    fwrite(STDERR, "Set a fixture password that meets Moodle policy.\n");
    exit(1);
}
\core\session\manager::set_user(get_admin());
$manual = enrol_get_plugin('manual');
if (!$manual) {
    throw new RuntimeException('Manual enrollment plugin is unavailable');
}
$roles = [];
foreach (['student', 'editingteacher', 'manager'] as $shortname) {
    $roles[$shortname] = $DB->get_field('role', 'id', ['shortname' => $shortname], MUST_EXIST);
}

function lab_category(string $idnumber, string $name, int $parent, bool $verify): int {
    global $DB;
    $existing = $DB->get_record('course_categories', ['idnumber' => $idnumber]);
    if ($existing) {
        if ((int)$existing->parent !== $parent) {
            throw new RuntimeException("Unexpected category parent: $idnumber");
        }
        return (int)$existing->id;
    }
    if ($verify) {
        throw new RuntimeException("Missing category: $idnumber");
    }
    return (int)core_course_category::create((object)[
        'name' => $name, 'idnumber' => $idnumber, 'parent' => $parent
    ])->id;
}

function lab_user(string $type, int $index, bool $verify, $password): int {
    global $DB;
    $username = sprintf('lab_%s_%03d', $type, $index);
    $id = $DB->get_field('user', 'id', ['username' => $username, 'deleted' => 0]);
    if ($id) {
        return (int)$id;
    }
    if ($verify) {
        throw new RuntimeException("Missing user: $username");
    }
    return (int)user_create_user((object)[
        'username' => $username,
        'firstname' => ucfirst($type),
        'lastname' => sprintf('Demo %03d', $index),
        'email' => "$username@example.invalid",
        'auth' => 'manual',
        'confirmed' => 1,
        'city' => 'Lab City',
        'country' => 'BR',
        'mnethostid' => $GLOBALS['CFG']->mnet_localhost_id,
        'password' => $password,
    ]);
}

function lab_assignment(int $role, int $user, int $context, bool $verify): void {
    global $DB;
    if (!$verify) {
        role_assign($role, $user, $context);
    }
    if (!$DB->record_exists('role_assignments', ['roleid' => $role, 'userid' => $user, 'contextid' => $context])) {
        throw new RuntimeException('Expected role assignment is missing');
    }
}

function lab_enroll($manual, $instance, int $user, int $role, bool $verify): void {
    global $DB;
    $context = context_course::instance($instance->courseid);
    if (!$verify) {
        $manual->enrol_user($instance, $user, $role);
    }
    if (!$DB->record_exists('user_enrolments', ['enrolid' => $instance->id, 'userid' => $user, 'status' => ENROL_USER_ACTIVE])
            || !$DB->record_exists('role_assignments', [
                'roleid' => $role, 'userid' => $user, 'contextid' => $context->id,
                'component' => '', 'itemid' => 0,
            ])) {
        throw new RuntimeException('Expected active manual enrollment and role are missing');
    }
}

$parents = [];
$categories = [];
for ($i = 1; $i <= 5; $i++) {
    $parents[$i] = lab_category("LAB-CAT-$i", "Lab Category $i", 0, $verify);
    for ($j = 1; $j <= 2; $j++) {
        $categories[] = lab_category("LAB-CAT-$i-$j", "Lab Subcategory $i.$j", $parents[$i], $verify);
    }
}

$students = $teachers = $managers = [];
foreach (['student' => 100, 'teacher' => 10, 'manager' => 3] as $type => $count) {
    for ($i = 1; $i <= $count; $i++) {
        $id = lab_user($type, $i, $verify, $pass);
        if ($type === 'student') {
            $students[] = $id;
        } else if ($type === 'teacher') {
            $teachers[] = $id;
        } else {
            $managers[] = $id;
        }
    }
}

lab_assignment((int)$roles['manager'], $managers[0], context_system::instance()->id, $verify);
lab_assignment((int)$roles['manager'], $managers[1], context_coursecat::instance($parents[1])->id, $verify);
lab_assignment((int)$roles['manager'], $managers[2], context_coursecat::instance($parents[2])->id, $verify);

$anchor = strtotime('today UTC');
for ($i = 0; $i < 20; $i++) {
    $shortname = sprintf('LAB-COURSE-%02d', $i + 1);
    $category = $categories[$i % count($categories)];
    $course = $DB->get_record('course', ['shortname' => $shortname]);
    if (!$course) {
        if ($verify) {
            throw new RuntimeException("Missing course: $shortname");
        }
        // Four lifecycle/visibility examples, including open-ended courses.
        $offsets = [[10, 40], [-10, 20], [-60, -30], [-10, null]];
        [$start, $end] = $offsets[$i % 4];
        $course = create_course((object)[
            'fullname' => 'Lab Course ' . ($i + 1),
            'shortname' => $shortname,
            'category' => $category,
            'visible' => $i % 4 === 3 ? 0 : 1,
            'startdate' => $anchor + $start * DAYSECS,
            'enddate' => $end === null ? 0 : $anchor + $end * DAYSECS,
            'format' => 'topics',
        ]);
    }
    if ((int)$course->category !== $category) {
        throw new RuntimeException("Unexpected course category: $shortname");
    }
    $instance = null;
    foreach (enrol_get_instances($course->id, true) as $candidate) {
        if ($candidate->enrol === 'manual') {
            $instance = $candidate;
            break;
        }
    }
    if (!$instance) {
        if ($verify) {
            throw new RuntimeException("Missing manual enrollment instance: $shortname");
        }
        $instanceid = $manual->add_instance($course, ['status' => ENROL_INSTANCE_ENABLED]);
        $instance = $DB->get_record('enrol', ['id' => $instanceid], '*', MUST_EXIST);
    }
    for ($j = 0; $j < 15; $j++) {
        $student = $students[($i * 15 + $j) % count($students)];
        lab_enroll($manual, $instance, $student, (int)$roles['student'], $verify);
    }
    lab_enroll($manual, $instance, $teachers[$i % count($teachers)], (int)$roles['editingteacher'], $verify);
    if ($DB->count_records('user_enrolments', ['enrolid' => $instance->id]) !== 16) {
        throw new RuntimeException("Unexpected enrollment count: $shortname");
    }
}
echo "Verified fixture identities: 5 root categories, 10 subcategories, 20 courses, "
    . "100 students, 10 teachers, 3 managers, 300 student and 20 teacher enrollments.\n";
