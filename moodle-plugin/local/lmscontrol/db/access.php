<?php
defined('MOODLE_INTERNAL') || die();

$capabilities = [
    'local/lmscontrol:accesscentral' => [
        'captype' => 'read',
        'contextlevel' => CONTEXT_COURSECAT,
        'archetypes' => [
            'manager' => CAP_ALLOW,
        ],
    ],
];
