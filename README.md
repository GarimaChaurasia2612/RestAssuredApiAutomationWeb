# Enterprise API Automation Framework – Production Grade

[![Smoke Tests](https://github.com/garimachaurasia26/RestAssuredApiAutomationWeb/actions/workflows/smoke-tests.yml/badge.svg)](https://github.com/garimachaurasia26/RestAssuredApiAutomationWeb/actions/workflows/smoke-tests.yml)
[![Nightly Regression](https://github.com/garimachaurasia26/RestAssuredApiAutomationWeb/actions/workflows/nightly-regression.yml/badge.svg)](https://github.com/garimachaurasia26/RestAssuredApiAutomationWeb/actions/workflows/nightly-regression.yml)

A **production-ready, enterprise-grade API automation framework** built in Java. Supports **REST**, **GraphQL**, and **gRPC** testing with a unified architecture, full CI/CD pipeline, Allure reporting with history, Docker support, load testing, database validation, dynamic test data, web (browser) testing, OWASP security scanning, and test management integration.

---

## Table of Contents

1. [What's New – Production Enhancements](#1-whats-new--production-enhancements)
2. [Framework Architecture](#2-framework-architecture)
3. [Full Directory Structure](#3-full-directory-structure)
4. [Technology Stack](#4-technology-stack)
5. [Prerequisites & Installation](#5-prerequisites--installation)
6. [Environment Setup & Secrets](#6-environment-setup--secrets)
7. [How to Run Tests](#7-how-to-run-tests)
8. [CI/CD Pipelines](#8-cicd-pipelines)
9. [Environment Promotion Pipeline](#9-environment-promotion-pipeline)
10. [Allure Reporting](#10-allure-reporting)
11. [Docker & Containerization](#11-docker--containerization)
12. [Load & Performance Testing (k6)](#12-load--performance-testing-k6)
13. [Database Validation](#13-database-validation)
14. [Dynamic Test Data with Faker](#14-dynamic-test-data-with-faker)
15. [Web / Browser Testing (Selenium)](#15-web--browser-testing-selenium)
16. [Test Retry & Flakiness Tracking](#16-test-retry--flakiness-tracking)
17. [Test Management Integration](#17-test-management-integration)
18. [Test Coverage (JaCoCo)](#18-test-coverage-jacoco)
19. [Security Scanning (OWASP)](#19-security-scanning-owasp)
20. [Notifications (Slack)](#20-notifications-slack)
21. [Protocol Guides](#21-protocol-guides)
22. [Authentication Strategies](#22-authentication-strategies)
23. [Adding New APIs](#23-adding-new-apis)
24. [Best Practices & Conventions](#24-best-practices--conventions)
25. [Troubleshooting](#25-troubleshooting)
26. [Quick Reference Commands](#26-quick-reference-commands)

---

## 1. What's New – Production Enhancements

The following 15 production-grade capabilities have been added on top of the original framework:

| # | Enhancement | Files Added / Modified |
|---|-------------|----------------------|
| 1 | **CI/CD Pipelines** (GitHub Actions) | `.github/workflows/smoke-tests.yml`, `nightly-regression.yml`, `release-tests.yml` |
| 2 | **Secrets Management** (env-var resolution) | `ConfigManager.java`, all `config/*.yaml`, `.env.example` |
| 3 | **Allure Report History & Hosting** | All CI workflows (history cache + artifact upload) |
| 4 | **Slack Notifications** | All CI workflows (`slackapi/slack-github-action`) |
| 5 | **Docker & docker-compose** | `Dockerfile`, `docker-compose.yml` |
| 6 | **OWASP Security Scanning + Dependabot** | `pom.xml`, `.github/dependabot.yml`, `dependency-check-suppressions.xml` |
| 7 | **Test Retry & Flakiness Tracking** | `RetryAnalyzer.java`, `RetryAnalyzerListener.java`, all TestNG XMLs |
| 8 | **Database Validation** | `DBUtil.java`, H2 dependency in `pom.xml` |
| 9 | **Dynamic Test Data (Faker)** | `TestDataFactory.java`, javafaker dependency |
| 10 | **Load / Performance Testing (k6)** | `k6/load-test.js`, `k6/spike-test.js`, `performance` Maven profile |
| 11 | **Test Management Integration** | `TestManagementListener.java`, `@TmsLink` on all `UserApiTest` methods |
| 12 | **Artifact Archiving** | All CI workflows (Allure results, HTML reports, logs with retention) |
| 13 | **Web / Browser Testing (Selenium)** | `WebDriverFactory.java`, `BasePage.java`, `WebBaseTest.java` |
| 14 | **Test Coverage (JaCoCo)** | `pom.xml` JaCoCo plugin; coverage report uploaded in nightly CI |
| 15 | **Environment Promotion Pipeline** | `.github/workflows/promote-environments.yml` |

---

## 2. Framework Architecture

### Layered Architecture

```
+--------------------------------------------------------------------+
|                          TEST LAYER                                |
|  UserApiTest  GraphQLApiTest  GrpcApiTest  MockApiTest             |
|  ContractValidationTest  WebBaseTest (Selenium browser tests)      |
+--------------------------------------------------------------------+
|                       SERVICE LAYER                                |
|  UserService  ProductService  (business-level wrappers)            |
+--------------------------------------------------------------------+
|                       CLIENT LAYER                                 |
|  RestClient  GraphQLClient  GrpcClient                             |
+--------------------------------------------------------------------+
|                      CROSS-CUTTING CONCERNS                        |
|  ConfigManager  AuthStrategy  Interceptors  RetryExecutor          |
|  DBUtil  TestDataFactory  AssertionUtil  SchemaValidator            |
|  ContractValidator  JsonUtil  CsvDataReader                        |
+--------------------------------------------------------------------+
                              |
              +---------------+---------------+
              v               v               v
          REST API       GraphQL API       gRPC API
```

### Design Patterns

| Pattern | Location | Purpose |
|---------|----------|---------|
| **Builder** | `RestClient`, `RestRequest`, `GraphQLQueryBuilder`, `RetryConfig`, `TestDataFactory` | Fluent, readable object construction |
| **Factory** | `ClientFactory`, `GrpcClientFactory`, `WebDriverFactory` | Centralised creation with defaults |
| **Singleton** | `ConfigManager` | Thread-safe shared config |
| **Strategy** | `AuthStrategy` and all implementations | Swappable auth per environment |
| **Template Method** | `BaseTest`, `WebBaseTest`, `BaseService` | Setup/teardown lifecycle |
| **Interceptor/Filter** | `LoggingInterceptor`, `AuthInterceptor` | Pluggable HTTP cross-cutting |

### End-to-End Call Flow

```
Test Method
    |
    v  calls
Service Layer   (UserService.getUserById("1"))
    |  builds typed request
    v
Client Layer    (RestClient.get("/users/{id}"))
    |  applies: auth strategy > interceptors > logging
    v
HTTP Request    (Rest Assured sends GET /users/1)
    |
    v
API / WireMock Stub / Docker Container
    |
    v
ApiResponse     (statusCode, body, headers, responseTimeMs)
    |
    v
Assertions      (AssertionUtil / SchemaValidator / ContractValidator)
    |
    v
Allure Report   (request, response, schema results auto-attached)
    |
    v
TestManagementListener  -->  TestRail / Jira Xray PASS/FAIL update
```

---

## 3. Full Directory Structure

```
RestAssuredApiAutomationWeb/
|-- .github/
|   |-- dependabot.yml                   (weekly auto-update PRs)
|   +-- workflows/
|       |-- smoke-tests.yml              (PR gate: every push/PR)
|       |-- nightly-regression.yml       (02:00 UTC daily)
|       |-- release-tests.yml            (on every GitHub Release tag)
|       +-- promote-environments.yml     (dev -> staging -> production)
|
|-- k6/
|   |-- load-test.js                     (50 VU ramp-up, 2 min hold)
|   +-- spike-test.js                    (200 VU burst spike test)
|
|-- src/
|   |-- main/java/com/framework/
|   |   |-- auth/
|   |   |   |-- AuthStrategy.java        (interface)
|   |   |   |-- BasicAuthStrategy.java
|   |   |   |-- BearerTokenAuth.java
|   |   |   |-- ApiKeyAuth.java
|   |   |   |-- OAuth2Auth.java          (token cache + auto-refresh)
|   |   |   +-- AuthException.java
|   |   |-- client/
|   |   |   |-- rest/
|   |   |   |   |-- RestClient.java      (Builder pattern)
|   |   |   |   +-- RestRequest.java
|   |   |   |-- graphql/
|   |   |   |   |-- GraphQLClient.java
|   |   |   |   |-- GraphQLQueryBuilder.java
|   |   |   |   +-- GraphQLRequest.java
|   |   |   |-- grpc/
|   |   |   |   |-- GrpcClient.java
|   |   |   |   +-- GrpcClientFactory.java
|   |   |   |-- ApiResponse.java         (status, body, headers, timing)
|   |   |   |-- ClientFactory.java       (creates clients with defaults)
|   |   |   +-- ProtocolClient.java
|   |   |-- config/
|   |   |   |-- ConfigManager.java       (Singleton, env-var secret resolution)
|   |   |   +-- EnvironmentConfig.java   (typed YAML model)
|   |   |-- interceptor/
|   |   |   |-- LoggingInterceptor.java
|   |   |   |-- AuthInterceptor.java
|   |   |   +-- RequestModifierInterceptor.java
|   |   |-- retry/
|   |   |   |-- RetryConfig.java
|   |   |   +-- RetryExecutor.java
|   |   |-- service/
|   |   |   |-- BaseService.java
|   |   |   |-- UserService.java
|   |   |   +-- ProductService.java
|   |   +-- util/
|   |       |-- AssertionUtil.java       (hard + soft assertions)
|   |       |-- ContractValidator.java   (OpenAPI validation)
|   |       |-- CsvDataReader.java
|   |       |-- DBUtil.java              [NEW] (JDBC assertions, H2/PostgreSQL)
|   |       |-- JsonUtil.java
|   |       |-- SchemaValidator.java     (JSON Schema validation)
|   |       +-- TestDataFactory.java     [NEW] (JavaFaker data generation)
|   |
|   |-- main/proto/user_service.proto    (gRPC service definition)
|   |-- main/resources/config/
|   |   |-- local.yaml
|   |   |-- dev.yaml
|   |   |-- staging.yaml
|   |   +-- production.yaml
|   |
|   +-- test/java/com/framework/
|       |-- base/
|       |   |-- BaseTest.java            (abstract; setup/teardown)
|       |   |-- RetryAnalyzer.java       [NEW] (2 retries per failing test)
|       |   +-- RetryAnalyzerListener.java [NEW] (auto-applies to all tests)
|       |-- contract/ContractValidationTest.java
|       |-- graphql/GraphQLApiTest.java
|       |-- grpc/GrpcApiTest.java
|       |-- listener/
|       |   +-- TestManagementListener.java [NEW] (TestRail/Jira Xray)
|       |-- mock/MockApiTest.java
|       |-- rest/
|       |   |-- UserApiTest.java         (has @TmsLink TC-001..TC-007)
|       |   +-- ProductApiTest.java
|       +-- web/                         [NEW] (Selenium browser tests)
|           |-- WebDriverFactory.java
|           |-- BasePage.java
|           +-- WebBaseTest.java
|
+-- test/resources/
    |-- contracts/user-api.yaml          (OpenAPI spec)
    |-- data/users.csv + users.json
    |-- schemas/user-schema.json + product-schema.json
    |-- wiremock/mappings/               (WireMock stub JSON files)
    |-- testng.xml                       (full suite)
    |-- testng-smoke.xml
    |-- testng-regression.xml
    |-- testng-integration.xml
    |-- testng-performance.xml           [NEW]
    |-- testng-web.xml                   [NEW]
    |-- allure.properties
    +-- logback-test.xml

(root)
|-- .env.example                         [NEW] (template for secrets)
|-- .gitignore                           (updated: ignores .env)
|-- dependency-check-suppressions.xml    [NEW] (OWASP false-positive list)
|-- docker-compose.yml                   [NEW]
|-- Dockerfile                           [NEW] (multi-stage)
+-- pom.xml                              (updated: JaCoCo, OWASP, Faker, Selenium, H2)
```

---

## 4. Technology Stack

| Category | Technology | Version | Purpose |
|----------|-----------|---------|---------|
| Language | Java | 17 | Core language |
| Build | Maven | 3.9+ | Dependency management, build lifecycle |
| REST Testing | Rest Assured | 5.4.0 | HTTP client and assertion DSL |
| Test Framework | TestNG | 7.9.0 | Test lifecycle, parallelism, data providers |
| Reporting | Allure | 2.26.0 | Rich HTML reports with trend charts |
| Mock Server | WireMock | 3.5.4 | HTTP stub server for isolated testing |
| gRPC | grpc-java + Protobuf | 1.75.0 + 3.25.5 | gRPC protocol testing |
| Config | SnakeYAML + Jackson | 2.2 + 2.17 | YAML environment config loading |
| Resilience | Resilience4j | 2.2.0 | Retry, circuit breaker, rate limiter |
| Assertions | AssertJ | 3.27.7 | Fluent hard/soft assertions |
| Contract Testing | Atlassian OpenAPI Validator | 2.40.0 | OpenAPI spec conformance checking |
| JSON Schema | Rest Assured JSON Schema Validator | 5.4.0 | JSON Schema Draft 7 validation |
| Logging | SLF4J + Logback | 2.0.12 + 1.5.3 | Structured logging with rolling file |
| **[NEW]** Dynamic Data | JavaFaker | 1.0.2 | Realistic random test data generation |
| **[NEW]** DB Validation | H2 | 2.2.224 | In-memory JDBC for DB assertions |
| **[NEW]** Web Testing | Selenium + WebDriverManager | 4.21.0 + 5.8.0 | Browser / UI automation |
| **[NEW]** Load Testing | k6 | latest | JavaScript load and spike testing |
| **[NEW]** Coverage | JaCoCo | 0.8.12 | Line coverage reports and CI enforcement |
| **[NEW]** Security Scan | OWASP Dependency-Check | 9.2.0 | CVE scanning of all dependencies |
| **[NEW]** CI/CD | GitHub Actions | — | Smoke, nightly, release, promotion pipelines |
| **[NEW]** Containers | Docker + docker-compose | — | Reproducible test execution environment |

---

## 5. Prerequisites & Installation

### Required Software

| Tool | Min Version | Install |
|------|------------|---------|
| Java JDK | 17 | `brew install openjdk@17` or [adoptium.net](https://adoptium.net) |
| Maven | 3.9 | `brew install maven` or [maven.apache.org](https://maven.apache.org) |
| Docker Desktop | 24 | [docker.com/products/docker-desktop](https://www.docker.com/products/docker-desktop) |
| k6 (optional) | latest | `brew install k6` or [k6.io](https://k6.io/docs/get-started/installation/) |
| Allure CLI (optional) | 2.26 | `brew install allure` |

### Clone & Build

```bash
# Clone the repository
git clone https://github.com/garimachaurasia26/RestAssuredApiAutomationWeb.git
cd RestAssuredApiAutomationWeb

# Pre-download all Maven dependencies (no network needed after this)
mvn dependency:go-offline -B

# Verify the project compiles without running tests
mvn compile -q

# Confirm versions
java -version     # should show 17.x
mvn -version      # should show 3.9.x
```

---

## 6. Environment Setup & Secrets

### How Environment Config Works

The framework loads the YAML file matching the `-Denv` property:

```
src/main/resources/config/
|-- local.yaml       default (localhost:8080)
|-- dev.yaml         development server
|-- staging.yaml     staging server
+-- production.yaml  production (smoke tests only)
```

Select environment:

```bash
mvn test -Denv=staging     # loads staging.yaml
mvn test -Denv=dev         # loads dev.yaml
mvn test                   # defaults to local.yaml
```

### Secret Resolution Priority

`ConfigManager.java` applies the following **priority** for each secret field:

```
1st priority: Environment variable  (e.g., export API_CLIENT_SECRET=xyz)
2nd priority: Value in YAML file    (should be a placeholder, never a real secret)
```

YAML files contain only `CHANGE_ME` placeholders for secrets — real values come from environment variables.

### Environment Variables Reference

| Variable | Description | Required? |
|----------|-------------|-----------|
| `API_CLIENT_ID` | OAuth2 client ID | Yes (auth tests) |
| `API_CLIENT_SECRET` | OAuth2 client secret | Yes (auth tests) |
| `API_KEY` | API key for header-based auth | Yes (auth tests) |
| `API_BASIC_USER` | Basic auth username | Yes (auth tests) |
| `API_BASIC_PASSWORD` | Basic auth password | Yes (auth tests) |
| `API_OAUTH2_TOKEN_URL` | OAuth2 token endpoint | Yes (OAuth2 tests) |
| `SLACK_WEBHOOK_URL` | Slack incoming webhook URL | Optional (CI only) |
| `TESTRAIL_URL` | TestRail base URL | Optional |
| `TESTRAIL_USER` | TestRail user email | Optional |
| `TESTRAIL_API_KEY` | TestRail API key | Optional |
| `TESTRAIL_PROJECT_ID` | TestRail numeric project ID | Optional |
| `DB_URL` | JDBC URL | Optional (default: H2 in-memory) |
| `DB_USERNAME` | Database username | Optional (default: `sa`) |
| `DB_PASSWORD` | Database password | Optional (default: empty) |

### Local Developer Setup

```bash
# Copy the example file
cp .env.example .env

# Fill in real values (.env is git-ignored)
nano .env

# Export to current shell (Linux/macOS)
export $(grep -v '^#' .env | xargs)

# Or use IntelliJ IDEA > Run Configuration > EnvFile plugin
```

> **Security note:** `.env` is listed in `.gitignore`. Never commit real credentials.
> Use GitHub repository secrets for CI/CD pipelines.

---

## 7. How to Run Tests

### Quick Start

```bash
# Smoke tests (fastest ~2 min)
mvn test -P smoke -Denv=local

# Regression tests
mvn test -P regression -Denv=dev

# Integration tests
mvn test -P integration -Denv=staging

# Full suite
mvn test -P all -Denv=local

# Performance baseline (validates SLA thresholds)
mvn test -P performance -Denv=staging

# Browser/web tests (headless Chrome)
mvn test -P web -Dbrowser=chrome -Dheadless=true -Denv=staging
```

### Maven Profiles Reference

| Profile | TestNG Suite | Default Env | Threads | Purpose |
|---------|-------------|-------------|---------|---------|
| `all` *(default)* | `testng.xml` | `local` | 4 | Run all test classes |
| `smoke` | `testng-smoke.xml` | *(must set)* | 2 | PR gate; fastest quality check |
| `regression` | `testng-regression.xml` | *(must set)* | 4 | Full nightly regression |
| `integration` | `testng-integration.xml` | *(must set)* | 2 | Cross-service integration |
| `performance` | `testng-performance.xml` | `staging` | 4 | Response time SLA validation |
| `web` | `testng-web.xml` | *(must set)* | 2 | Selenium browser tests |
| `skip-security-scan` | *(any)* | *(any)* | — | Skip OWASP scan (faster builds) |

### Run a Single Test or Method

```bash
# Single class
mvn test -Dtest=UserApiTest -Denv=dev

# Single method
mvn test -Dtest="UserApiTest#testGetAllUsers_returns200" -Denv=dev

# Multiple methods
mvn test -Dtest="UserApiTest#testGetAllUsers_returns200+testCreateUser_validPayload_returns201" -Denv=dev
```

### Run by TestNG Group

```bash
mvn test -Dgroups=smoke -Denv=dev
mvn test -Dgroups=regression -Denv=staging
```

### Override Thread Count

```bash
mvn test -P regression -DthreadCount=8 -Denv=staging
```

### Browser Options (Web Tests)

```bash
# Chrome headless (CI-compatible — default)
mvn test -P web -Dbrowser=chrome -Dheadless=true

# Firefox headless
mvn test -P web -Dbrowser=firefox -Dheadless=true

# Edge
mvn test -P web -Dbrowser=edge -Dheadless=true

# Visible Chrome for debugging
mvn test -P web -Dbrowser=chrome -Dheadless=false -Denv=local
```

---

## 8. CI/CD Pipelines

### Workflow Summary

```
Every PR / push to main
    |
    v
smoke-tests.yml
  - JDK 17 + Maven cache
  - mvn test -P smoke -Denv=dev
  - Allure history cache (trend charts)
  - Uploads: results artifact, HTML report artifact, logs artifact
  - Publishes test results as PR check
  - Slack alert on failure


Every night at 02:00 UTC
    |
    v
nightly-regression.yml
  - mvn test -P regression -Denv=staging
  - JaCoCo coverage report uploaded
  - Allure HTML report artifact (30-day retention)
  - Slack message on both pass and fail


On GitHub Release published
    |
    v
release-tests.yml
  Job 1: staging-full  -> mvn test -P all -Denv=staging
  Job 2: production-smoke (only if Job 1 passes)
                        -> mvn test -P smoke -Denv=production
  Both jobs: 90-day artifact retention + Slack notifications
```

### GitHub Actions Secrets Setup

Go to **GitHub repo → Settings → Secrets and variables → Actions**:

| Secret | Description |
|--------|-------------|
| `API_CLIENT_ID` | OAuth2 client ID |
| `API_CLIENT_SECRET` | OAuth2 client secret |
| `API_KEY` | API key |
| `API_BASIC_USER` | Basic auth username |
| `API_BASIC_PASSWORD` | Basic auth password |
| `STAGING_API_CLIENT_SECRET` | Staging-specific secret (optional) |
| `PROD_API_CLIENT_SECRET` | Production secret |
| `SLACK_WEBHOOK_URL` | Slack incoming webhook URL |
| `TESTRAIL_API_KEY` | TestRail API key (optional) |

### Manual Trigger via GitHub CLI

```bash
gh workflow run nightly-regression.yml -f environment=staging
gh workflow run release-tests.yml -f tag=v1.2.0
gh run list --workflow=smoke-tests.yml --limit=5
```

---

## 9. Environment Promotion Pipeline

`promote-environments.yml` implements a **3-stage gated pipeline**:

```
Trigger: workflow_dispatch  OR  after smoke tests pass on main
    |
    v
Gate 1 -- dev smoke
    mvn test -P smoke -Denv=dev
    |  FAIL --> Stop + Slack alert
    v  PASS
Gate 2 -- staging regression
    mvn test -P regression -Denv=staging
    |  FAIL --> Stop + Slack alert
    v  PASS
Gate 3 -- production smoke
    mvn test -P smoke -Denv=production
    |  FAIL --> Critical Slack alert
    v  PASS
Slack: "Promotion PASSED: dev -> staging -> production"
```

Each gate is a separate GitHub Actions job with `needs:` dependency — failures stop the chain immediately.

```bash
# Trigger full promotion pipeline
gh workflow run promote-environments.yml -f start_from=dev

# Start from staging (skip dev gate)
gh workflow run promote-environments.yml -f start_from=staging
```

---

## 10. Allure Reporting

### Generate & View Report Locally

```bash
# Step 1: Run tests
mvn test -P smoke -Denv=local -Dmaven.test.failure.ignore=true

# Step 2: Generate HTML report
mvn allure:report

# Step 3: Open report
open target/site/allure-report/index.html          # macOS
xdg-open target/site/allure-report/index.html      # Linux

# Or serve with auto-refresh (requires Allure CLI)
allure serve target/allure-results
```

### Allure Annotation Reference

```java
@Epic("User Management")             // Level 1: business domain
@Feature("REST API - Users")         // Level 2: feature area
@Story("Create User")                // Level 3: user story
@Severity(SeverityLevel.CRITICAL)    // CRITICAL / NORMAL / MINOR / TRIVIAL
@TmsLink("TC-001")                   // Test management case ID (clickable link)
@Description("One sentence goal")    // Shown in report body
```

### Report Features

| Feature | How It Works |
|---------|-------------|
| Trend charts | Allure history folder cached between CI runs via `actions/cache` |
| Request/Response | Auto-attached by `AllureRestAssured` filter on every REST call |
| Failure details | `Allure.addAttachment("Error", ...)` in `BaseTest.tearDown()` |
| Flaky test badge | Tests passing on retry marked flaky automatically by `AllureTestNg` |
| Browser screenshots | `WebBaseTest.tearDownDriver()` attaches screenshot on test failure |

### Allure Docker Server

```bash
docker compose --profile reporting up allure
# Open http://localhost:5050 — updates automatically every 5 seconds
```

---

## 11. Docker & Containerization

### Build the Image

```bash
docker build -t api-tests .
```

The `Dockerfile` uses a **multi-stage build**:
- **Stage 1 (`deps`):** Pre-fetches all Maven dependencies into a cached layer
- **Stage 2 (`test-runner`):** Copies sources into a slim image reusing the dep cache

### Run Tests in Docker

```bash
# Smoke tests (pass secrets as -e flags)
docker run --rm \
  -e env=local \
  -e API_CLIENT_SECRET=my-secret \
  -v "$(pwd)/target:/app/target" \
  api-tests

# Regression with custom environment
docker run --rm \
  -e env=staging \
  -e API_CLIENT_SECRET=my-secret \
  -v "$(pwd)/target:/app/target" \
  api-tests \
  mvn test -P regression -Denv=staging -B
```

### docker-compose (Recommended)

```bash
# Start WireMock server + run smoke tests
docker compose up --build

# Results appear in ./target/ on the host
open target/site/allure-report/index.html

# Include Allure server (port 5050)
docker compose --profile reporting up

# Run regression instead of smoke
MAVEN_PROFILE=regression docker compose up

# Stop everything
docker compose down
```

### docker-compose Services

| Service | Image | Purpose | Port |
|---------|-------|---------|------|
| `wiremock` | `wiremock/wiremock:3.5.4` | Stub server with pre-loaded mappings from `wiremock/mappings/` | 8080 |
| `tests` | Built from `Dockerfile` | Maven test runner; waits for `wiremock` healthy | — |
| `allure` | `frankescobar/allure-docker-service` | Live report server (optional profile) | 5050 |

The `tests` service has a `depends_on: condition: service_healthy` on `wiremock`, ensuring stubs are ready before any test runs.

---

## 12. Load & Performance Testing (k6)

k6 scripts live in `k6/` and run independently of Maven.

### Install k6

```bash
# macOS
brew install k6

# Ubuntu/Debian
sudo apt-get update && sudo apt-get install k6

# Windows (Chocolatey)
choco install k6

# Verify
k6 version
```

### Run Load Tests

```bash
# Ramp-up load test (30s ramp to 50 VUs, 1 min hold, 30s ramp-down)
k6 run k6/load-test.js \
    --env BASE_URL=https://staging-api.example.com \
    --env API_KEY=your-api-key

# Spike test (sudden burst to 200 VUs)
k6 run k6/spike-test.js \
    --env BASE_URL=https://staging-api.example.com

# Save results to JSON for post-analysis
k6 run k6/load-test.js \
    --env BASE_URL=https://staging-api.example.com \
    --out json=k6/results.json

# Stream to InfluxDB + Grafana dashboard
k6 run k6/load-test.js \
    --env BASE_URL=https://staging-api.example.com \
    --out influxdb=http://localhost:8086/k6
```

### SLA Thresholds (k6 fails the build if violated)

| Metric | Threshold |
|--------|-----------|
| `http_req_duration` p(95) | < 500ms |
| `get_users_duration` p(95) | < 400ms |
| `create_user_duration` p(95) | < 600ms |
| `errors` rate | < 1% |
| `http_req_failed` rate | < 1% |

### Performance Maven Profile (TestNG timing checks)

```bash
mvn test -P performance -Denv=staging
```

Runs the smoke group and asserts `AssertionUtil.assertResponseTimeBelow(response, 500)`.

---

## 13. Database Validation

`DBUtil` provides JDBC-based assertions to verify that API operations actually persist or delete data in the database.

### Configure

Set environment variables (framework defaults to H2 in-memory if unset):

```bash
export DB_URL=jdbc:postgresql://localhost:5432/mydb
export DB_USERNAME=testuser
export DB_PASSWORD=testpass
```

Or configure programmatically in a `@BeforeClass`:

```java
@BeforeClass
public void setUpDb() {
    DBUtil.configure("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1", "sa", "");
}
```

### Assertion Methods

```java
// Assert at least one matching row exists
DBUtil.assertRowExists(
    "SELECT 1 FROM users WHERE email = ?", "alice@example.com"
);

// Assert zero matching rows (e.g., after a DELETE)
DBUtil.assertRowNotExists(
    "SELECT 1 FROM users WHERE id = ?", "deleted-id"
);

// Assert exact row count
DBUtil.assertRowCount(
    "SELECT COUNT(*) FROM users WHERE role = ?", 3, "admin"
);

// Assert a specific column value in the first result row
DBUtil.assertColumnValue(
    "SELECT name FROM users WHERE email = ?",
    "name", "Alice Johnson", "alice@example.com"
);

// Raw query for complex custom assertions
List<Map<String, Object>> rows = DBUtil.query(
    "SELECT id, email, created_at FROM users WHERE role = ?", "admin"
);
assertThat(rows).hasSize(3);

// Execute DML and check affected rows
int affected = DBUtil.execute(
    "UPDATE users SET role = ? WHERE id = ?", "moderator", "123"
);
assertThat(affected).isEqualTo(1);
```

---

## 14. Dynamic Test Data with Faker

`TestDataFactory` generates realistic, randomised test data using JavaFaker.

### Generate User Data

```java
// One random user — all fields populated
Map<String, Object> user = TestDataFactory.user().build();
// {name:"Alice Johnson", email:"alice.j@gmail.com", role:"admin", phone:"...", address:"..."}

// With specific field overrides
Map<String, Object> admin = TestDataFactory.user()
    .name("Test Admin")
    .email(TestDataFactory.uniqueEmail())   // timestamp-based unique email
    .role("admin")
    .build();

// List of 10 users for bulk tests
List<Map<String, Object>> users = TestDataFactory.users(10);
```

### Generate Product Data

```java
Map<String, Object> product = TestDataFactory.product()
    .name("Premium Widget")
    .price(99.99)
    .stock(50)
    .build();
```

### Utility Methods

```java
String email   = TestDataFactory.uniqueEmail(); // safe for parallel runs
String id      = TestDataFactory.uuid();        // random UUID
int    qty     = TestDataFactory.randomInt(1, 100);
Map<String, String> addr  = TestDataFactory.address();
Map<String, String> creds = TestDataFactory.credentials();
```

### Use with TestNG DataProvider

```java
@DataProvider(name = "dynamicUsers")
public Object[][] dynamicUsers() {
    return TestDataFactory.users(5).stream()
        .map(u -> new Object[]{u})
        .toArray(Object[][]::new);
}

@Test(dataProvider = "dynamicUsers")
public void testCreateUser_dynamicData(Map<String, Object> userData) {
    CreateUserRequest req = CreateUserRequest.builder()
        .name((String) userData.get("name"))
        .email((String) userData.get("email"))
        .role((String) userData.get("role"))
        .build();
    AssertionUtil.assertStatusCode(userService.createUser(req), 201);
}
```

---

## 15. Web / Browser Testing (Selenium)

### Create a Page Object

```java
// src/test/java/com/framework/web/LoginPage.java
public class LoginPage extends BasePage {

    @FindBy(id = "username")              private WebElement usernameInput;
    @FindBy(id = "password")              private WebElement passwordInput;
    @FindBy(css = "button[type='submit']") private WebElement loginButton;

    public LoginPage(WebDriver driver) { super(driver); }

    public void login(String user, String pass) {
        type(usernameInput, user);
        type(passwordInput, pass);
        click(loginButton);
    }
}
```

### Create a Web Test

```java
@Epic("Web UI")
@Feature("Authentication")
public class LoginTest extends WebBaseTest {

    @Test(groups = "smoke")
    @Story("Login with valid credentials")
    @TmsLink("TC-WEB-001")
    public void testLogin_validCredentials_redirectsToDashboard() {
        driver.get(config.getBaseUrl() + "/login");
        LoginPage page = new LoginPage(driver);

        page.login(config.getBasicAuthUser(), config.getBasicAuthPassword());
        page.waitForUrlContains("/dashboard");

        assertThat(driver.getCurrentUrl()).contains("/dashboard");
        page.takeScreenshot("Dashboard after login");
    }
}
```

### Register in testng-web.xml

```xml
<test name="Web UI Tests">
    <classes>
        <class name="com.framework.web.LoginTest"/>
    </classes>
</test>
```

### Run Web Tests

```bash
# Chrome headless (CI-compatible, default)
mvn test -P web -Dbrowser=chrome -Dheadless=true -Denv=staging

# Firefox headless
mvn test -P web -Dbrowser=firefox -Dheadless=true

# Visible Chrome for local debugging
mvn test -P web -Dbrowser=chrome -Dheadless=false -Denv=local
```

**Automatic screenshot on failure:** `WebBaseTest.tearDownDriver()` captures and attaches a screenshot to the Allure report whenever a test fails.

---

## 16. Test Retry & Flakiness Tracking

### How It Works

`RetryAnalyzerListener` is registered in **all TestNG suite XML files**. It automatically applies `RetryAnalyzer` to every `@Test` method — no per-method annotation change needed.

```
Attempt 1 -> FAIL  ->  retry() returns true  ->  Attempt 2
Attempt 2 -> FAIL  ->  retry() returns true  ->  Attempt 3
Attempt 3 -> FAIL  ->  retry() returns false ->  Test marked FAILED
```

Default max retries: **2** (3 total attempts). Change `MAX_RETRY_COUNT` in `RetryAnalyzer.java`.

### Flaky Tests in Allure

Tests that pass on retry are marked **flaky** by `AllureTestNg`:
- A retry badge appears on the test name
- A "Retries" tab shows all attempt timings and failure messages
- Trend charts show flakiness rate over time

### Disable Retry for a Specific Test

```java
public class NoRetry implements IRetryAnalyzer {
    public boolean retry(ITestResult r) { return false; }
}

@Test(retryAnalyzer = NoRetry.class)
public void testThatMustNotRetry() { ... }
```

---

## 17. Test Management Integration

### Setup TestRail

```bash
export TESTRAIL_URL=https://yourcompany.testrail.io
export TESTRAIL_USER=automation@yourcompany.com
export TESTRAIL_API_KEY=your-api-key
export TESTRAIL_PROJECT_ID=1
```

### Annotate Tests

```java
@Test(groups = "smoke")
@TmsLink("TC-001")       // TestRail / Jira Xray case ID
public void testGetAllUsers_returns200() { ... }
```

All `UserApiTest` methods already have `@TmsLink` annotations (`TC-001` through `TC-007`).

### How It Works

`TestManagementListener` is wired in all TestNG XML files. After each test it:
1. Reads the `@TmsLink` value from the test method
2. If `TESTRAIL_URL` + `TESTRAIL_API_KEY` are set, posts the result (PASS/FAIL/SKIP)
3. If env vars are absent, the listener is a no-op — safe to run without TestRail

### Activate Real HTTP Calls

Open `TestManagementListener.java`, find the `reportResult()` method, and replace the stub log with a real HTTP call to your TMS API. The `tmsUrl`, `tmsUser`, `tmsApiKey`, `projectId`, `tmsId`, and `status` variables are already prepared.

---

## 18. Test Coverage (JaCoCo)

### Generate Coverage Report

```bash
# Run tests and generate coverage
mvn test jacoco:report

# Open the report
open target/site/jacoco/index.html
```

### Coverage Threshold

JaCoCo enforces **50% line coverage** on the `com.framework` package. The build fails if coverage drops below this. Edit `pom.xml` to adjust:

```xml
<minimum>0.70</minimum>   <!-- raise to 70% -->
```

### Skip Coverage Check

```bash
mvn test -Djacoco.skip=true
```

### In CI

The nightly regression workflow uploads the JaCoCo HTML report as artifact `coverage-report-<run_number>` with 30-day retention. Download and open `index.html` to view.

---

## 19. Security Scanning (OWASP)

### Run CVE Scan

```bash
# Downloads NVD database on first run (~5 min), subsequent runs are fast
mvn dependency-check:check

# Open the report
open target/dependency-check-report/dependency-check-report.html
```

### Build Failure Threshold

Build fails if any dependency has a CVE with CVSS score >= **7.0** (High or Critical). Adjust in `pom.xml`:

```xml
<failBuildOnCVSS>7</failBuildOnCVSS>
```

### Suppress False Positives

Edit `dependency-check-suppressions.xml`:

```xml
<suppress>
    <notes>False positive – CVE applies to version X only. Reviewed: 2025-01-01</notes>
    <cve>CVE-2024-12345</cve>
</suppress>
```

### Skip During Development

```bash
mvn test -P skip-security-scan
```

### Dependabot

`.github/dependabot.yml` opens weekly PRs to bump:
- Maven dependencies (grouped by library: Allure, gRPC, Jackson, Rest Assured)
- GitHub Actions versions

These PRs trigger the `smoke-tests` workflow before merge.

---

## 20. Notifications (Slack)

### Setup

1. Create a Slack Incoming Webhook at [api.slack.com/messaging/webhooks](https://api.slack.com/messaging/webhooks)
2. Add the URL as GitHub secret **`SLACK_WEBHOOK_URL`**

### Notification Events

| Trigger | Message |
|---------|---------|
| PR smoke test fails | `:x: Smoke Tests FAILED on main (env: dev)` |
| Nightly regression passes | `:white_check_mark: Nightly Regression PASSED on staging` |
| Nightly regression fails | `:x: Nightly Regression FAILED on staging <!here> investigate` |
| Release staging tests done | pass/fail message with release tag |
| Production smoke fails | `:fire: Production smoke FAILED <!here>` |
| Promotion pipeline succeeds | `:rocket: Promotion PASSED: dev -> staging -> production` |

---

## 21. Protocol Guides

### REST

```java
@Epic("User Management")
@Feature("REST API - Users")
public class UserApiTest extends BaseTest {

    @BeforeClass
    public void setUpClass() { userService = new UserService(); }

    @Test(groups = {"smoke", "regression"})
    @Story("Get All Users")
    @Severity(SeverityLevel.CRITICAL)
    @TmsLink("TC-001")
    public void testGetAllUsers_returns200() {
        ApiResponse response = userService.getAllUsers(1, 10);
        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertBodyNotEmpty(response);
        AssertionUtil.assertResponseTimeBelow(response, 3000);
        SchemaValidator.validate(response, "schemas/user-schema.json");
        attachToAllure("Response Body", response.getBody());
    }
}
```

### GraphQL

```java
@Test(groups = "smoke")
public void testGetUserQuery_returnsData() {
    GraphQLRequest request = GraphQLQueryBuilder
        .query("GetUser")
        .onType("user")
        .field("id").field("name").field("email")
        .variable("id", "ID!", "1")
        .build();

    ApiResponse response = graphQLClient.query(request);
    AssertionUtil.assertStatusCode(response, 200);
    AssertionUtil.assertBodyContains(response, "data");
}
```

### gRPC

```java
@BeforeClass
public void setUpChannel() {
    channel = GrpcClientFactory.createChannel(config.getGrpcHost(), config.getGrpcPort());
}

@Test(groups = "integration")
public void testGetUser_returnsUser() {
    UserServiceGrpc.UserServiceBlockingStub stub = UserServiceGrpc.newBlockingStub(channel);
    UserResponse response = stub.getUser(UserRequest.newBuilder().setId("1").build());
    assertThat(response.getId()).isEqualTo("1");
}
```

### Contract Testing

```java
@Test(groups = "smoke")
public void testGetUsers_conformsToOpenAPISpec() {
    ContractValidator.validateResponse(
        restClient.get("/users"),
        "contracts/user-api.yaml",
        "/users", "GET"
    );
}
```

### WireMock Stub Tests

```java
@BeforeClass
public void startWireMock() {
    wireMock = new WireMockServer(
        options().port(8080).usingFilesUnderClasspath("wiremock")
    );
    wireMock.start();
}

@Test(groups = "smoke")
public void testGetUser_returnsStubResponse() {
    ApiResponse response = restClient.get("/users/1");
    AssertionUtil.assertStatusCode(response, 200);
    AssertionUtil.assertBodyContains(response, "Alice");
}
```

---

## 22. Authentication Strategies

```java
// Basic Auth
RestClient client = ClientFactory.createRestClient(
    new BasicAuthStrategy("username", "password")
);

// Bearer Token (JWT)
RestClient client = ClientFactory.createRestClient(
    new BearerTokenAuth("eyJhbGciOiJSUzI1NiJ9...")
);

// API Key injected as a request header
RestClient client = ClientFactory.createRestClient(
    new ApiKeyAuth("X-API-Key", config.getApiKey())
);

// OAuth2 — auto-fetches, caches, and refreshes tokens
RestClient client = ClientFactory.createRestClient(
    new OAuth2Auth(
        config.getOAuth2TokenUrl(),
        config.getClientId(),
        config.getClientSecret()
    )
);
```

OAuth2 token cache is cleared in `BaseTest.globalTearDown()`:

```java
OAuth2Auth.clearCache();
```

---

## 23. Adding New APIs

### Step 1: Service Class

```java
public class OrderService extends BaseService {
    public ApiResponse getAllOrders()               { return get("/orders", Map.of()); }
    public ApiResponse createOrder(Request req)    { return post("/orders", req); }

    @Data @Builder
    public static class Request {
        private String userId;
        private List<String> productIds;
    }
}
```

### Step 2: JSON Schema

```json
// src/test/resources/schemas/order-schema.json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "type": "object",
  "required": ["id", "userId", "status"],
  "properties": {
    "id":     { "type": "string" },
    "userId": { "type": "string" },
    "status": { "type": "string", "enum": ["pending", "confirmed", "shipped"] }
  }
}
```

### Step 3: Test Class

```java
@Epic("Order Management")
@Feature("REST API - Orders")
public class OrderApiTest extends BaseTest {

    private OrderService orderService;
    @BeforeClass public void setUp() { orderService = new OrderService(); }

    @Test(groups = {"smoke", "regression"})
    @Story("Create Order")
    @Severity(SeverityLevel.CRITICAL)
    @TmsLink("TC-100")
    public void testCreateOrder_validPayload_returns201() {
        var req = OrderService.Request.builder()
            .userId(TestDataFactory.uuid())
            .productIds(List.of("prod-1", "prod-2"))
            .build();

        ApiResponse response = orderService.createOrder(req);
        AssertionUtil.assertStatusCode(response, 201);
        SchemaValidator.validate(response, "schemas/order-schema.json");
    }
}
```

### Step 4: Register in Suite XMLs

Add the class to `testng.xml`, `testng-smoke.xml`, and/or `testng-regression.xml`.

---

## 24. Best Practices & Conventions

### Test Naming

```
test<Action>_<Condition>_<ExpectedResult>()

testGetAllUsers_returns200()
testCreateUser_invalidEmail_returns400()
testGetUserById_nonExistentId_returns404()
```

### Required Annotations on Every Test

```java
@Test(groups = {"smoke"})                     // always specify group
@Story("Short user story")                    // required
@Severity(SeverityLevel.CRITICAL)             // CRITICAL / NORMAL / MINOR
@TmsLink("TC-XXX")                            // required: test case ID
@Description("One sentence explaining goal")  // required
```

### Data Isolation in Parallel Runs

```java
// Always use unique identifiers to avoid conflicts between parallel threads
String email = TestDataFactory.uniqueEmail();  // timestamp-based unique
String id    = TestDataFactory.uuid();         // UUID v4
```

### Assertion Style

```java
// Hard assertion (stops test immediately on failure)
AssertionUtil.assertStatusCode(response, 201);

// Soft assertion (collects all failures before reporting)
AssertionUtil.softAssert(softly -> {
    softly.assertThat(response.getStatusCode()).isEqualTo(201);
    softly.assertThat(response.getBody()).contains("id");
    softly.assertThat(response.getResponseTimeMs()).isLessThan(3000);
});
```

### Configuration Conventions

| Data type | Location |
|-----------|---------|
| Non-secret config | `config/*.yaml` |
| Real secrets | Environment variables only |
| Local dev secrets | `.env` file (git-ignored) |
| CI/CD secrets | GitHub repository secrets |
| YAML placeholder | `CHANGE_ME` |

---

## 25. Troubleshooting

| Problem | Solution |
|---------|---------|
| No tests found | Check class is in TestNG XML and groups match `<include name="..."/>` |
| Allure report is empty | Verify `target/allure-results/*.json` files exist, then re-run `mvn allure:report` |
| WireMock: port in use | Find PID with `lsof -i :8080`, stop the process |
| gRPC: connection refused | Check `grpcHost` and `grpcPort` in the relevant `config/*.yaml` |
| Docker build fails | Run `docker build --no-cache -t api-tests .` |
| OWASP scan fails | Use `mvn test -P skip-security-scan` locally; add suppression for false positives |
| k6 not found | Install with `brew install k6` (macOS) or `sudo apt install k6` (Ubuntu) |
| Flaky test keeps failing | Run in isolation: `mvn test -Dtest=ClassName#methodName` to remove parallel interference |
| Secrets not resolved | Confirm env vars are exported: `echo $API_CLIENT_SECRET` |
| Coverage check fails | Either increase line coverage or lower threshold in `pom.xml` |

---

## 26. Quick Reference Commands

```bash
# ── TESTS ──────────────────────────────────────────────────────────────────
mvn test                                          # all tests, local env
mvn test -P smoke -Denv=dev                       # smoke on dev
mvn test -P regression -Denv=staging              # regression on staging
mvn test -P integration -Denv=staging             # integration on staging
mvn test -P web -Dbrowser=chrome -Denv=local      # Selenium web tests
mvn test -P performance -Denv=staging             # performance baseline
mvn test -Dtest=UserApiTest -Denv=dev             # single class
mvn test -Dgroups=smoke -Denv=dev                 # by group tag

# ── REPORTS ────────────────────────────────────────────────────────────────
mvn allure:report                                 # generate Allure HTML
allure serve target/allure-results                # live-serve Allure report
open target/site/allure-report/index.html         # open Allure report
open target/site/jacoco/index.html                # open JaCoCo coverage
mvn test jacoco:report                            # run tests + coverage

# ── SECURITY ───────────────────────────────────────────────────────────────
mvn dependency-check:check                        # OWASP CVE scan
mvn test -P skip-security-scan                    # skip OWASP scan

# ── DOCKER ─────────────────────────────────────────────────────────────────
docker build -t api-tests .                       # build image
docker compose up --build                         # WireMock + smoke tests
docker compose --profile reporting up             # include Allure server
docker compose down                               # teardown
MAVEN_PROFILE=regression docker compose up        # regression in Docker

# ── LOAD TESTING ───────────────────────────────────────────────────────────
k6 run k6/load-test.js --env BASE_URL=https://staging-api.example.com
k6 run k6/spike-test.js --env BASE_URL=https://staging-api.example.com
k6 run k6/load-test.js --out json=k6/results.json

# ── CI/CD (GitHub CLI) ─────────────────────────────────────────────────────
gh workflow run nightly-regression.yml -f environment=staging
gh workflow run promote-environments.yml -f start_from=dev
gh workflow run release-tests.yml -f tag=v1.2.0
gh run list --workflow=smoke-tests.yml --limit=10

# ── RELEASE ────────────────────────────────────────────────────────────────
git tag v1.2.0 && git push origin v1.2.0         # triggers release-tests.yml

# ── DEPENDENCY MANAGEMENT ─────────────────────────────────────────────────
mvn versions:display-dependency-updates           # show available updates
mvn dependency:tree                               # print full dependency tree
mvn dependency:go-offline -B                      # pre-download all deps
```

