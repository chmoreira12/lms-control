# Moodle integration contract discovery

The following are candidate Moodle external functions, not a verified target-instance contract. Confirm availability, parameters, permissions and response shapes against the selected local version and later the authorized target's Web services API documentation.

| Operation | Candidate function |
|---|---|
| Site identity | core_webservice_get_site_info |
| Search/create/update users | core_user_get_users / core_user_create_users / core_user_update_users |
| Manual enroll | enrol_manual_enrol_users |
| Participants | core_enrol_get_enrolled_users |
| List/search courses | core_course_get_courses / core_course_search_courses |
| Create/update/duplicate courses | core_course_create_courses / core_course_update_courses / core_course_duplicate_course |
| Categories | core_course_get_categories / core_course_create_categories / core_course_update_categories |

Do not assume role IDs, custom fields, enrollment methods, pagination or inherited-role semantics are universal. Resolve identifiers from Moodle and validate assignable roles. Course duplication and participant counts require live tests. Implement custom external functions only for verified gaps, with context and capability checks.

Transport: server-to-server HTTPS in deployed environments; never log credentials, request bodies containing passwords, or sensitive response payloads. Prefer secrets in protected configuration. Treat timeout after mutation as unknown outcome; reconcile instead of blindly retrying.

References:
- https://moodledev.io/docs/5.2/apis/subsystems/external
- https://moodledev.io/docs/5.3/apis/subsystems/external/writing-a-service
- https://docs.moodle.org/502/en/admin/setting/coursesettings

Documentation versions are reference examples, not the selected runtime version.

## Implemented initial slice
A dedicated, non-admin lab account and restricted external service expose only core_webservice_get_site_info. The one-hour token is used exclusively in a server-side POST form. Spring RestClient maps only site name and URL, rejects redirects, distinguishes Moodle exception objects even on HTTP 200 and returns sanitized errors. No administrative endpoint, production credentials or actor delegation has been implemented. See [site probe guide](site-probe.md) for execution and validation status. Moodle 4.5 reference: https://docs.moodle.org/405/en/How_to_enable_web_services_for_an_external_system and https://phpdoc.moodledev.io/4.5/d8/d83/classcore__external_1_1util.html.
