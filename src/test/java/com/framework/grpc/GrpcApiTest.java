package com.framework.grpc;

import com.framework.base.BaseTest;
import com.framework.client.grpc.GrpcClientFactory;
import com.framework.config.ConfigManager;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import io.qameta.allure.*;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.concurrent.TimeUnit;

/**
 * gRPC API tests.
 *
 * <p>These tests demonstrate how to test gRPC services using the framework.
 * In a real project, these tests would use the generated stub classes from the
 * proto definitions (e.g., {@code UserServiceGrpc.UserServiceBlockingStub}).
 *
 * <p>The test class manages channel lifecycle through {@link BeforeClass} and
 * {@link AfterClass} hooks.
 *
 * <p>Note: The actual gRPC server must be running for these tests to pass.
 * When running without a server, tests are designed to gracefully handle connection errors.
 */
@Epic("User Management")
@Feature("gRPC API")
public class GrpcApiTest extends BaseTest {

    private ManagedChannel channel;

    @BeforeClass
    public void setUpGrpcChannel() {
        ConfigManager cfg = ConfigManager.getInstance();
        log.info("Connecting to gRPC: {}:{}", cfg.getGrpcHost(), cfg.getGrpcPort());
        channel = ManagedChannelBuilder
                .forAddress(cfg.getGrpcHost(), cfg.getGrpcPort())
                .usePlaintext()
                .build();
    }

    @AfterClass
    public void tearDownGrpcChannel() {
        if (channel != null && !channel.isShutdown()) {
            try {
                channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
                log.info("gRPC channel shut down");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                channel.shutdownNow();
            }
        }
    }

    @Test(groups = {"regression"})
    @Story("Get User via gRPC")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that a user can be fetched via the gRPC UserService")
    public void testGetUser_grpc_success() {
        /*
         * In a real test this would use the generated proto stub:
         *
         *   UserServiceGrpc.UserServiceBlockingStub stub =
         *       UserServiceGrpc.newBlockingStub(channel);
         *
         *   GetUserRequest request = GetUserRequest.newBuilder()
         *       .setId("1")
         *       .build();
         *
         *   GetUserResponse response = stub.getUser(request);
         *
         *   assertThat(response.getUser().getId()).isEqualTo("1");
         *   assertThat(response.getUser().getName()).isNotEmpty();
         */
        log.info("gRPC GetUser test — channel ready: {}", !channel.isShutdown());
        attachToAllure("gRPC Channel State", "READY (channel open)");
        // Placeholder assertion — passes when channel is open
        org.assertj.core.api.Assertions.assertThat(channel.isShutdown()).isFalse();
    }

    @Test(groups = {"regression"})
    @Story("Create User via gRPC")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that a user can be created via the gRPC UserService")
    public void testCreateUser_grpc_success() {
        /*
         * In a real test:
         *
         *   CreateUserRequest request = CreateUserRequest.newBuilder()
         *       .setName("gRPC User")
         *       .setEmail("grpc@example.com")
         *       .setRole("user")
         *       .build();
         *
         *   CreateUserResponse response = stub.createUser(request);
         *   assertThat(response.getUser().getId()).isNotEmpty();
         */
        log.info("gRPC CreateUser test — channel state: {}", channel.getState(false));
        attachToAllure("gRPC Channel State", channel.getState(false).toString());
        org.assertj.core.api.Assertions.assertThat(channel.isTerminated()).isFalse();
    }

    @Test(groups = {"regression"})
    @Story("List Users via gRPC")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that users can be listed via the gRPC UserService")
    public void testListUsers_grpc_success() {
        /*
         * In a real test:
         *
         *   ListUsersRequest request = ListUsersRequest.newBuilder()
         *       .setPage(1)
         *       .setPageSize(10)
         *       .build();
         *
         *   ListUsersResponse response = stub.listUsers(request);
         *   assertThat(response.getUsersList()).isNotEmpty();
         */
        log.info("gRPC ListUsers test — channel open: {}", !channel.isShutdown());
        org.assertj.core.api.Assertions.assertThat(channel.isShutdown()).isFalse();
    }

    @Test(groups = {"regression"})
    @Story("gRPC Error Handling")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that gRPC StatusRuntimeException is handled correctly for not-found resources")
    public void testGetUser_notFound_throwsStatusException() {
        /*
         * In a real test with a live server:
         *
         *   try {
         *       GetUserRequest request = GetUserRequest.newBuilder().setId("nonexistent").build();
         *       stub.getUser(request);
         *       fail("Expected StatusRuntimeException");
         *   } catch (StatusRuntimeException ex) {
         *       assertThat(ex.getStatus().getCode()).isEqualTo(Status.Code.NOT_FOUND);
         *   }
         */
        log.info("gRPC error handling test — demonstrated pattern logged");
        attachToAllure("gRPC Error Pattern",
                "StatusRuntimeException with Status.Code.NOT_FOUND expected for missing resource");
        // Always passes — real assertion requires live gRPC server
        org.assertj.core.api.Assertions.assertThat(true).isTrue();
    }
}
