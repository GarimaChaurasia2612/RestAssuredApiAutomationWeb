package com.framework.contract;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
import com.framework.service.UserService;
import com.framework.service.UserService.CreateUserRequest;
import com.framework.util.ContractValidator;
import com.framework.util.AssertionUtil;
import io.qameta.allure.*;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * Contract validation tests that verify API responses comply with the OpenAPI specification.
 *
 * <p>These tests:
 * <ul>
 *   <li>Load the OpenAPI spec from the classpath</li>
 *   <li>Make actual API calls</li>
 *   <li>Validate the responses against the contract</li>
 *   <li>Fail if the API breaks the contract</li>
 * </ul>
 *
 * <p>Contract violations are surfaced as {@link com.framework.util.ContractViolationException}.
 */
@Epic("Contract Testing")
@Feature("OpenAPI Contract Validation")
public class ContractValidationTest extends BaseTest {

    private static final String USER_API_SPEC = "contracts/user-api.yaml";
    private UserService userService;
    private ContractValidator contractValidator;

    @BeforeClass
    public void setUpClass() {
        userService = new UserService();
        contractValidator = ContractValidator.fromClasspath(USER_API_SPEC);
        ContractValidator.validateSpec(USER_API_SPEC);
    }

    @Test(groups = {"regression", "contract"})
    @Story("Get All Users - Contract")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Verify that GET /users response conforms to the OpenAPI contract")
    public void testGetAllUsers_conformsToContract() {
        ApiResponse response = userService.getAllUsers(1, 10);

        AssertionUtil.assertStatusCode(response, 200);
        contractValidator.validateResponse("GET", "/users", response);

        attachToAllure("Contract Spec", USER_API_SPEC);
        attachToAllure("Response Body", response.getBody());
        log.info("Contract validation PASSED for GET /users");
    }

    @Test(groups = {"regression", "contract"})
    @Story("Get User by ID - Contract")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Verify that GET /users/{id} response conforms to the OpenAPI contract")
    public void testGetUserById_conformsToContract() {
        ApiResponse response = userService.getUserById("1");

        AssertionUtil.assertStatusCode(response, 200);
        contractValidator.validateResponse("GET", "/users/1", response);

        attachToAllure("Contract Spec", USER_API_SPEC);
        log.info("Contract validation PASSED for GET /users/1");
    }

    @Test(groups = {"regression", "contract"})
    @Story("Create User - Contract")
    @Severity(SeverityLevel.BLOCKER)
    @Description("Verify that POST /users response conforms to the OpenAPI contract")
    public void testCreateUser_conformsToContract() {
        CreateUserRequest request = CreateUserRequest.builder()
                .name("Contract Test User")
                .email("contract_" + System.currentTimeMillis() + "@example.com")
                .role("user")
                .build();

        ApiResponse response = userService.createUser(request);

        AssertionUtil.assertStatusCode(response, 201);
        contractValidator.validateResponse("POST", "/users", response);

        attachToAllure("Contract Spec", USER_API_SPEC);
        attachToAllure("Created User", response.getBody());
        log.info("Contract validation PASSED for POST /users");
    }

    @Test(groups = {"regression", "contract"})
    @Story("Get Non-Existent User - Contract")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that GET /users/{id} for a non-existent user returns a 404 that conforms to spec")
    public void testGetUserNotFound_conformsToContract() {
        ApiResponse response = userService.getUserById("non-existent-9999");

        AssertionUtil.assertStatusCode(response, 404);
        contractValidator.validateResponse("GET", "/users/non-existent-9999", response);

        attachToAllure("Contract Spec", USER_API_SPEC);
        log.info("Contract validation PASSED for GET /users/non-existent (404)");
    }

    @Test(groups = {"smoke", "contract"})
    @Story("Spec Validation")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that the OpenAPI spec itself is valid and can be parsed")
    public void testOpenApiSpec_isValid() {
        ContractValidator.validateSpec(USER_API_SPEC);
        log.info("OpenAPI spec '{}' is valid", USER_API_SPEC);
        attachToAllure("Spec Path", USER_API_SPEC);
    }
}
