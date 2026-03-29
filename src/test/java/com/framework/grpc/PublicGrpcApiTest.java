package com.framework.grpc;

import com.framework.base.BaseTest;
import com.framework.client.grpc.proto.CreateUserRequest;
import com.framework.client.grpc.proto.CreateUserResponse;
import com.framework.client.grpc.proto.DeleteUserRequest;
import com.framework.client.grpc.proto.DeleteUserResponse;
import com.framework.client.grpc.proto.GetUserRequest;
import com.framework.client.grpc.proto.GetUserResponse;
import com.framework.client.grpc.proto.ListUsersRequest;
import com.framework.client.grpc.proto.ListUsersResponse;
import com.framework.client.grpc.proto.UpdateUserRequest;
import com.framework.client.grpc.proto.UpdateUserResponse;
import com.framework.client.grpc.proto.User;
import com.framework.client.grpc.proto.UserServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import io.qameta.allure.*;
import org.assertj.core.api.Assertions;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Sample gRPC API tests using an in-process gRPC server backed by a simple
 * in-memory implementation of the {@code UserService} defined in
 * {@code user_service.proto}.
 *
 * <p>No external server is required — the server runs inside the same JVM, making
 * these tests fast, deterministic and completely self-contained.
 *
 * <p>Covers all request types and all common condition types:
 * <ul>
 *   <li>GetUser — found (OK)</li>
 *   <li>GetUser — not found (NOT_FOUND status)</li>
 *   <li>CreateUser — success (OK)</li>
 *   <li>CreateUser — invalid argument (INVALID_ARGUMENT status)</li>
 *   <li>UpdateUser — success (OK)</li>
 *   <li>UpdateUser — not found (NOT_FOUND status)</li>
 *   <li>DeleteUser — success (OK)</li>
 *   <li>DeleteUser — not found returns success=false</li>
 *   <li>ListUsers — success with pagination</li>
 *   <li>Data-driven GetUser via DataProvider</li>
 * </ul>
 */
@Epic("Public API Samples")
@Feature("gRPC API - In-Process UserService")
public class PublicGrpcApiTest extends BaseTest {

    private static final String SERVER_NAME = "public-grpc-test-" + UUID.randomUUID();

    private Server inProcessServer;
    private ManagedChannel channel;
    private UserServiceGrpc.UserServiceBlockingStub stub;

    // ==================== In-Memory UserService Implementation ====================

    /**
     * Minimal in-memory implementation of UserService used only for testing.
     */
    static class InMemoryUserService extends UserServiceGrpc.UserServiceImplBase {

        private final Map<String, User> store = new ConcurrentHashMap<>();
        private final AtomicLong idCounter = new AtomicLong(100);

        InMemoryUserService() {
            // Pre-populate with some seed users
            addSeedUser("1", "Alice Smith", "alice@example.com", "admin");
            addSeedUser("2", "Bob Jones", "bob@example.com", "user");
            addSeedUser("3", "Carol White", "carol@example.com", "moderator");
        }

        private void addSeedUser(String id, String name, String email, String role) {
            store.put(id, User.newBuilder()
                    .setId(id).setName(name).setEmail(email).setRole(role).setActive(true)
                    .build());
        }

        @Override
        public void getUser(GetUserRequest request, StreamObserver<GetUserResponse> responseObserver) {
            User user = store.get(request.getId());
            if (user == null) {
                responseObserver.onError(Status.NOT_FOUND
                        .withDescription("User not found: " + request.getId())
                        .asRuntimeException());
                return;
            }
            responseObserver.onNext(GetUserResponse.newBuilder().setUser(user).build());
            responseObserver.onCompleted();
        }

        @Override
        public void createUser(CreateUserRequest request,
                               StreamObserver<CreateUserResponse> responseObserver) {
            if (request.getName().isBlank() || request.getEmail().isBlank()) {
                responseObserver.onError(Status.INVALID_ARGUMENT
                        .withDescription("Name and email are required")
                        .asRuntimeException());
                return;
            }
            String newId = String.valueOf(idCounter.getAndIncrement());
            User user = User.newBuilder()
                    .setId(newId)
                    .setName(request.getName())
                    .setEmail(request.getEmail())
                    .setRole(request.getRole().isBlank() ? "user" : request.getRole())
                    .setActive(true)
                    .build();
            store.put(newId, user);
            responseObserver.onNext(CreateUserResponse.newBuilder().setUser(user).build());
            responseObserver.onCompleted();
        }

        @Override
        public void updateUser(UpdateUserRequest request,
                               StreamObserver<UpdateUserResponse> responseObserver) {
            if (!store.containsKey(request.getId())) {
                responseObserver.onError(Status.NOT_FOUND
                        .withDescription("User not found: " + request.getId())
                        .asRuntimeException());
                return;
            }
            User updated = User.newBuilder()
                    .setId(request.getId())
                    .setName(request.getName())
                    .setEmail(request.getEmail())
                    .setRole(request.getRole())
                    .setActive(true)
                    .build();
            store.put(request.getId(), updated);
            responseObserver.onNext(UpdateUserResponse.newBuilder().setUser(updated).build());
            responseObserver.onCompleted();
        }

        @Override
        public void deleteUser(DeleteUserRequest request,
                               StreamObserver<DeleteUserResponse> responseObserver) {
            boolean removed = store.remove(request.getId()) != null;
            responseObserver.onNext(DeleteUserResponse.newBuilder()
                    .setSuccess(removed)
                    .setMessage(removed ? "Deleted successfully" : "User not found")
                    .build());
            responseObserver.onCompleted();
        }

        @Override
        public void listUsers(ListUsersRequest request,
                              StreamObserver<ListUsersResponse> responseObserver) {
            int pageSize = request.getPageSize() > 0 ? request.getPageSize() : 10;
            int page = request.getPage() > 0 ? request.getPage() : 1;
            int skip = (page - 1) * pageSize;

            java.util.List<User> all = new java.util.ArrayList<>(store.values());
            int total = all.size();
            java.util.List<User> paged = all.stream()
                    .skip(skip)
                    .limit(pageSize)
                    .collect(java.util.stream.Collectors.toList());

            responseObserver.onNext(ListUsersResponse.newBuilder()
                    .addAllUsers(paged)
                    .setTotal(total)
                    .build());
            responseObserver.onCompleted();
        }
    }

    // ==================== Setup / Teardown ====================

    @BeforeClass
    public void startInProcessServer() throws IOException {
        inProcessServer = InProcessServerBuilder
                .forName(SERVER_NAME)
                .directExecutor()
                .addService(new InMemoryUserService())
                .build()
                .start();

        channel = InProcessChannelBuilder
                .forName(SERVER_NAME)
                .directExecutor()
                .build();

        stub = UserServiceGrpc.newBlockingStub(channel);
        log.info("In-process gRPC server started: {}", SERVER_NAME);
    }

    @AfterClass
    public void stopInProcessServer() throws InterruptedException {
        if (channel != null) {
            channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
        if (inProcessServer != null) {
            inProcessServer.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
        log.info("In-process gRPC server stopped");
    }

    // ==================== GetUser — found ====================

    @Test(groups = {"smoke", "regression"})
    @Story("GetUser - Found")
    @Severity(SeverityLevel.CRITICAL)
    @Description("GetUser with a known ID returns OK status and the correct user data")
    public void testGetUser_existingId_returnsUser() {
        GetUserRequest request = GetUserRequest.newBuilder().setId("1").build();

        GetUserResponse response = stub.getUser(request);

        Assertions.assertThat(response.hasUser()).isTrue();
        Assertions.assertThat(response.getUser().getId()).isEqualTo("1");
        Assertions.assertThat(response.getUser().getName()).isEqualTo("Alice Smith");
        Assertions.assertThat(response.getUser().getEmail()).isEqualTo("alice@example.com");

        attachToAllure("GetUser Response", response.toString());
        log.info("GetUser OK: {}", response.getUser().getName());
    }

    // ==================== GetUser — not found ====================

    @Test(groups = {"smoke", "regression"})
    @Story("GetUser - Not Found")
    @Severity(SeverityLevel.CRITICAL)
    @Description("GetUser with an unknown ID throws StatusRuntimeException with NOT_FOUND code")
    public void testGetUser_unknownId_throwsNotFound() {
        GetUserRequest request = GetUserRequest.newBuilder().setId("nonexistent-999").build();

        try {
            stub.getUser(request);
            Assertions.fail("Expected StatusRuntimeException to be thrown");
        } catch (StatusRuntimeException ex) {
            Assertions.assertThat(ex.getStatus().getCode())
                    .isEqualTo(io.grpc.Status.Code.NOT_FOUND);
            Assertions.assertThat(ex.getStatus().getDescription())
                    .contains("User not found");
            attachToAllure("NOT_FOUND Status", ex.getStatus().toString());
        }
    }

    // ==================== CreateUser — success ====================

    @Test(groups = {"smoke", "regression"})
    @Story("CreateUser - Success")
    @Severity(SeverityLevel.CRITICAL)
    @Description("CreateUser with valid data returns a new user with a generated ID")
    public void testCreateUser_validData_returnsCreatedUser() {
        CreateUserRequest request = CreateUserRequest.newBuilder()
                .setName("Dave Green")
                .setEmail("dave@example.com")
                .setRole("user")
                .build();

        CreateUserResponse response = stub.createUser(request);

        Assertions.assertThat(response.hasUser()).isTrue();
        Assertions.assertThat(response.getUser().getId()).isNotBlank();
        Assertions.assertThat(response.getUser().getName()).isEqualTo("Dave Green");
        Assertions.assertThat(response.getUser().getEmail()).isEqualTo("dave@example.com");
        Assertions.assertThat(response.getUser().getActive()).isTrue();

        attachToAllure("CreateUser Response", response.toString());
    }

    // ==================== CreateUser — invalid argument ====================

    @Test(groups = {"regression"})
    @Story("CreateUser - Invalid Argument")
    @Severity(SeverityLevel.NORMAL)
    @Description("CreateUser with a blank name throws StatusRuntimeException with INVALID_ARGUMENT")
    public void testCreateUser_blankName_throwsInvalidArgument() {
        CreateUserRequest request = CreateUserRequest.newBuilder()
                .setName("")
                .setEmail("noemail@example.com")
                .build();

        try {
            stub.createUser(request);
            Assertions.fail("Expected StatusRuntimeException to be thrown");
        } catch (StatusRuntimeException ex) {
            Assertions.assertThat(ex.getStatus().getCode())
                    .isEqualTo(io.grpc.Status.Code.INVALID_ARGUMENT);
            attachToAllure("INVALID_ARGUMENT Status", ex.getStatus().toString());
        }
    }

    // ==================== UpdateUser — success ====================

    @Test(groups = {"regression"})
    @Story("UpdateUser - Success")
    @Severity(SeverityLevel.NORMAL)
    @Description("UpdateUser on an existing user stores and returns the updated values")
    public void testUpdateUser_existingId_returnsUpdatedUser() {
        UpdateUserRequest request = UpdateUserRequest.newBuilder()
                .setId("2")
                .setName("Bob Updated")
                .setEmail("bob.updated@example.com")
                .setRole("moderator")
                .build();

        UpdateUserResponse response = stub.updateUser(request);

        Assertions.assertThat(response.hasUser()).isTrue();
        Assertions.assertThat(response.getUser().getName()).isEqualTo("Bob Updated");
        Assertions.assertThat(response.getUser().getRole()).isEqualTo("moderator");

        attachToAllure("UpdateUser Response", response.toString());
    }

    // ==================== UpdateUser — not found ====================

    @Test(groups = {"regression"})
    @Story("UpdateUser - Not Found")
    @Severity(SeverityLevel.NORMAL)
    @Description("UpdateUser on a non-existent ID throws StatusRuntimeException with NOT_FOUND")
    public void testUpdateUser_unknownId_throwsNotFound() {
        UpdateUserRequest request = UpdateUserRequest.newBuilder()
                .setId("no-such-user")
                .setName("Ghost")
                .setEmail("ghost@example.com")
                .setRole("user")
                .build();

        try {
            stub.updateUser(request);
            Assertions.fail("Expected StatusRuntimeException to be thrown");
        } catch (StatusRuntimeException ex) {
            Assertions.assertThat(ex.getStatus().getCode())
                    .isEqualTo(io.grpc.Status.Code.NOT_FOUND);
        }
    }

    // ==================== DeleteUser — success ====================

    @Test(groups = {"regression"})
    @Story("DeleteUser - Success")
    @Severity(SeverityLevel.NORMAL)
    @Description("DeleteUser on an existing user returns success=true")
    public void testDeleteUser_existingId_returnsSuccess() {
        // First create a user to delete
        CreateUserRequest create = CreateUserRequest.newBuilder()
                .setName("Temp User")
                .setEmail("temp@example.com")
                .setRole("user")
                .build();
        String tempId = stub.createUser(create).getUser().getId();

        DeleteUserRequest request = DeleteUserRequest.newBuilder().setId(tempId).build();
        DeleteUserResponse response = stub.deleteUser(request);

        Assertions.assertThat(response.getSuccess()).isTrue();
        Assertions.assertThat(response.getMessage()).contains("Deleted");
        attachToAllure("DeleteUser Response", response.toString());
    }

    // ==================== DeleteUser — not found ====================

    @Test(groups = {"regression"})
    @Story("DeleteUser - Not Found")
    @Severity(SeverityLevel.NORMAL)
    @Description("DeleteUser on a non-existent ID returns success=false (graceful, no error)")
    public void testDeleteUser_unknownId_returnsSuccessFalse() {
        DeleteUserRequest request = DeleteUserRequest.newBuilder()
                .setId("does-not-exist-xyz")
                .build();

        DeleteUserResponse response = stub.deleteUser(request);

        Assertions.assertThat(response.getSuccess()).isFalse();
        Assertions.assertThat(response.getMessage()).contains("not found");
        attachToAllure("DeleteUser Not-Found Response", response.toString());
    }

    // ==================== ListUsers — success with pagination ====================

    @Test(groups = {"smoke", "regression"})
    @Story("ListUsers - Paginated")
    @Severity(SeverityLevel.NORMAL)
    @Description("ListUsers returns all seeded users with correct total count")
    public void testListUsers_defaultPage_returnsAllSeedUsers() {
        ListUsersRequest request = ListUsersRequest.newBuilder()
                .setPage(1)
                .setPageSize(10)
                .build();

        ListUsersResponse response = stub.listUsers(request);

        Assertions.assertThat(response.getUsersList()).isNotEmpty();
        Assertions.assertThat(response.getTotal()).isGreaterThanOrEqualTo(3);
        attachToAllure("ListUsers Response (count)", String.valueOf(response.getTotal()));
    }

    // ==================== ListUsers — page size = 1 (single result) ====================

    @Test(groups = {"regression"})
    @Story("ListUsers - Page Size One")
    @Severity(SeverityLevel.MINOR)
    @Description("ListUsers with pageSize=1 returns exactly one user per page")
    public void testListUsers_pageSizeOne_returnsOneUser() {
        ListUsersRequest request = ListUsersRequest.newBuilder()
                .setPage(1)
                .setPageSize(1)
                .build();

        ListUsersResponse response = stub.listUsers(request);

        Assertions.assertThat(response.getUsersList()).hasSize(1);
        Assertions.assertThat(response.getTotal()).isGreaterThanOrEqualTo(1);
    }

    // ==================== Data-driven GetUser ====================

    @Test(groups = {"regression"}, dataProvider = "seedUserIds")
    @Story("GetUser - Data-Driven")
    @Severity(SeverityLevel.NORMAL)
    @Description("Data-driven test: looks up each seed user ID and confirms a name is returned")
    public void testGetUser_dataProvider_eachSeedIdReturnsName(String userId, String expectedName) {
        GetUserRequest request = GetUserRequest.newBuilder().setId(userId).build();

        GetUserResponse response = stub.getUser(request);

        Assertions.assertThat(response.hasUser()).isTrue();
        Assertions.assertThat(response.getUser().getName()).isEqualTo(expectedName);
        attachToAllure("DataProvider GetUser (" + userId + ")", response.getUser().toString());
    }

    @DataProvider(name = "seedUserIds")
    public Object[][] seedUserIds() {
        return new Object[][] {
            {"1", "Alice Smith"},
            {"2", "Bob Jones"},
            {"3", "Carol White"},
        };
    }
}
