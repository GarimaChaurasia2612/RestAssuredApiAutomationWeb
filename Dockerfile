# =============================================================================
# Multi-stage Dockerfile for the API Automation Framework
# =============================================================================
# Stage 1: Build / Dependency Cache
# Stage 2: Test Runner (slim image)
# =============================================================================

# ─── Stage 1: Dependency pre-fetch ───────────────────────────────────────────
FROM maven:3.9.7-eclipse-temurin-17 AS deps
WORKDIR /build

# Copy only pom.xml first so this layer is cached when source changes
COPY pom.xml .
RUN mvn dependency:go-offline -B -q

# ─── Stage 2: Test Runner ────────────────────────────────────────────────────
FROM maven:3.9.7-eclipse-temurin-17 AS test-runner
WORKDIR /app

# Reuse downloaded dependencies from the deps stage
COPY --from=deps /root/.m2 /root/.m2

# Copy full source
COPY . .

# Default env (override at runtime via -e / --env-file)
ENV env=local
ENV browser=chrome
ENV headless=true

# Healthcheck placeholder
HEALTHCHECK NONE

# Default command: run smoke tests.
# Override CMD in docker-compose or via `docker run ... mvn test -P regression`
CMD ["mvn", "test", "-P", "smoke", "-Denv=${env}", "-B", "--no-transfer-progress"]
