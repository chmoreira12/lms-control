<?php
// Session-bound eligibility check, not an authentication grant or a business endpoint.
require_once(__DIR__ . '/../../config.php');

$PAGE->set_url(new moodle_url('/local/lmscontrol/eligibility.php'));
$PAGE->set_context(context_system::instance());

function local_lmscontrol_eligibility_response(int $status, array $payload): void {
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store, private');
    header('Referrer-Policy: no-referrer');
    header('X-Content-Type-Options: nosniff');
    echo json_encode($payload, JSON_THROW_ON_ERROR);
    exit;
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    local_lmscontrol_eligibility_response(405, ['eligible' => false]);
}
if (!isloggedin() || isguestuser()) {
    local_lmscontrol_eligibility_response(401, ['eligible' => false]);
}
require_login(null, false, null, false, true);
if (!confirm_sesskey()) {
    local_lmscontrol_eligibility_response(403, ['eligible' => false]);
}
$scope = \local_lmscontrol\access\eligibility::scope();
if ($scope === null) {
    local_lmscontrol_eligibility_response(403, ['eligible' => false]);
}
local_lmscontrol_eligibility_response(200, ['eligible' => true, 'scope' => $scope]);
