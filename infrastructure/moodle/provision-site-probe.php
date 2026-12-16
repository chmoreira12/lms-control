<?php
// Creates a restricted, short-lived read-only web service token for the disposable lab.
define('CLI_SCRIPT', true);
require_once('/var/www/html/config.php');
require_once($CFG->dirroot . '/webservice/lib.php');
require_once($CFG->dirroot . '/user/lib.php');

if (empty($CFG->lmscontrol_local_lab) || $CFG->wwwroot !== 'http://moodle.test:18080'
        || $CFG->dbhost !== 'moodle-db' || get_site()->shortname !== 'LMSLAB') {
    fwrite(STDERR, "Refusing to configure a service outside the disposable lab.\n");
    exit(1);
}
\core\session\manager::set_user(get_admin());
$context = context_system::instance();
set_config('enablewebservices', 1);
$protocols = array_filter(explode(',', (string)get_config('core', 'webserviceprotocols')));
if (!in_array('rest', $protocols, true)) {
    $protocols[] = 'rest';
    set_config('webserviceprotocols', implode(',', $protocols));
}

$username = 'lab_site_probe';
$user = $DB->get_record('user', ['username' => $username, 'deleted' => 0]);
if (!$user) {
    $userid = user_create_user((object)[
        'username' => $username, 'firstname' => 'Site', 'lastname' => 'Probe',
        'email' => 'lab_site_probe@example.invalid', 'city' => 'Lab City', 'country' => 'BR',
        'auth' => 'manual', 'confirmed' => 1, 'mnethostid' => $CFG->mnet_localhost_id,
        'password' => 'Aa1!' . random_string(48),
    ]);
    $user = $DB->get_record('user', ['id' => $userid], '*', MUST_EXIST);
}
if (is_siteadmin($user) || $user->suspended) {
    throw new RuntimeException('Probe account is not suitable');
}
$roleid = $DB->get_field('role', 'id', ['shortname' => 'lmslabprobe']);
if (!$roleid) {
    $roleid = create_role('LMS lab probe', 'lmslabprobe', 'Read-only lab REST probe');
    set_role_contextlevels($roleid, [CONTEXT_SYSTEM]);
}
assign_capability('webservice/rest:use', CAP_ALLOW, $roleid, $context->id);
role_assign($roleid, $user->id, $context->id);

$ws = new webservice();
$service = $ws->get_external_service_by_shortname('lmslabprobe');
if (!$service) {
    $id = $ws->add_external_service((object)[
        'name' => 'LMS Control lab site probe', 'shortname' => 'lmslabprobe',
        'enabled' => 1, 'restrictedusers' => 1, 'downloadfiles' => 0, 'uploadfiles' => 0,
        'requiredcapability' => 'webservice/rest:use',
    ]);
    $service = $DB->get_record('external_services', ['id' => $id], '*', MUST_EXIST);
}
if (!$service->enabled || !$service->restrictedusers || $service->downloadfiles || $service->uploadfiles
        || $service->requiredcapability !== 'webservice/rest:use') {
    throw new RuntimeException('Unexpected probe service configuration');
}
$function = 'core_webservice_get_site_info';
if (!$ws->service_function_exists($function, $service->id)) {
    $ws->add_external_function_to_service($function, $service->id);
}
if ($DB->count_records('external_services_functions', ['externalserviceid' => $service->id]) !== 1) {
    throw new RuntimeException('Probe service must expose exactly one function');
}
if (!$ws->get_ws_authorised_user($service->id, $user->id)) {
    $ws->add_ws_authorised_user((object)['externalserviceid' => $service->id, 'userid' => $user->id]);
}
if ($DB->count_records('external_services_users', ['externalserviceid' => $service->id]) !== 1) {
    throw new RuntimeException('Probe service must authorize exactly one account');
}
// Revoke prior probe tokens; the new token expires after one hour.
foreach ($DB->get_records('external_tokens', ['externalserviceid' => $service->id, 'userid' => $user->id]) as $old) {
    $ws->delete_user_ws_token($old->id);
}
$token = \core_external\util::generate_token(EXTERNAL_TOKEN_PERMANENT, $service, $user->id, $context,
    time() + HOURSECS);
echo $token . PHP_EOL;
