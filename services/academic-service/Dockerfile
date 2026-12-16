FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21.0.13.1_2-jre-jammy AS runtime-base
# Retry transient package mirror synchronization errors without bypassing integrity checks.
RUN set -eu; \
    attempt=1; \
    until apt-get -o Acquire::Retries=3 -o APT::Update::Error-Mode=any update \
        && apt-get -o Acquire::Retries=3 install -y --no-install-recommends curl; do \
        if [ "$attempt" -ge 3 ]; then exit 1; fi; \
        rm -rf /var/lib/apt/lists/*; \
        sleep "$((attempt * 10))"; \
        attempt=$((attempt + 1)); \
    done; \
    rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 app \
    && useradd --uid 10001 --gid 10001 --no-create-home --shell /usr/sbin/nologin app
WORKDIR /app
USER 10001:10001
ENV SERVER_ADDRESS=0.0.0.0 SERVER_PORT=18081
EXPOSE 18081
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=12 \
    CMD curl -fsS --max-time 4 http://127.0.0.1:18081/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-jar", "/app/application.jar"]

# CI packages the exact JAR produced by Maven verify; no Maven network calls here.
FROM runtime-base AS verified
COPY --from=verified_jar /application.jar /app/application.jar

# Default target preserves independent source builds for local development.
FROM runtime-base AS local
COPY --from=build /build/target/academic-service-0.1.0-SNAPSHOT.jar /app/application.jar
