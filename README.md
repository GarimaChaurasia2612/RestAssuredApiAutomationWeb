# Enterprise API Automation Framework

A **production-ready, scalable API automation framework** built in Java using Rest Assured as the foundation. Supports **REST**, **GraphQL**, and **gRPC** testing in a unified architecture, following clean architecture principles (SOLID, DRY, modular design).

---

## Table of Contents

1. [Framework Overview](#1-framework-overview)
2. [Architecture Explanation](#2-architecture-explanation)
3. [Execution Flow](#3-execution-flow)
4. [Protocol Flow Explanation](#4-protocol-flow-explanation)
5. [Contract Testing Flow](#5-contract-testing-flow)
6. [Mock & Stub Flow](#6-mock--stub-flow)
7. [Environment Setup](#7-environment-setup)
8. [How to Run](#8-how-to-run)
9. [Allure Reporting](#9-allure-reporting)
10. [Token Management](#10-token-management)
11. [Interceptors](#11-interceptors)
12. [Adding New APIs](#12-adding-new-apis)
13. [Best Practices](#13-best-practices)

---

## 1. Framework Overview

### Purpose

This framework provides a **single, consistent testing interface** for APIs regardless of the underlying protocol. It removes the need for separate test infrastructure for REST, GraphQL, and gRPC, and enforces quality gates through:

- **Contract validation** against OpenAPI/Swagger specifications
- **Mock/stub testing** via WireMock (test without a real backend)
- **Rich Allure reports** with request/response attachments
- **Retry resilience** for flaky or rate-limited APIs
- **Data-driven testing** from JSON and CSV files
- **Token caching** with auto-refresh for OAuth2

### Supported Protocols

| Protocol | Library | Client Class |
|----------|---------|-------------|
| REST | Rest Assured 5.x | `RestClient` |
| GraphQL | Rest Assured + JSON | `GraphQLClient` |
| gRPC | grpc-java + protobuf | `GrpcClient` (extend) |

### Folder Structure

```
src/
├── main/
│   ├── java/com/framework/
│   │   ├── auth/           ← Authentication strategies
│   │   ├── client/         ← Protocol clients (REST, GraphQL, gRPC)
│   │   │   ├── rest/
│   │   │   ├── graphql/
│   │   │   └── grpc/
│   │   ├── config/         ← Environment configuration
│   │   ├── interceptor/    ← Pluggable request/response filters
│   │   ├── retry/          ← Retry & resilience
│   │   ├── service/        ← Business-level API abstractions
│   │   └── util/           ← Helpers (JSON, CSV, assertions, schema, contract)
│   ├── proto/              ← Protobuf definitions for gRPC
│   └── resources/config/   ← Per-environment YAML config files
│       ├── local.yaml
│       ├── dev.yaml
│       ├── staging.yaml
│       └── production.yaml
└── test/
    ├── java/com/framework/
    │   ├── base/           ← BaseTest (setup/teardown)
    │   ├── rest/           ← REST test cases
    │   ├── graphql/        ← GraphQL test cases
    │   ├── grpc/           ← gRPC test cases
    │   ├── contract/       ← Contract validation tests
    │   └── mock/           ← Mock & stub tests (WireMock)
    └── resources/
        ├── contracts/      ← OpenAPI YAML specs
        ├── data/           ← JSON/CSV test data
        ├── schemas/        ← JSON Schema files
        ├── wiremock/       ← WireMock stub mappings
        └── testng*.xml     ← TestNG suite files
```

---

## 2. Architecture Explanation

### Layered Architecture

```
┌─────────────────────────────────────────────────┐
│                  TEST LAYER                      │
│  (UserApiTest, GraphQLApiTest, MockApiTest, …)  │
├─────────────────────────────────────────────────┤
│                 SERVICE LAYER                    │
│  (UserService, ProductService — business logic) │
├─────────────────────────────────────────────────┤
│                  CLIENT LAYER                    │
│  (RestClient, GraphQLClient, GrpcClient)        │
├─────────────────────────────────────────────────┤
│                 UTILITY LAYER                    │
│  (ConfigManager, JsonUtil, AssertionUtil, …)    │
└─────────────────────────────────────────────────┘
```

### Layers Explained

| Layer | Package | Responsibility |
|-------|---------|----------------|
| **Test** | `com.framework.rest/graphql/grpc/contract/mock` | Test cases annotated with TestNG and Allure |
| **Service** | `com.framework.service` | Business-level operations (`getUserById`, `createUser`) hiding HTTP details |
| **Client** | `com.framework.client` | Protocol-specific HTTP/gRPC call execution |
| **Utility** | `com.framework.util`, `com.framework.config`, `com.framework.auth`, `com.framework.interceptor`, `com.framework.retry` | Cross-cutting concerns |

### Design Patterns

#### Builder Pattern
Used in `RestClient.Builder`, `GraphQLQueryBuilder`, `RestRequest.Builder`, and `RetryConfig.Builder`.

```java
// Builder pattern for RestClient
RestClient client = RestClient.builder()
    .baseUrl("https://api.example.com")
    .auth(new BearerTokenAuth(token))
    .interceptor(new LoggingInterceptor())
    .withLogging()
    .build();

// Builder pattern for GraphQL queries
GraphQLRequest request = GraphQLQueryBuilder.query("GetUser")
    .onType("user")
    .field("id").field("name")
    .variable("id", "ID!", "1")
    .build();
```

#### Factory Pattern
`ClientFactory` centralises client construction with consistent defaults (logging, auth, timeouts). `GrpcClientFactory` manages gRPC channel lifecycle.

```java
RestClient client = ClientFactory.createRestClient(new BearerTokenAuth(token));
GraphQLClient gqlClient = ClientFactory.createGraphQLClient();
```

#### Singleton Pattern
`ConfigManager` is a thread-safe singleton. It reads the environment YAML file once and caches it.

```java
ConfigManager config = ConfigManager.getInstance(); // always same instance
String baseUrl = config.getBaseUrl();
```

#### Strategy Pattern
`AuthStrategy` defines the interface. `BearerTokenAuth`, `OAuth2Auth`, `ApiKeyAuth`, and `BasicAuthStrategy` are the concrete strategies, swappable at runtime.

```java
AuthStrategy auth = isProduction ? new OAuth2Auth() : new BearerTokenAuth(devToken);
RestClient client = ClientFactory.createRestClient(auth);
```

---

## 3. Execution Flow

```
Test Method
    │
    ▼
Service Layer  (e.g., UserService.getUserById("1"))
    │  builds business request
    ▼
Client Layer   (RestClient.get("/users/1", {}))
    │  applies interceptors → auth → logging
    ▼
HTTP Request   (Rest Assured sends GET /users/1)
    │
    ▼
API Response   (JSON body, status code, headers)
    │
    ▼
Client Layer   (wraps in ApiResponse)
    │
    ▼
Test Assertions  (AssertionUtil, SchemaValidator, ContractValidator)
    │
    ▼
Allure Report  (request, response, attachments attached automatically)
```

---

## 4. Protocol Flow Explanation

### REST Flow

```
Test → UserService.getUserById(id)
     → RestClient.get("/users/{id}", params)
     → buildSpec() applies: ContentType, defaultHeaders, filters, auth
     → Rest Assured executes HTTP GET
     → Response wrapped in ApiResponse
     → AssertionUtil validates status, body, schema
```

```java
// Example REST test
ApiResponse response = userService.getUserById("1");
AssertionUtil.assertStatusCode(response, 200);
SchemaValidator.validate(response, "schemas/user-schema.json");
```

### GraphQL Flow

```
Test → GraphQLQueryBuilder.query("GetUser").field("id").variable("id","ID!","1").build()
     → GraphQLClient.execute(request)
     → Serialises to {"query": "...", "variables": {...}} JSON body
     → HTTP POST to /graphql endpoint
     → Response wrapped in ApiResponse
     → Test checks for absence of "errors" field in body
```

```java
// Example GraphQL test
GraphQLRequest req = GraphQLQueryBuilder.query("GetUser")
    .onType("user").field("id").field("name")
    .variable("id", "ID!", "1").build();

ApiResponse response = graphQLClient.execute(req);
assertThat(response.getBody()).doesNotContain("\"errors\"");
```

### gRPC Flow

```
Test → GrpcClient subclass (e.g., UserGrpcClient)
     → Creates ManagedChannel to gRPC host:port
     → Builds Blocking/Async stub with optional bearer token interceptor
     → Calls protobuf RPC method (e.g., getUser(GetUserRequest))
     → Returns protobuf response message
     → Test asserts on response fields directly
```

```java
// Example gRPC test (with generated stubs)
ManagedChannel channel = ManagedChannelBuilder
    .forAddress(config.getGrpcHost(), config.getGrpcPort())
    .usePlaintext().build();

// Generated stub from user_service.proto
GetUserRequest request = GetUserRequest.newBuilder().setId("1").build();
GetUserResponse response = stub.getUser(request);
assertThat(response.getUser().getName()).isEqualTo("Alice");
```

---

## 5. Contract Testing Flow

### How OpenAPI Validation Works

```
ContractValidator loads user-api.yaml from classpath
    │
    ▼
OpenApiInteractionValidator parses the spec (Atlassian library)
    │
    ▼
API call is made normally (via service layer)
    │
    ▼
contractValidator.validateResponse("GET", "/users/1", response)
    │  checks: status code ∈ spec, body schema matches spec, required fields present
    ▼
ValidationReport inspected for ERROR-level findings
    │
    ▼
ContractViolationException thrown if any contract rule fails
    │
    ▼
Test FAILS with descriptive message listing all violations
```

### How Contract Breaks Are Detected

| Scenario | How it's Caught |
|----------|-----------------|
| New required field added to response | Schema validation fails |
| Field type changes (string → int) | Schema validation fails |
| Enum value removed | Enum constraint violation |
| Status code not in spec | Status code validation fails |
| Endpoint removed | 404 → unexpected status code |

```java
// Contract validation example
ContractValidator validator = ContractValidator.fromClasspath("contracts/user-api.yaml");
ApiResponse response = userService.getUserById("1");
validator.validateResponse("GET", "/users/1", response); // throws ContractViolationException on breach
```

### As a Rest Assured Filter

```java
// Attach as filter — validates every request+response automatically
given()
    .filter(validator.asFilter())
    .get("/users/1")
    .then()
    .statusCode(200);
```

---

## 6. Mock & Stub Flow

### How WireMock Is Used

```
@BeforeClass: WireMockServer started on a dynamic port
    │
    ▼
RestClient configured with WireMock base URL (http://localhost:{port})
    │
    ▼
Tests run against WireMock — NO real backend needed
    │
    ▼
Stubs loaded from:
  • Classpath JSON files (src/test/resources/wiremock/mappings/*.json)
  • Programmatic stubbing in @BeforeMethod or test body
    │
    ▼
@AfterClass: WireMockServer stopped
```

### Classpath Stubs (Declarative)

Stubs defined in `src/test/resources/wiremock/mappings/` are loaded automatically:

```json
// get-user-stub.json
{
  "request": { "method": "GET", "url": "/users/1" },
  "response": {
    "status": 200,
    "jsonBody": { "id": "1", "name": "Alice Johnson", "email": "alice@example.com" }
  }
}
```

### Programmatic Stubs

```java
wireMockServer.stubFor(
    get(urlEqualTo("/users/42"))
        .willReturn(aResponse()
            .withStatus(200)
            .withBody("{\"id\": \"42\", \"name\": \"Test User\"}"))
);
```

### How Stubs Simulate Edge Cases

| Scenario | Stub Configuration |
|----------|--------------------|
| Not found | `withStatus(404)` |
| Server error | `serverError()` |
| Rate limiting | `withStatus(429).withHeader("Retry-After","60")` |
| Timeout | `withFixedDelay(5000)` |
| Network fault | `withFault(Fault.EMPTY_RESPONSE)` |
| Stateful behaviour | `inScenario(...).whenScenarioStateIs(...)` |

### Dynamic Response Templating

```json
{
  "response": {
    "body": "{ \"url\": \"{{request.url}}\", \"method\": \"{{request.method}}\" }",
    "transformers": ["response-template"]
  }
}
```

---

## 7. Environment Setup

### Prerequisites

- Java 17+
- Maven 3.9+
- (Optional) Allure CLI for report generation: `brew install allure`

### Config Files

Each environment has a YAML file at `src/main/resources/config/<env>.yaml`:

```yaml
# staging.yaml
environment: staging
baseUrl: https://staging-api.example.com
graphqlUrl: https://staging-api.example.com/graphql
grpcHost: staging-grpc.example.com
grpcPort: 443

auth:
  oauth2TokenUrl: https://staging-auth.example.com/oauth/token
  clientId: staging-client-id
  clientSecret: staging-client-secret
  apiKey: staging-api-key-xyz
  basicAuthUser: staginguser
  basicAuthPassword: stagingpass456

timeout:
  connectionTimeoutMs: 15000
  readTimeoutMs: 30000

retry:
  maxAttempts: 5
  waitDurationMs: 2000

logging:
  level: INFO
  prettyPrint: false
```

### Switching Environments

```bash
# Default: local
mvn test

# Run against dev
mvn test -Denv=dev

# Run against staging
mvn test -Denv=staging

# Run against production
mvn test -Denv=production
```

`ConfigManager` picks up the `env` system property and loads the corresponding YAML file. The singleton is initialised once per JVM run.

---

## 8. How to Run

### Run All Tests

```bash
mvn test
# or explicitly:
mvn test -P all
```

### Run Smoke Tests

```bash
mvn test -P smoke
# or:
mvn test -Dsuite.file=src/test/resources/testng-smoke.xml
```

### Run Regression Tests

```bash
mvn test -P regression
```

### Run Integration Tests

```bash
mvn test -P integration
```

### Run Against a Specific Environment

```bash
mvn test -Denv=staging -P regression
```

### Run a Specific Test Class

```bash
mvn test -Dtest=UserApiTest
```

### Run Tests with a Specific Tag/Group

```bash
mvn test -Dgroups=smoke
mvn test -Dgroups="smoke,contract"
```

### Run with Parallel Execution

Parallel execution is configured in the TestNG XML suites. To adjust thread count:

```bash
mvn test -Dthreads=8
```

---

## 9. Allure Reporting

### Generate Report

```bash
# Run tests (results written to target/allure-results)
mvn test

# Generate HTML report
mvn allure:report

# Open report in browser (requires allure CLI)
allure serve target/allure-results
```

### What Reports Include

- **Test results** — pass/fail/skip with duration
- **Request details** — method, URL, headers, body (attached via `AllureRestAssured` filter)
- **Response details** — status code, headers, body
- **Custom attachments** — added via `attachToAllure(name, content)` in tests
- **Test steps** — using `@Step` annotations
- **Epics/Features/Stories** — hierarchical organisation from `@Epic`, `@Feature`, `@Story`
- **Severity levels** — `@Severity(SeverityLevel.CRITICAL)` etc.
- **Environment** — environment name from `ConfigManager`

### Allure Annotations Reference

```java
@Epic("User Management")       // Top-level grouping
@Feature("REST API - Users")   // Sub-grouping
@Story("Create User")          // Test story/scenario
@Severity(SeverityLevel.CRITICAL)
@Description("Verify user creation returns 201")
@Step("Call POST /users with {request}")  // Step description
```

---

## 10. Token Management

### OAuth2 Token Caching & Auto-Refresh

`OAuth2Auth` implements a thread-safe token cache with automatic refresh:

```
First request:
  cache miss → POST /oauth/token → store(token, expiresAt) → return token

Subsequent requests:
  cache hit + not expired → return cached token

Near expiry (within 30 seconds):
  synchronized block → refresh token → update cache → return new token
```

```java
// OAuth2Auth is used as a strategy — token management is transparent
AuthStrategy auth = new OAuth2Auth(); // reads config automatically
RestClient client = ClientFactory.createRestClient(auth);

// OR with explicit credentials
AuthStrategy auth = new OAuth2Auth(tokenUrl, clientId, secret, "openid");
```

### Token Invalidation

```java
OAuth2Auth.clearCache(); // clears all cached tokens (called in @AfterSuite)
```

### Other Auth Strategies

```java
// Bearer token (static)
new BearerTokenAuth("eyJhbGc...")

// API key in header
new ApiKeyAuth("X-API-Key", "secret-key")

// API key as query parameter
new ApiKeyAuth("api_key", "secret", ApiKeyAuth.Location.QUERY_PARAM)

// Basic auth
new BasicAuthStrategy("username", "password")
```

---

## 11. Interceptors

### How Interceptors Work

Interceptors implement the `Interceptor` interface (which extends Rest Assured's `Filter`). They sit in the request pipeline and can inspect or modify requests and responses.

```
Request → LoggingInterceptor → AuthInterceptor → RequestModifierInterceptor → API
                                                                              ↓
Response ← LoggingInterceptor ← AuthInterceptor ← RequestModifierInterceptor ←
```

### Built-in Interceptors

| Interceptor | Purpose |
|-------------|---------|
| `LoggingInterceptor` | Logs request/response with correlation ID |
| `AuthInterceptor` | Injects auth headers via `AuthStrategy` |
| `RequestModifierInterceptor` | Adds/modifies static or dynamic headers |

### Adding an Interceptor to a Client

```java
RestClient client = RestClient.builder()
    .interceptor(new LoggingInterceptor(true))
    .interceptor(new AuthInterceptor(new BearerTokenAuth(token)))
    .interceptor(RequestModifierInterceptor.builder()
        .header("X-App-Version", "2.0")
        .header("X-Environment", "staging")
        .dynamicHeader("X-Request-Time", req -> Instant.now().toString())
        .build())
    .build();
```

### Writing a Custom Interceptor

```java
public class MetricsInterceptor implements Interceptor {

    @Override
    public Response filter(FilterableRequestSpecification req,
                           FilterableResponseSpecification resp,
                           FilterContext ctx) {
        long start = System.currentTimeMillis();
        Response response = ctx.next(req, resp);
        long elapsed = System.currentTimeMillis() - start;
        MetricsRegistry.record(req.getURI(), elapsed, response.statusCode());
        return response;
    }

    @Override
    public String getName() { return "MetricsInterceptor"; }
}
```

---

## 12. Adding New APIs

### Step 1: Add Service Method

```java
// src/main/java/com/framework/service/OrderService.java
public class OrderService extends BaseService {

    private static final String ORDERS_PATH = "/orders";

    public ApiResponse createOrder(CreateOrderRequest request) {
        return post(ORDERS_PATH, request);
    }

    public ApiResponse getOrderById(String orderId) {
        return get(ORDERS_PATH + "/" + orderId, Map.of());
    }

    @Data @Builder @Jacksonized
    public static class CreateOrderRequest {
        private String userId;
        private List<String> productIds;
        private String paymentMethod;
    }
}
```

### Step 2: Add JSON Schema

```json
// src/test/resources/schemas/order-schema.json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "type": "object",
  "required": ["id", "userId", "status"],
  "properties": {
    "id": { "type": "string" },
    "userId": { "type": "string" },
    "status": { "type": "string", "enum": ["pending", "confirmed", "shipped", "delivered"] }
  }
}
```

### Step 3: Add WireMock Stub

```json
// src/test/resources/wiremock/mappings/create-order-stub.json
{
  "request": { "method": "POST", "url": "/orders" },
  "response": {
    "status": 201,
    "jsonBody": { "id": "order-1", "status": "pending" }
  }
}
```

### Step 4: Add OpenAPI Contract

Update `src/test/resources/contracts/user-api.yaml` (or create a new spec) with the `/orders` path.

### Step 5: Write Tests

```java
// src/test/java/com/framework/rest/OrderApiTest.java
@Epic("Order Management")
@Feature("REST API - Orders")
public class OrderApiTest extends BaseTest {

    private OrderService orderService;

    @BeforeClass
    public void setUp() { orderService = new OrderService(); }

    @Test(groups = {"smoke", "regression"})
    @Story("Create Order")
    @Severity(SeverityLevel.CRITICAL)
    public void testCreateOrder_returns201() {
        var request = OrderService.CreateOrderRequest.builder()
            .userId("1")
            .productIds(List.of("prod-1", "prod-2"))
            .paymentMethod("card")
            .build();

        ApiResponse response = orderService.createOrder(request);
        AssertionUtil.assertStatusCode(response, 201);
        SchemaValidator.validate(response, "schemas/order-schema.json");
    }
}
```

### Step 6: Add to TestNG Suite

```xml
<!-- testng.xml -->
<test name="Order Tests">
    <classes>
        <class name="com.framework.rest.OrderApiTest"/>
    </classes>
</test>
```

---

## 13. Best Practices

### Scalability

- **Thread-safe by design**: `ConfigManager` and `OAuth2Auth` use `volatile` + `synchronized` for thread safety. All immutable objects use `Collections.unmodifiableList/Map`.
- **Parallel execution**: TestNG suites are configured for parallel class execution. Increase `thread-count` for faster runs.
- **Stateless clients**: `RestClient` and `GraphQLClient` are stateless — safe to share across threads.
- **Connection pooling**: Rest Assured reuses HTTP connections by default. gRPC `ManagedChannel` should be shared per service.

### Maintainability

- **Service layer isolation**: Never call clients directly from tests. All HTTP logic lives in services. Tests only know about service methods and `ApiResponse`.
- **Config-driven**: All environment-specific values live in YAML files, never hardcoded in tests.
- **DRY data providers**: Use `CsvDataReader.toDataProvider()` and `JsonUtil.fromJsonList()` for test data. Never repeat test data inline.
- **Descriptive test names**: Follow `testMethodName_condition_expectedOutcome` naming.

### Avoiding Duplication

- **Reuse `BaseTest`**: Common setup, teardown, client creation, and Allure attachment helpers all live in `BaseTest`.
- **Share `ContractValidator` instances**: Use `ContractValidator.fromClasspath(specPath)` — it caches validators by spec path.
- **Extend `BaseService`**: Common HTTP helpers (`get`, `post`, `put`, `delete`) are in `BaseService`. Never duplicate them in concrete services.
- **WireMock stubs as classpath files**: Stub JSON files are loaded automatically from `wiremock/mappings/` — no code needed for standard stubs.

### Avoiding Test Pollution

- **Reset singletons in `@AfterSuite`**: Call `ConfigManager.reset()` and `OAuth2Auth.clearCache()`.
- **WireMock reset**: Call `wireMockServer.resetAll()` between tests if stubs from one test could interfere with another.
- **Scenario-based stubs**: Use `inScenario(...)` for stateful WireMock tests to avoid cross-test contamination.

### Security

- **Never commit credentials**: Config files use placeholder values. Real credentials should be injected via environment variables or CI/CD secrets.
- **Use environment variables for secrets**:
  ```yaml
  auth:
    clientSecret: ${CLIENT_SECRET:default-value}
  ```
- **Rotate API keys regularly**: The `ApiKeyAuth` strategy makes swapping keys trivial.
