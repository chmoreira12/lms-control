# Local infrastructure — phase 02

## Versions and scope
Moodle v4.5.17 (LTS, security-only support through 4 October 2027), upstream source tag, MoodleHQ PHP Apache 8.3 minor tag and PostgreSQL 17.6. Moodle 4.5 supports PHP 8.3 and PostgreSQL >=13, and requires max_input_vars >=5000. The Moodle selection is for this disposable lab, not a claim about an institutional target. PHP image tag is not immutable; pin a verified digest before reproducible release builds. PostgreSQL and Kafka baseline follow Payment Engine. No production security validation yet.

References: https://moodledev.io/general/releases ; https://moodledev.io/general/releases/4.5 ; https://github.com/moodle/moodle/releases/tag/v4.5.17 ; https://hub.docker.com/r/moodlehq/moodle-php-apache

## Setup
Docker Engine, Compose v2.17+ with BuildKit named additional build contexts, Python 3 for smoke tests. Copy the environment template, set all seven unique nonempty passwords (admin and fixture must meet Moodle password policy). Use shell-safe values if sourcing .env. Never commit .env or use real data. These commands are for an isolated disposable local lab.

```sh
cp .env.example .env
# Edit .env and set all passwords.
chmod 600 .env
docker compose config --quiet
docker compose up -d --wait --wait-timeout 240 identity-db academic-db batch-db audit-db moodle-db kafka
docker compose run --rm --no-deps kafka-init
docker compose up -d --build moodle
# Install once, against a fresh empty Moodle DB:
docker compose exec -T -u www-data moodle sh /opt/lms/install.sh
docker compose exec -T -u www-data moodle php /opt/lms/seed.php
docker compose exec -T -u www-data moodle php /opt/lms/seed.php --verify
```

Open http://moodle.test:18080. Before running or accessing Moodle on the host, add `127.0.0.1 moodle.test` to the host's hosts file (`/etc/hosts` on Linux/macOS; administrator-editable `C:\Windows\System32\drivers\etc\hosts` on Windows). On Linux, if the entry is not already present, use `echo '127.0.0.1 moodle.test' | sudo tee -a /etc/hosts`. Admin username admin (password from MOODLE_ADMIN_PASSWORD); fixture accounts use MOODLE_FIXTURE_PASSWORD: lab_manager_001 (system), lab_manager_002 (category 1), lab_manager_003 (category 2), lab_teacher_001 through 010, lab_student_001 through 100. Real Moodle login, not a mocked frontend. Installation is deliberately explicit; do not rerun install_database on an existing DB. No automatic REST service setup or cron yet. The canonical URL is http://moodle.test:18080, shared by the host and containers. Apache listens on 18080 in the Moodle container; Compose publishes it only on 127.0.0.1 and provides the moodle.test alias on the default network. The private Moodle database network remains unchanged. Do not use localhost:18080 or moodle:80 for Moodle requests. Existing disposable labs must rebuild/recreate Moodle (`docker compose up -d --build moodle`) and run `docker compose exec -T -u www-data moodle php admin/cli/upgrade.php --non-interactive` to register the new local plugin/capability; do not reinstall or delete the database. Fresh install registers the plugin automatically.

## Fixture data
The CLI-only seed is guarded to the local configuration/site. It uses Moodle APIs for writes and Moodle's internal DML to look up/verify records, never external SQL. Creates 5 root categories, 10 subcategories, 20 courses, 100 students, 10 teachers, 3 managers and 300 student plus 20 teacher enrollments. Includes scheduled, ongoing, ended and hidden/open-ended courses based on first seed time; no fixed institutional dates. System/category manager assignments are not necessarily course enrollments. Existing matching users/courses are reused, not overwritten; rerun only on disposable lab. Verification tests expected identities and enrollment roles/counts, not a complete institutional permissions model.

## Endpoints
| Component | Host | Internal |
|---|---|---|
| Moodle | moodle.test:18080 (hosts entry) | moodle.test:18080 (Docker DNS alias) |
| Moodle DB | not published | moodle-db:5432 (private network) |
| Identity DB | 127.0.0.1:15433 | identity-db:5432 |
| Academic DB | 127.0.0.1:15434 | academic-db:5432 |
| Batch DB | 127.0.0.1:15435 | batch-db:5432 |
| Audit DB | 127.0.0.1:15436 | audit-db:5432 |
| Kafka | localhost:19092 | kafka:29092 |

Moodle DB is isolated on an internal network; service DBs use different credentials and volumes. Service network isolation will be refined when Java services are added. All host ports are loopback only. Kafka PLAINTEXT, single broker and replication factor 1 are local-only; DLT provisioning does not implement retry.

## Smoke validation
```sh
docker compose ps -a
# Rerun to exercise fixture reuse.
docker compose exec -T -u www-data moodle php /opt/lms/seed.php
docker compose exec -T -u www-data moodle php /opt/lms/seed.php --verify
# With shell-safe .env values:
set -a
. ./.env
set +a
python3 tests/containers/smoke.py
```

GitHub Actions Infrastructure CI creates disposable passwords, validates Compose/script syntax, starts databases/Kafka, provisions topics, builds Moodle, runs installer, seeds twice, checks fixtures, verifies six Kafka topics and logs in as system manager, category manager and student. Run manually from Actions if no push run is triggered. It cleans up the disposable volumes. Acceptance evidence: [Infrastructure CI run 49819231080](https://github.com/chmoreira12/lms-control/actions/runs/49819231080) completed successfully at commit c0f909b915c522362e0b0fb7c7600fc51f3099c9; all lab-smoke steps passed, including Moodle install, repeated seeding, fixture verification and authenticated sessions. Docker/Podman unavailable in authoring environment; CI provided runtime evidence. The changed canonical-origin configuration passed [Infrastructure CI run 49823434854](https://github.com/chmoreira12/lms-control/actions/runs/49823434854).

Stop: `docker compose down`. To intentionally reset ONLY disposable local data, `docker compose down -v` destroys all lab volumes.

## Application services
The optional Compose overlay starts Academic Service, Identity Service and API Gateway with their owned databases. See [identity and gateway guide](identity-gateway.md); application-network CI passed (49869267301). Host ports 18081, 18082 and 18083 are loopback-only development bindings.

## Session eligibility validation
The new local_lmscontrol plugin is copied by the named BuildKit context. Infrastructure CI now runs `python3 tests/containers/moodle_eligibility.py` with the disposable fixture password exported, after seed and regular login checks. See [session bridge guide](../security/moodle-session-bridge.md). Plugin and build-context regression CI passed (49871586441/49871586408). Optional lab grant endpoints require LMS_BRIDGE_SECRET in ignored .env (64 lowercase hex characters generated randomly); leave empty to disable. Run admin/cli/upgrade.php after rebuilding an existing lab to install current plugin schema version 2026121602 (grants and handles). See [one-time grant guide](../security/moodle-grants.md). Grant CI passed. New live handle revalidation CI pending; see docs/security/session-revalidation.md.

## Study by commit
Database per Service and environment isolation; KRaft and topic provisioning; Moodle CLI and runtime configuration; Moodle category/course/user/enrollment APIs, scoped roles and fixture reuse; container-level CI and HTTP session smoke tests. See milestone history for commit references.
