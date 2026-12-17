<?php
namespace local_lmscontrol\academic;

defined('MOODLE_INTERNAL') || die();

use local_lmscontrol\auth\session_handles;

/** Moodle owns permission checks, mutation and transactional receipt. */
final class category_writer {
    private const TABLE = 'local_lmscontrol_catop';

    private static function context_allowed(\context $context, int $userid): bool {
        return has_capability('local/lmscontrol:accesscentral', $context, $userid, false)
            && has_capability('moodle/category:manage', $context, $userid, false);
    }

    private static function allowed(int $id, int $userid): bool {
        global $DB;
        if ($id === 0) return self::context_allowed(\context_system::instance(), $userid);
        $category = $DB->get_record('course_categories', ['id' => $id]);
        if (!$category) return false;
        $context = \context_coursecat::instance($id);
        return self::context_allowed($context, $userid)
            && ($category->visible || has_capability('moodle/category:viewhiddencategories', $context, $userid, false));
    }

    /** Moves/visibility may affect descendants and course visibility. Conservative lab policy. */
    private static function cascade_allowed(\stdClass $category, int $userid): bool {
        global $DB;
        if (!self::allowed(0, $userid)) return false;
        $like = $DB->sql_like('path', ':descendant');
        $categories = $DB->get_records_select('course_categories', "id = :root OR $like",
            ['root' => $category->id, 'descendant' => $DB->sql_like_escape($category->path . '/') . '%'],
            'id ASC', 'id', 0, 1001);
        if (count($categories) > 1000) return false;
        foreach ($categories as $child) {
            if (!self::allowed((int)$child->id, $userid)) return false;
        }
        [$in, $params] = $DB->get_in_or_equal(array_keys($categories));
        $courses = $DB->get_records_select('course', "category $in", $params, 'id ASC', 'id', 0, 1001);
        if (count($courses) > 1000) return false;
        foreach ($courses as $course) {
            $context = \context_course::instance($course->id);
            if (!has_capability('moodle/course:update', $context, $userid, false)
                    || !has_capability('moodle/course:visibility', $context, $userid, false)) return false;
        }
        return true;
    }

    private static function snapshot(?\stdClass $row): ?string {
        return $row === null ? null : json_encode([
            'id' => (int)$row->id, 'parentId' => (int)$row->parent,
            'name' => $row->name, 'visible' => (bool)$row->visible,
        ], JSON_THROW_ON_ERROR);
    }

    private static function result(\stdClass $row): array {
        return ['operationId' => $row->operationkey, 'status' => $row->status,
            'categoryId' => $row->categoryid === null ? null : (int)$row->categoryid];
    }

    public static function status(string $handle, string $key): ?array {
        global $DB;
        $actor = session_handles::validate($handle);
        if (!$actor) return null;
        $row = $DB->get_record(self::TABLE, ['operationkey' => $key, 'userid' => $actor['userid']]);
        return $row ? self::result($row) : ['operationId' => $key, 'status' => 'UNKNOWN', 'categoryId' => null];
    }

    /** Never retry an uncertain write. Receipt and Moodle mutation share a DB transaction. */
    public static function execute(string $handle, array $command): ?array {
        global $DB;
        $lock = \core\lock\lock_config::get_lock_factory('local_lmscontrol_categories')->get_lock('write', 5);
        if (!$lock) throw new \RuntimeException('Category write busy');
        try {
            $actor = session_handles::validate($handle);
            if (!$actor) return null;
            $userid = $actor['userid'];
            $key = $command['operationId'];
            $hash = hash('sha256', json_encode($command, JSON_THROW_ON_ERROR));
            $prior = $DB->get_record(self::TABLE, ['operationkey' => $key]);
            if ($prior) {
                if ((int)$prior->userid !== $userid || !hash_equals($prior->commandhash, $hash)) return null;
                return self::result($prior);
            }
            $action = $command['action'];
            $id = $command['categoryId'] ?? 0;
            $parent = $command['parentId'] ?? 0;
            $before = $id ? $DB->get_record('course_categories', ['id' => $id]) : null;
            $allowed = $action === 'CREATE' ? self::allowed($parent, $userid)
                : ($before && self::allowed($id, $userid));
            if ($allowed && ($action === 'MOVE' || $action === 'VISIBILITY')) {
                $allowed = self::cascade_allowed($before, $userid);
            }
            if ($allowed && $action === 'MOVE') {
                $destination = $parent ? $DB->get_record('course_categories', ['id' => $parent]) : null;
                $allowed = self::allowed((int)$before->parent, $userid) && self::allowed($parent, $userid)
                    && $parent !== $id && (!$destination || !str_starts_with($destination->path, $before->path . '/'));
            }
            if ($allowed && $action === 'VISIBILITY' && $command['visible'] && $before->parent) {
                $allowed = (bool)$DB->get_field('course_categories', 'visible', ['id' => $before->parent]);
            }
            $receipt = (object)['operationkey' => $key, 'userid' => $userid, 'commandhash' => $hash,
                'action' => $action, 'status' => 'REJECTED', 'categoryid' => null, 'beforedata' => null,
                'afterdata' => null, 'timecreated' => time()];
            if (!$allowed) {
                $DB->insert_record(self::TABLE, $receipt);
                return self::result($receipt);
            }
            // No administrator impersonation: Moodle events are attributed to the actual actor.
            \core\session\manager::set_user($DB->get_record('user', ['id' => $userid], '*', MUST_EXIST));
            if (session_handles::validate($handle) !== $actor) return null;
            $transaction = $DB->start_delegated_transaction();
            try {
                if ($action === 'CREATE') {
                    $created = \core_course_category::create((object)['name' => $command['name'], 'parent' => $parent]);
                    $id = (int)$created->id;
                } else {
                    $category = \core_course_category::get($id, MUST_EXIST, true);
                    $data = match ($action) {
                        'RENAME' => ['name' => $command['name']],
                        'MOVE' => ['parent' => $parent],
                        'VISIBILITY' => ['visible' => (int)$command['visible']],
                    };
                    $category->update((object)$data);
                }
                $after = $DB->get_record('course_categories', ['id' => $id], '*', MUST_EXIST);
                $receipt->status = 'SUCCEEDED';
                $receipt->categoryid = $id;
                $receipt->beforedata = self::snapshot($before ?: null);
                $receipt->afterdata = self::snapshot($after);
                $DB->insert_record(self::TABLE, $receipt);
                $transaction->allow_commit();
                return self::result($receipt);
            } catch (\Exception $error) {
                $transaction->rollback($error);
                throw $error;
            }
        } finally {
            $lock->release();
        }
    }
}
