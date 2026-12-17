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
$handle = lab_http::field('handle');
if (!preg_match('/\A[a-f0-9]{64}\z/', $handle)) {
    lab_http::respond(400, ['error' => 'invalid_request']);
}
if (!session_handles::revoke($handle)) {
    lab_http::respond(503, ['error' => 'unavailable']);
}
lab_http::respond(200, ['revoked' => true]);
