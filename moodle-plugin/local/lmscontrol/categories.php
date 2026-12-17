<?php
define('NO_MOODLE_COOKIES', true);
require_once(__DIR__ . '/../../config.php');

use local_lmscontrol\academic\category_reader;
use local_lmscontrol\auth\lab_http;
use local_lmscontrol\auth\session_handles;

$secret = lab_http::require_enabled();
$presented = $_SERVER['HTTP_X_LMS_BRIDGE_SECRET'] ?? '';
if (!is_string($presented) || !hash_equals($secret, $presented)) {
    lab_http::respond(401, ['error' => 'unauthorized']);
}
if (getenv('LMS_CATEGORY_READ_ENABLED') !== 'true') {
    lab_http::respond(404, ['error' => 'not_available']);
}
if (count($_POST) !== 2 || !isset($_POST['handle'], $_POST['after'])) {
    lab_http::respond(400, ['error' => 'invalid_request']);
}
$handle = lab_http::field('handle');
$after = lab_http::field('after');
if (!preg_match('/\A(?:0|[1-9][0-9]{0,9})\z/', $after)) {
    lab_http::respond(400, ['error' => 'invalid_request']);
}
$actor = session_handles::validate($handle);
if ($actor === null) {
    lab_http::respond(403, ['error' => 'forbidden']);
}
try {
    $page = category_reader::page($actor['userid'], (int)$after);
    if ($page === null || session_handles::validate($handle) !== $actor) {
        lab_http::respond(403, ['error' => 'forbidden']);
    }
} catch (\Throwable $error) {
    // Do not return internal Moodle exceptions, SQL or unauthorized category metadata.
    lab_http::respond(503, ['error' => 'unavailable']);
}
lab_http::respond(200, $page);
