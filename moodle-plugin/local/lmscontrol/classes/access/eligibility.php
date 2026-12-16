<?php
namespace local_lmscontrol\access;

defined('MOODLE_INTERNAL') || die();

/** Entry eligibility only; never use this result to authorize a business operation. */
final class eligibility {
    private const CAPABILITY = 'local/lmscontrol:accesscentral';

    /** Checks the current browser actor, with no client-supplied user id. */
    public static function scope(): ?string {
        global $DB, $USER;

        if (!isloggedin() || isguestuser() || !empty($USER->suspended) || !empty($USER->deleted)) {
            return null;
        }
        // Require an actual capability grant, not the site administrator shortcut.
        if (has_capability(self::CAPABILITY, \context_system::instance(), $USER, false)) {
            return 'system';
        }
        // Stop on first qualifying category. Actual operations must recheck their context.
        $categories = $DB->get_recordset('course_categories', null, 'id ASC', 'id');
        try {
            foreach ($categories as $category) {
                if (has_capability(self::CAPABILITY, \context_coursecat::instance($category->id), $USER, false)) {
                    return 'category';
                }
            }
        } finally {
            $categories->close();
        }
        return null;
    }
}
