<?php
defined('MOODLE_INTERNAL') || die();

function xmldb_local_lmscontrol_upgrade($oldversion): bool {
    global $DB;
    if ($oldversion < 2026121601) {
        $dbman = $DB->get_manager();
        $table = new xmldb_table('local_lmscontrol_grant');
        $table->add_field('id', XMLDB_TYPE_INTEGER, '10', null, XMLDB_NOTNULL, XMLDB_SEQUENCE);
        $table->add_field('codehash', XMLDB_TYPE_CHAR, '64', null, XMLDB_NOTNULL);
        $table->add_field('sessionhash', XMLDB_TYPE_CHAR, '64', null, XMLDB_NOTNULL);
        $table->add_field('userid', XMLDB_TYPE_INTEGER, '10', null, XMLDB_NOTNULL);
        $table->add_field('challenge', XMLDB_TYPE_CHAR, '43', null, XMLDB_NOTNULL);
        $table->add_field('expiresat', XMLDB_TYPE_INTEGER, '10', null, XMLDB_NOTNULL);
        $table->add_key('primary', XMLDB_KEY_PRIMARY, ['id']);
        $table->add_key('userid', XMLDB_KEY_FOREIGN, ['userid'], 'user', ['id']);
        $table->add_index('codehash', XMLDB_INDEX_UNIQUE, ['codehash']);
        $table->add_index('expiresat', XMLDB_INDEX_NOTUNIQUE, ['expiresat']);
        if (!$dbman->table_exists($table)) {
            $dbman->create_table($table);
        }
        upgrade_plugin_savepoint(true, 2026121601, 'local', 'lmscontrol');
    }
    if ($oldversion < 2026121602) {
        $dbman = $DB->get_manager();
        $table = new xmldb_table('local_lmscontrol_handle');
        $table->add_field('id', XMLDB_TYPE_INTEGER, '10', null, XMLDB_NOTNULL, XMLDB_SEQUENCE);
        $table->add_field('handlehash', XMLDB_TYPE_CHAR, '64', null, XMLDB_NOTNULL);
        $table->add_field('sessionhash', XMLDB_TYPE_CHAR, '64', null, XMLDB_NOTNULL);
        $table->add_field('userid', XMLDB_TYPE_INTEGER, '10', null, XMLDB_NOTNULL);
        $table->add_field('expiresat', XMLDB_TYPE_INTEGER, '10', null, XMLDB_NOTNULL);
        $table->add_key('primary', XMLDB_KEY_PRIMARY, ['id']);
        $table->add_key('userid', XMLDB_KEY_FOREIGN, ['userid'], 'user', ['id']);
        $table->add_index('handlehash', XMLDB_INDEX_UNIQUE, ['handlehash']);
        $table->add_index('expiresat', XMLDB_INDEX_NOTUNIQUE, ['expiresat']);
        if (!$dbman->table_exists($table)) {
            $dbman->create_table($table);
        }
        upgrade_plugin_savepoint(true, 2026121602, 'local', 'lmscontrol');
    }
    return true;
}
