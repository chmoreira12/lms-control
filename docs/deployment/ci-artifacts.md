# CI artifact promotion — build once, test the same image

## Motivation
Infrastructure CI 49933049610 and Moodle Integration CI 49933049418 passed on 26d7c0a; IdentityBrowserLiveTest ran 1 test and IdentityMoodleLiveTest ran 2 tests, zero failures/errors/skips. Backend CI 49932965313 passed on 46b05c4; subsequent 49933049338 failed only during Academic Docker build because Maven Central returned HTTP 429 resolving the parent POM. All Maven tests passed, integrated application-network job skipped.
Repeated Maven builds inside Docker and again in Compose make CI vulnerable to Maven Central throttling and do not guarantee the same packaged binary is tested at every stage.

## Design
- Each matrix job executes Maven clean verify once and retains the normal JaCoCo report.
- Stage verified in each existing service Dockerfile copies the verified JAR from a narrow named BuildKit context containing only application.jar. Shared runtime-base preserves the JRE, non-root user, healthcheck, APT retry and entrypoint. The default last stage local still builds from source for independent local Compose workflows.
- Compare JAR bytes from the newly built image to the verified Maven JAR using docker create/cp and cmp. No second Maven download or compilation in CI packaging.
- Export each tagged image with docker save/gzip, upload a per-service artifact (3 days, no registry publication).
- Application-network job downloads and loads the exact image artifacts, then starts Compose with compose.ci.yaml and --no-build. CI overlay uses fixed local image tags and pull_policy never for application services. Database images remain regular Compose dependencies.
- All prior readiness and denied-route checks remain. No security check removed; no new production deployment or registry publishing. GitHub artifact storage and transfer increase; retention is deliberately short. Local source build still needs Maven/network; verify the default stage separately if needed.

## Validation
New [Backend CI](https://github.com/chmoreira12/lms-control/actions/runs/49934613352) completed successfully: all three matrix jobs, exact JAR comparison, image export/upload and network job download/load/Compose smoke passed. The Maven 429 workaround is accepted. Browser engine testing uses a separate live workflow. Reference: https://docs.docker.com/build/concepts/context/ and https://docs.docker.com/reference/dockerfile/ (named build contexts).
