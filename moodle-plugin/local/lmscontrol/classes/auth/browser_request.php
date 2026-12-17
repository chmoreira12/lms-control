<?php
namespace local_lmscontrol\auth;

defined('MOODLE_INTERNAL') || die();

/** Single fixed lab client; no request-controlled callback URL. */
final class browser_request {
    public const CALLBACK = 'http://localhost:18082/auth/lab/callback';

    public const EDGE_CALLBACK = 'http://localhost:18083/auth/lab/callback';

    public static function callback(array $fields): string {
        return ($fields['edge'] ?? '') === 'gateway' ? self::EDGE_CALLBACK : self::CALLBACK;
    }

    public static function valid(array $fields, string $secret): bool {
        foreach (['state', 'challenge', 'expires', 'signature'] as $name) {
            if (!isset($fields[$name]) || !is_string($fields[$name])) {
                return false;
            }
        }
        if (!preg_match('/\A[A-Za-z0-9_-]{43}\z/', $fields['state'])
                || !preg_match('/\A[A-Za-z0-9_-]{43}\z/', $fields['challenge'])
                || !preg_match('/\A[0-9]{10}\z/', $fields['expires'])
                || !preg_match('/\A[a-f0-9]{64}\z/', $fields['signature'])) {
            return false;
        }
        $now = time();
        $expiry = (int)$fields['expires'];
        if ($expiry <= $now || $expiry > $now + 185) {
            return false;
        }
        if (array_key_exists('edge', $fields) && $fields['edge'] !== 'gateway') {
            return false;
        }
        $message = "lmscontrol-browser-v1\n" . $fields['state'] . "\n"
            . $fields['challenge'] . "\n" . $fields['expires'];
        if (isset($fields['edge'])) {
            $message .= "\nedge=gateway";
        }
        return hash_equals(hash_hmac('sha256', $message, $secret), $fields['signature']);
    }
}
