<?php
define('NO_MOODLE_COOKIES', true);
require_once(__DIR__ . '/../../config.php');

use local_lmscontrol\auth\session_handles;
use local_lmscontrol\auth\lab_http;

$secret = lab_http::require_enabled();
$presented = $_SERVER['HTTP_X_LMS_BRIDGE_SECRET'] ?? '';
if (!is_string($presented) || !hash_equals($secret, $presented)) {
    lab_http::respond(401, ['error' => 'unauthorized']);
}
$result = session_handles::validate(lab_http::field('handle'));
if ($result === null) {
    lab_http::respond(403, ['error' => 'invalid_handle']);
}
lab_http::respond(200, $result);
