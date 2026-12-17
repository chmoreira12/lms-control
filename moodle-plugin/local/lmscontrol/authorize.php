<?php
require_once(__DIR__ . '/../../config.php');

use local_lmscontrol\access\eligibility;
use local_lmscontrol\auth\browser_request;
use local_lmscontrol\auth\grants;
use local_lmscontrol\auth\lab_http;

$PAGE->set_url(new moodle_url('/local/lmscontrol/authorize.php'));
$PAGE->set_context(context_system::instance());
$secret = lab_http::require_lab_secret();
$method = $_SERVER['REQUEST_METHOD'];
if ($method !== 'GET' && $method !== 'POST') {
    header('Allow: GET, POST');
    lab_http::respond(405, ['error' => 'method_not_allowed']);
}
$fields = $method === 'GET' ? $_GET : $_POST;
$expected = ['state', 'challenge', 'expires', 'signature'];
if (array_key_exists('edge', $fields)) {
    $expected[] = 'edge';
}
if ($method === 'POST') {
    $expected[] = 'sesskey';
}
if (count($fields) !== count($expected) || array_diff(array_keys($fields), $expected)
        || ($method === 'POST' && !empty($_SERVER['QUERY_STRING']))
        || !browser_request::valid($fields, $secret)) {
    lab_http::respond(400, ['error' => 'invalid_request']);
}
if (!isloggedin() || isguestuser()) {
    lab_http::respond(401, ['error' => 'moodle_login_required']);
}
require_login(null, false, null, false, true);
if (eligibility::scope() === null) {
    lab_http::respond(403, ['error' => 'forbidden']);
}
if ($method === 'POST') {
    if (!confirm_sesskey(lab_http::field('sesskey'))) {
        lab_http::respond(403, ['error' => 'forbidden']);
    }
    $code = grants::issue($fields['challenge']);
    if ($code === null) {
        lab_http::respond(403, ['error' => 'forbidden']);
    }
    header('Cache-Control: no-store, private');
    header('Referrer-Policy: no-referrer');
    header('Location: ' . browser_request::callback($fields) . '?' . http_build_query([
        'state' => $fields['state'], 'code' => $code,
    ], '', '&', PHP_QUERY_RFC3986), true, 303);
    exit;
}
header('Content-Type: text/html; charset=utf-8');
header('Cache-Control: no-store, private');
header('Referrer-Policy: no-referrer');
header('X-Content-Type-Options: nosniff');
// Chromium checks form-action on the redirect chain as well as the initial POST.
$callbackorigin = isset($fields['edge']) ? 'http://localhost:18083' : 'http://localhost:18082';
header("Content-Security-Policy: default-src 'none'; form-action 'self' " . $callbackorigin . "; frame-ancestors 'none'; base-uri 'none'");
echo '<!doctype html><html lang="pt-BR"><meta charset="utf-8"><title>LMS Control — autorização</title>';
echo '<h1>Autorizar LMS Control</h1><p>Confirme a verificação de acesso da sua sessão Moodle no laboratório. A sessão da central será criada somente se o modo de sessões estiver habilitado.</p>';
echo '<form method="post" action="/local/lmscontrol/authorize.php">';
foreach ($expected as $name) {
    echo '<input type="hidden" name="' . s($name) . '" value="' . s($fields[$name]) . '">';
}
echo '<input type="hidden" name="sesskey" value="' . s(sesskey()) . '">';
echo '<button type="submit">Confirmar autorização</button></form></html>';
