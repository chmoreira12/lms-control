<?php
namespace local_lmscontrol\access;

defined('MOODLE_INTERNAL') || die();

/** Entry eligibility only; never use this result to authorize a business operation. */
final class eligibility {
    private const CAPABILITY = 'local/lmscontrol:accesscentral';

    /** Checks the current browser actor, with no client-supplied user id. */
    public static function scope(): ?string {
        global $USER;

        if (!isloggedin() || isguestuser() || !empty($USER->suspended) || !empty($USER->deleted) || \core\session\manager::is_loggedinas()) {
            return null;
        }
        return self::scope_for_user($USER);
    }

    /** For a server-verified actor only. Does not establish a session. */
    public static function scope_for_user(\stdClass $user): ?string {
        global $DB;
        if (empty($user->id) || isguestuser($user) || !empty($user->suspended)
                || !empty($user->deleted) || empty($user->confirmed)) {
            return null;
        }
        // Require an actual capability grant, not the site administrator shortcut.
        if (has_capability(self::CAPABILITY, \context_system::instance(), $user, false)) {
            return 'system';
        }
        // Stop on first qualifying category. Actual operations must recheck their context.
        $categories = $DB->get_recordset('course_categories', null, 'id ASC', 'id');
        try {
            foreach ($categories as $category) {
                if (has_capability(self::CAPABILITY, \context_coursecat::instance($category->id), $user, false)) {
                    return 'category';
                }
            }
        } finally {
            $categories->close();
        }
        return null;
    }
}
