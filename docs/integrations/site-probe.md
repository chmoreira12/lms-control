# Academic Service — initial Moodle site probe

## Scope
Read-only server-to-server integration with core_webservice_get_site_info. The local CLI provisions one non-admin account, one REST capability, one authorized user and one allowlisted function. Reprovisioning revokes previous tokens for this service/account; new token expires in an hour. A separate technical probe is not a manager login. It cannot authorize real academic operations.

Reference Moodle 4.5: https://docs.moodle.org/405/en/How_to_enable_web_services_for_an_external_system ; https://phpdoc.moodledev.io/4.5/d8/d83/classcore__external_1_1util.html.

## Code and study sequence
- infrastructure/moodle/provision-site-probe.php: Moodle-side web service registration, scoped role and token.
- MoodleClient: Spring RestClient + JDK request factory, form POST, fixed function, explicit timeouts, no redirect, minimal Jackson response mapping.
- MoodleIntegrationException: classified sanitized authorization, upstream rejection, HTTP, transport and malformed-response failures. No raw response or token in exception messages.
- MoodleClientConfiguration: opt-in bean via configuration, off by default. No public HTTP controller. Integration health is not a readiness requirement yet.
- MoodleClientTest: isolated local HTTP server contract tests, redirects, timeouts, malformed data and token placement.
- MoodleLiveIntegrationTest: opt-in actual Moodle site metadata, invalid-token rejection and allowlist verification. CI runs from host and container network.

## Local execution
Follow the local infrastructure guide to install Moodle once. Rebuild its container to include the provisioner if upgrading an existing lab. From repository root:

```sh
docker compose up -d --build moodle
# Requires existing, installed disposable LMSLAB database.
# Do not enable shell tracing or print the token.
export MOODLE_SITE_PROBE_TOKEN="$(docker compose exec -T -u www-data moodle php /opt/lms/provision-site-probe.php)"
export MOODLE_BASE_URL=http://localhost:18080
export MOODLE_LIVE_TEST=true
cd services/academic-service
mvn -B -ntp -Dtest=MoodleClientTest,MoodleLiveIntegrationTest test
unset MOODLE_SITE_PROBE_TOKEN MOODLE_LIVE_TEST MOODLE_BASE_URL
```

The normal Maven verify skips the live test when MOODLE_LIVE_TEST is not true. The explicit live CI sets it and obtains a fresh token from its disposable Moodle. For future service wiring, set MOODLE_INTEGRATION_ENABLED=true, MOODLE_BASE_URL (http://moodle inside Compose or http://localhost:18080 on host), MOODLE_SITE_PROBE_TOKEN, optionally MOODLE_CONNECT_TIMEOUT and MOODLE_READ_TIMEOUT. Do not put tokens in .env.example, logs, command arguments or Git. The app Compose overlay has not yet enabled this integration; only the opt-in live test exercises the real adapter.

## Validation
Academic foundation passed Backend CI 49820703017. Moodle Integration CI run 49821817701 was queued at checkpoint; neither live call nor updated Java tests are confirmed yet. The current implementation uses a local HTTP test server instead of adding WireMock for this small contract. Verify the workflow, correct failures if necessary and record evidence before marking integration accepted.

## Next
After green CI, design the actor-scoped session/capability mechanism before exposing academic functions. Add secure API problem details/OpenAPI and compatible Gateway/Identity Service foundation incrementally. No production endpoint or credentials.
