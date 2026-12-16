<?php
namespace local_lmscontrol\auth;

defined('MOODLE_INTERNAL') || die();

final class lab_http {
    public static function respond(int $status, array $body): void {
        http_response_code($status);
        header('Content-Type: application/json; charset=utf-8');
        header('Cache-Control: no-store, private');
        header('Referrer-Policy: no-referrer');
        header('X-Content-Type-Options: nosniff');
        echo json_encode($body, JSON_THROW_ON_ERROR);
        exit;
    }

    /** Disabled unless the disposable lab is explicitly configured with a strong secret. */
    public static function require_lab_secret(): string {
        global $CFG;
        $secret = getenv('LMS_BRIDGE_SECRET');
        if (empty($CFG->lmscontrol_local_lab) || $CFG->wwwroot !== 'http://moodle.test:18080'
                || $CFG->dbhost !== 'moodle-db' || get_site()->shortname !== 'LMSLAB'
                || !$secret || !preg_match('/\A[a-f0-9]{64}\z/', $secret)) {
            self::respond(404, ['error' => 'not_available']);
        }
        return $secret;
    }

    public static function require_enabled(): string {
        $secret = self::require_lab_secret();
        if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
            header('Allow: POST');
            self::respond(405, ['error' => 'method_not_allowed']);
        }
        if (!empty($_SERVER['QUERY_STRING'])) {
            self::respond(400, ['error' => 'invalid_request']);
        }
        return $secret;
    }

    public static function field(string $name): string {
        $value = $_POST[$name] ?? '';
        return is_string($value) && strlen($value) <= 128 ? $value : '';
    }
}
