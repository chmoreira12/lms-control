<?php
namespace local_lmscontrol\auth;

defined('MOODLE_INTERNAL') || die();

use core\session\manager;
use local_lmscontrol\access\eligibility;

/** A lab-only one-time grant, not a central session or an academic API credential. */
final class grants {
    public const TTL = 60;
    private const TABLE = 'local_lmscontrol_grant';

    public static function challenge(string $verifier): string {
        return rtrim(strtr(base64_encode(hash('sha256', $verifier, true)), '+/', '-_'), '=');
    }

    public static function issue(string $challenge): ?string {
        global $DB, $USER;
        if (!preg_match('/\A[A-Za-z0-9_-]{43}\z/', $challenge) || eligibility::scope() === null
                || !session_id() || !manager::session_exists(session_id())) {
            return null;
        }
        $now = time();
        $DB->delete_records_select(self::TABLE, 'expiresat <= ?', [$now]);
        $code = bin2hex(random_bytes(32));
        $DB->insert_record(self::TABLE, (object)[
            'codehash' => hash('sha256', $code),
            'sessionhash' => hash('sha256', session_id()),
            'userid' => $USER->id,
            'challenge' => $challenge,
            'expiresat' => $now + self::TTL,
        ]);
        return $code;
    }

    /** Caller must authenticate independently before invoking this method. */
    public static function redeem(string $code, string $verifier): ?array {
        global $DB;
        if (!preg_match('/\A[a-f0-9]{64}\z/', $code)
                || !preg_match('/\A[A-Za-z0-9._~-]{43,128}\z/', $verifier)) {
            return null;
        }
        $hash = hash('sha256', $code);
        $factory = \core\lock\lock_config::get_lock_factory('local_lmscontrol_grants');
        $lock = $factory->get_lock($hash, 5);
        if (!$lock) {
            return null;
        }
        try {
            $grant = $DB->get_record(self::TABLE, ['codehash' => $hash]);
            if (!$grant) {
                return null;
            }
            if ((int)$grant->expiresat <= time()) {
                $DB->delete_records(self::TABLE, ['id' => $grant->id]);
                return null;
            }
            if (!hash_equals($grant->challenge, self::challenge($verifier))) {
                return null;
            }
            // Consume before returning a result. If any subsequent validation fails,
            // the caller must begin a new authorization attempt.
            $DB->delete_records(self::TABLE, ['id' => $grant->id]);
            $user = $DB->get_record('user', ['id' => $grant->userid]);
            if (!$user || !self::session_is_live((int)$grant->userid, $grant->sessionhash)) {
                return null;
            }
            $scope = eligibility::scope_for_user($user);
            if ($scope === null || (int)$grant->expiresat <= time()) {
                return null;
            }
            return ['userid' => (int)$user->id, 'scope' => $scope];
        } finally {
            $lock->release();
        }
    }

    private static function session_is_live(int $userid, string $digest): bool {
        foreach (manager::get_sessions_by_userid($userid) as $record) {
            if (hash_equals($digest, hash('sha256', $record->sid))
                    && manager::session_exists($record->sid)) {
                return true;
            }
        }
        return false;
    }
}
