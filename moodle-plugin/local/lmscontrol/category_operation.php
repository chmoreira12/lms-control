<?php
define('NO_MOODLE_COOKIES', true);
require_once(__DIR__ . '/../../config.php');

use local_lmscontrol\academic\category_command;
use local_lmscontrol\academic\category_writer;
use local_lmscontrol\auth\lab_http;

$secret = lab_http::require_enabled();
$presented = $_SERVER['HTTP_X_LMS_BRIDGE_SECRET'] ?? '';
if (!is_string($presented) || !hash_equals($secret, $presented)) {
    lab_http::respond(401, ['error' => 'unauthorized']);
}
if (getenv('LMS_CATEGORY_READ_ENABLED') !== 'true' || getenv('LMS_CATEGORY_WRITE_ENABLED') !== 'true') {
    lab_http::respond(404, ['error' => 'not_available']);
}
$handle = lab_http::field('handle');
try {
    if (count($_POST) === 2 && isset($_POST['handle'], $_POST['command']) && is_string($_POST['command'])) {
        $command = category_command::parse($_POST['command']);
        if (!$command) lab_http::respond(400, ['error' => 'invalid_request']);
        $result = category_writer::execute($handle, $command);
    } else if (count($_POST) === 2 && isset($_POST['handle'], $_POST['operationId'])) {
        $key = lab_http::field('operationId');
        if (!category_command::uuid($key)) lab_http::respond(400, ['error' => 'invalid_request']);
        $result = category_writer::status($handle, $key);
    } else {
        lab_http::respond(400, ['error' => 'invalid_request']);
    }
    if (!$result) lab_http::respond(403, ['error' => 'forbidden']);
    lab_http::respond(200, $result);
} catch (\Throwable $error) {
    lab_http::respond(503, ['error' => 'unavailable']);
}
