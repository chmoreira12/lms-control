#!/usr/bin/env bash
# Disposable lab only. Existing Moodle must already be installed and seeded.
set -euo pipefail
set -a
. ./.env
set +a
for service in academic-service identity-service api-gateway; do
  mvn -B -ntp -f "services/$service/pom.xml" -DskipTests package
  context="$(mktemp -d)"
  cp "services/$service/target/$service-0.1.0-SNAPSHOT.jar" "$context/application.jar"
  docker build --target verified --build-context "verified_jar=$context" -t "lms-$service:ci" "services/$service"
  rm -rf "$context"
done
docker compose -f compose.yaml -f compose.apps.yaml -f compose.ci.yaml -f compose.auth.yaml config --quiet
docker compose -f compose.yaml -f compose.apps.yaml -f compose.ci.yaml -f compose.auth.yaml up -d --no-build --wait --wait-timeout 240 api-gateway
python3 tests/containers/moodle_gateway_flow.py
if [[ "${LMS_CATEGORY_READ_ENABLED:-false}" == true ]]; then
  docker compose exec -T moodle sh -c 'test "$LMS_CATEGORY_READ_ENABLED" = true'
  python3 tests/containers/moodle_categories_flow.py
  python3 tests/containers/moodle_categories_extended.py
fi

if [[ "${LMS_UI_TEST:-false}" == true ]]; then
  test "${LMS_CATEGORY_READ_ENABLED:-false}" = true
  docker compose -f compose.yaml -f compose.apps.yaml -f compose.ci.yaml -f compose.auth.yaml -f compose.ui.yaml config --quiet
  docker compose -f compose.yaml -f compose.apps.yaml -f compose.ci.yaml -f compose.auth.yaml -f compose.ui.yaml build frontend
  docker compose -f compose.yaml -f compose.apps.yaml -f compose.ci.yaml -f compose.auth.yaml -f compose.ui.yaml up -d --no-build --wait --wait-timeout 240 api-gateway
  python3 tests/containers/moodle_frontend_flow.py
fi

if [[ "${LMS_CATEGORY_WRITE_ENABLED:-false}" == true ]]; then
  test "${LMS_UI_TEST:-false}" = true
  docker compose exec -T moodle sh -c 'test "$LMS_CATEGORY_WRITE_ENABLED" = true'
  # UI is now active. The HTTP authorize helper only inspects callback response, so it remains valid.
  python3 tests/containers/moodle_category_writes.py
  python3 tests/containers/moodle_category_write_ui.py
fi
