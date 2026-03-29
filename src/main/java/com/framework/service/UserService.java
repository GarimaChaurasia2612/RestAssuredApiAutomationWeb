package com.framework.service;

import com.framework.client.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;
import lombok.extern.jackson.Jacksonized;

import java.util.Map;

/**
 * Service layer for User API operations.
 *
 * <p>Wraps low-level HTTP calls with business-level semantics.
 * Each method corresponds to an API endpoint operation.
 */
public class UserService extends BaseService {

    private static final String USERS_PATH = "/users";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public UserService() {
        super();
    }

    /**
     * Retrieves all users, optionally paginated.
     */
    public ApiResponse getAllUsers(int page, int size) {
        return get(USERS_PATH, Map.of("page", page, "size", size));
    }

    /**
     * Retrieves a single user by ID.
     */
    public ApiResponse getUserById(String userId) {
        return get(USERS_PATH + "/" + userId, Map.of());
    }

    /**
     * Creates a new user.
     */
    public ApiResponse createUser(CreateUserRequest request) {
        return post(USERS_PATH, request);
    }

    /**
     * Updates an existing user.
     */
    public ApiResponse updateUser(String userId, UpdateUserRequest request) {
        return put(USERS_PATH + "/" + userId, request);
    }

    /**
     * Deletes a user by ID.
     */
    public ApiResponse deleteUser(String userId) {
        return delete(USERS_PATH + "/" + userId);
    }

    // ==================== Request/Response models ====================

    @Data
    @Builder
    @Jacksonized
    public static class CreateUserRequest {
        private String name;
        private String email;
        private String role;
    }

    @Data
    @Builder
    @Jacksonized
    public static class UpdateUserRequest {
        private String name;
        private String email;
        private String role;
    }

    @Data
    @Builder
    @Jacksonized
    public static class UserResponse {
        private String id;
        private String name;
        private String email;
        private String role;
        private boolean active;
    }
}
