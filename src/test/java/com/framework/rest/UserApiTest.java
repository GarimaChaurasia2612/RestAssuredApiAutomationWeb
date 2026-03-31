package com.framework.rest;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
import com.framework.service.UserService;
import com.framework.service.UserService.CreateUserRequest;
import com.framework.service.UserService.UpdateUserRequest;
import com.framework.util.AssertionUtil;
import com.framework.util.CsvDataReader;
import com.framework.util.JsonUtil;
import com.framework.util.SchemaValidator;
import io.qameta.allure.*;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

/**
 * REST API tests for the User resource.
 *
 * <p>Demonstrates:
 * <ul>
 *   <li>CRUD operations via the service layer</li>
 *   <li>JSON schema validation</li>
 *   <li>Data-driven tests (CSV and JSON)</li>
 *   <li>Soft assertions</li>
 *   <li>Allure annotations for rich reporting</li>
 *   <li>TMS link annotations for TestRail/Jira Xray integration</li>
 * </ul>
 */
@Epic("User Management")
@Feature("REST API - Users")
public class UserApiTest extends BaseTest {

    private UserService userService;

    @BeforeClass
    public void setUpClass() {
        userService = new UserService();
    }

    // ==================== GET /users ====================

    @Test(groups = {"smoke", "regression"})
    @Story("Get Users")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that the list users endpoint returns HTTP 200 with a non-empty body")
    @TmsLink("TC-001")
    public void testGetAllUsers_returns200() {
        ApiResponse response = userService.getAllUsers(1, 10);

        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertBodyNotEmpty(response);
        AssertionUtil.assertResponseTimeBelow(response, 3000);

        attachToAllure("Response Body", response.getBody());
        log.info("Got all users: {}", response.getBody());
    }

    // ==================== GET /users/{id} ====================

    @Test(groups = {"smoke", "regression"})
    @Story("Get User by ID")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that a user can be fetched by their ID and matches the JSON schema")
    @TmsLink("TC-002")
    public void testGetUserById_validId_returns200() {
        String userId = "1";
        ApiResponse response = userService.getUserById(userId);

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).contains(userId);
            softly.assertThat(response.isSuccess()).isTrue();
        });

        SchemaValidator.validate(response, "schemas/user-schema.json");
        attachToAllure("User Response", response.getBody());
    }

    @Test(groups = {"regression"})
    @Story("Get User by ID")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that fetching a non-existent user returns HTTP 404")
    @TmsLink("TC-003")
    public void testGetUserById_nonExistentId_returns404() {
        ApiResponse response = userService.getUserById("non-existent-id-12345");
        AssertionUtil.assertStatusCode(response, 404);
    }

    // ==================== POST /users ====================

    @Test(groups = {"regression"})
    @Story("Create User")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that a new user can be created successfully")
    @TmsLink("TC-004")
    public void testCreateUser_validPayload_returns201() {
        CreateUserRequest request = CreateUserRequest.builder()
                .name("Test User")
                .email("testuser_" + System.currentTimeMillis() + "@example.com")
                .role("user")
                .build();

        ApiResponse response = userService.createUser(request);

        AssertionUtil.assertStatusCode(response, 201);
        AssertionUtil.assertBodyContains(response, "testuser");
        attachToAllure("Create User Request", JsonUtil.toJson(request));
        attachToAllure("Create User Response", response.getBody());
    }

    @Test(groups = {"regression"})
    @Story("Create User")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that creating a user with an invalid email returns HTTP 400")
    @TmsLink("TC-005")
    public void testCreateUser_invalidEmail_returns400() {
        CreateUserRequest request = CreateUserRequest.builder()
                .name("Invalid User")
                .email("not-an-email")
                .role("user")
                .build();

        ApiResponse response = userService.createUser(request);
        AssertionUtil.assertStatusCode(response, 400);
    }

    // ==================== PUT /users/{id} ====================

    @Test(groups = {"regression"})
    @Story("Update User")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that an existing user can be updated")
    @TmsLink("TC-006")
    public void testUpdateUser_validPayload_returns200() {
        String userId = "1";
        UpdateUserRequest request = UpdateUserRequest.builder()
                .name("Updated Name")
                .email("updated_" + System.currentTimeMillis() + "@example.com")
                .role("moderator")
                .build();

        ApiResponse response = userService.updateUser(userId, request);
        AssertionUtil.assertStatusCode(response, 200);
        attachToAllure("Update User Response", response.getBody());
    }

    // ==================== DELETE /users/{id} ====================

    @Test(groups = {"regression"})
    @Story("Delete User")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that a user can be deleted")
    @TmsLink("TC-007")
    public void testDeleteUser_existingId_returns204() {
        ApiResponse response = userService.deleteUser("1");
        AssertionUtil.assertStatusCode(response, 204);
    }

    // ==================== Data-Driven Tests ====================

    @Test(groups = {"regression"}, dataProvider = "userDataFromCsv")
    @Story("Create User - Data Driven")
    @Severity(SeverityLevel.NORMAL)
    @Description("Data-driven test: creates users from CSV test data")
    public void testCreateUser_dataFromCsv(Map<String, String> userData) {
        CreateUserRequest request = CreateUserRequest.builder()
                .name(userData.get("name"))
                .email(userData.get("email"))
                .role(userData.get("role"))
                .build();

        ApiResponse response = userService.createUser(request);
        // API might return 201 for created, or 409 if user already exists
        AssertionUtil.softAssert(softly ->
                softly.assertThat(response.getStatusCode()).isIn(201, 409));

        attachToAllure("Data Row", JsonUtil.toJson(userData));
        log.info("Created user from CSV: name={} status={}", userData.get("name"), response.getStatusCode());
    }

    @DataProvider(name = "userDataFromCsv")
    public Object[][] provideUserDataFromCsv() {
        return CsvDataReader.toDataProvider("data/users.csv");
    }

    @Test(groups = {"regression"}, dataProvider = "userDataFromJson")
    @Story("Create User - JSON Data Driven")
    @Severity(SeverityLevel.NORMAL)
    @SuppressWarnings("unchecked")
    public void testCreateUser_dataFromJson(Map<?, ?> rawData) {
        Map<String, Object> userData = (Map<String, Object>) rawData;
        CreateUserRequest request = CreateUserRequest.builder()
                .name((String) userData.get("name"))
                .email((String) userData.get("email"))
                .role((String) userData.get("role"))
                .build();

        ApiResponse response = userService.createUser(request);
        AssertionUtil.softAssert(softly ->
                softly.assertThat(response.getStatusCode()).isIn(201, 409));
    }

    @DataProvider(name = "userDataFromJson")
    public Object[][] provideUserDataFromJson() {
        try {
            String json = new String(getClass().getClassLoader()
                    .getResourceAsStream("data/users.json").readAllBytes());
            List<?> raw = JsonUtil.fromJsonList(json, Map.class);
            Object[][] data = new Object[raw.size()][1];
            for (int i = 0; i < raw.size(); i++) {
                data[i][0] = raw.get(i);
            }
            return data;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load user JSON data", e);
        }
    }
}
