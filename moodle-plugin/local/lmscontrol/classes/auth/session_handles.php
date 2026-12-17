<?php
namespace local_lmscontrol\auth;

defined('MOODLE_INTERNAL') || die();

use core\session\manager;
use local_lmscontrol\access\eligibility;

/** Opaque server-to-server handles; never browser credentials. */
final class session_handles {
    private const TABLE = 'local_lmscontrol_handle';
    public const TTL = 900;

    public static function live_actor(int $userid, string $sessionhash): ?array {
        global $DB;
        $user = $DB->get_record('user', ['id' => $userid]);
        if (!$user) {
            return null;
        }
        $live = false;
        foreach (manager::get_sessions_by_userid($userid) as $record) {
            if (hash_equals($sessionhash, hash('sha256', $record->sid))
                    && manager::session_exists($record->sid)) {
                $live = true;
                break;
            }
        }
        if (!$live) {
            return null;
        }
        $scope = eligibility::scope_for_user($user);
        return $scope === null ? null : ['userid' => $userid, 'scope' => $scope];
    }

    /** Called only after authenticated, single-use grant redemption. */
    public static function issue(int $userid, string $sessionhash): ?array {
        global $DB;
        $actor = self::live_actor($userid, $sessionhash);
        if ($actor === null) {
            return null;
        }
        $now = time();
        $DB->delete_records_select(self::TABLE, 'expiresat <= ?', [$now]);
        $handle = bin2hex(random_bytes(32));
        $expiry = $now + self::TTL;
        $DB->insert_record(self::TABLE, (object)[
            'handlehash' => hash('sha256', $handle),
            'sessionhash' => $sessionhash,
            'userid' => $userid,
            'expiresat' => $expiry,
        ]);
        return $actor + ['handle' => $handle, 'expires_at' => $expiry];
    }

    /** Idempotent revocation; does not end the original Moodle browser session. */
    public static function revoke(string $handle): bool {
        global $DB;
        if (!preg_match('/\A[a-f0-9]{64}\z/', $handle)) {
            return false;
        }
        $hash = hash('sha256', $handle);
        $lock = \core\lock\lock_config::get_lock_factory('local_lmscontrol_handles')->get_lock($hash, 5);
        if (!$lock) {
            return false;
        }
        try {
            $DB->delete_records(self::TABLE, ['handlehash' => $hash]);
            return true;
        } finally {
            $lock->release();
        }
    }

    /** Point-in-time check: no extension or cached positive authorization. */
    public static function validate(string $handle): ?array {
        global $DB;
        if (!preg_match('/\A[a-f0-9]{64}\z/', $handle)) {
            return null;
        }
        $hash = hash('sha256', $handle);
        $lock = \core\lock\lock_config::get_lock_factory('local_lmscontrol_handles')->get_lock($hash, 5);
        if (!$lock) {
            return null;
        }
        try {
            $record = $DB->get_record(self::TABLE, ['handlehash' => $hash]);
            if (!$record) {
                return null;
            }
            $actor = (int)$record->expiresat > time()
                ? self::live_actor((int)$record->userid, $record->sessionhash) : null;
            if ($actor === null || (int)$record->expiresat <= time()) {
                $DB->delete_records(self::TABLE, ['id' => $record->id]);
                return null;
            }
            return $actor + ['expires_at' => (int)$record->expiresat];
        } finally {
            $lock->release();
        }
    }
}
