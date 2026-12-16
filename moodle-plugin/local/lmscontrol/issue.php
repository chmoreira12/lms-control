<?php
require_once(__DIR__ . '/../../config.php');

use local_lmscontrol\auth\grants;
use local_lmscontrol\auth\lab_http;

$PAGE->set_url(new moodle_url('/local/lmscontrol/issue.php'));
$PAGE->set_context(context_system::instance());
lab_http::require_enabled();
if (!isloggedin() || isguestuser()) {
    lab_http::respond(401, ['error' => 'unauthorized']);
}
require_login(null, false, null, false, true);
if (!confirm_sesskey(lab_http::field('sesskey'))) {
    lab_http::respond(403, ['error' => 'forbidden']);
}
$code = grants::issue(lab_http::field('challenge'));
if ($code === null) {
    lab_http::respond(403, ['error' => 'forbidden']);
}
lab_http::respond(200, ['code' => $code, 'expires_in' => grants::TTL]);
