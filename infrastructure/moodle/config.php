<?php
// Configuration for the isolated local lab only. Never deploy this file to a real Moodle.
unset($CFG);
global $CFG;
$CFG = new stdClass();
$CFG->dbtype = 'pgsql';
$CFG->dblibrary = 'native';
$CFG->dbhost = 'moodle-db';
$CFG->dbname = 'moodle';
$CFG->dbuser = 'moodle_app';
$CFG->dbpass = getenv('MOODLE_DB_PASSWORD');
if ($CFG->dbpass === false || $CFG->dbpass === '') {
    throw new RuntimeException('MOODLE_DB_PASSWORD is required');
}
$CFG->prefix = 'mdl_';
$CFG->dboptions = ['dbpersist' => false, 'dbport' => 5432, 'dbsocket' => false];
$CFG->wwwroot = 'http://moodle.test:18080';
$CFG->dataroot = '/var/www/moodledata';
$CFG->directorypermissions = 02770;
$CFG->admin = 'admin';
$CFG->routerconfigured = false;
$CFG->noemailever = true;
$CFG->lmscontrol_local_lab = true;
require_once(__DIR__ . '/lib/setup.php');
