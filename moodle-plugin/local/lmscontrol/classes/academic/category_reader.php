<?php
namespace local_lmscontrol\academic;

defined('MOODLE_INTERNAL') || die();

/** Read-only projection. Never infer access from a manager role name or entry scope. */
final class category_reader {
    private const PAGE_SIZE = 50;
    private const SCAN_LIMIT = 1000;

    private static function allowed(\stdClass $category, int $userid): bool {
        $context = \context_coursecat::instance((int)$category->id);
        return has_capability('local/lmscontrol:accesscentral', $context, $userid, false)
            && has_capability('moodle/category:manage', $context, $userid, false)
            && ((bool)$category->visible
                || has_capability('moodle/category:viewhiddencategories', $context, $userid, false));
    }

    /** Cursor is an authorized category ID, not an unauthorized scanned record. */
    public static function page(int $userid, int $after): ?array {
        global $DB;
        if ($after > 0) {
            $cursor = $DB->get_record('course_categories', ['id' => $after], 'id,parent,visible');
            if (!$cursor || !self::allowed($cursor, $userid)) {
                return null;
            }
        }
        $items = [];
        $scanned = 0;
        $next = null;
        $records = $DB->get_recordset_select('course_categories', 'id > ?', [$after],
            'id ASC', 'id,parent,name,visible', 0, self::SCAN_LIMIT + 1);
        try {
            foreach ($records as $category) {
                if (++$scanned > self::SCAN_LIMIT) {
                    throw new \RuntimeException('Category scan budget exceeded');
                }
                if (!self::allowed($category, $userid)) {
                    continue;
                }
                if (count($items) === self::PAGE_SIZE) {
                    $next = $items[count($items) - 1]['id'];
                    break;
                }
                $parentid = null;
                if ((int)$category->parent > 0) {
                    $parent = $DB->get_record('course_categories', ['id' => $category->parent], 'id,parent,visible');
                    if ($parent && self::allowed($parent, $userid)) {
                        $parentid = (int)$parent->id;
                    }
                }
                $items[] = [
                    'id' => (int)$category->id,
                    'parentId' => $parentid,
                    'name' => $category->name,
                    'visible' => (bool)$category->visible,
                ];
            }
        } finally {
            $records->close();
        }
        return ['items' => $items, 'nextAfter' => $next];
    }
}
