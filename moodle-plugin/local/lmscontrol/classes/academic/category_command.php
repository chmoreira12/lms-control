<?php
namespace local_lmscontrol\academic;

defined('MOODLE_INTERNAL') || die();

/** Fixed, versioned command shape. No arbitrary Moodle fields. */
final class category_command {
    public static function parse(string $json): ?array {
        if (strlen($json) > 2048) return null;
        $data = json_decode($json, true);
        if (!is_array($data) || !isset($data['operationId'], $data['action'])
                || !is_string($data['operationId']) || !self::uuid($data['operationId'])) return null;
        $action = $data['action'];
        if (!is_string($action)) return null;
        $keys = match ($action) {
            'CREATE' => ['operationId', 'action', 'parentId', 'name'],
            'RENAME' => ['operationId', 'action', 'categoryId', 'name'],
            'MOVE' => ['operationId', 'action', 'categoryId', 'parentId'],
            'VISIBILITY' => ['operationId', 'action', 'categoryId', 'visible'],
            default => [],
        };
        if (!$keys || count($data) !== count($keys) || array_diff($keys, array_keys($data))) return null;
        foreach (['categoryId', 'parentId'] as $key) {
            if (array_key_exists($key, $data) && (!is_int($data[$key]) || $data[$key] < ($key === 'parentId' ? 0 : 1)
                    || $data[$key] > 9999999999)) return null;
        }
        if (array_key_exists('name', $data) && (!is_string($data['name']) || trim($data['name']) !== $data['name']
                || $data['name'] === '' || \core_text::strlen($data['name']) > 100
                || preg_match('/[<>\x00-\x1f\x7f]/u', $data['name']))) return null;
        if (array_key_exists('visible', $data) && !is_bool($data['visible'])) return null;
        $ordered = [];
        foreach ($keys as $key) $ordered[$key] = $data[$key];
        return $ordered;
    }

    public static function uuid(string $value): bool {
        return (bool)preg_match('/\A[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\z/', $value);
    }
}
