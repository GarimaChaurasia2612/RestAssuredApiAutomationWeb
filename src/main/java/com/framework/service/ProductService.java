package com.framework.service;

import com.framework.client.ApiResponse;
import lombok.Builder;
import lombok.Data;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Service layer for Product API operations.
 */
public class ProductService extends BaseService {

    private static final String PRODUCTS_PATH = "/products";

    public ProductService() {
        super();
    }

    public ApiResponse getAllProducts(int page, int size) {
        return get(PRODUCTS_PATH, Map.of("page", page, "size", size));
    }

    public ApiResponse getProductById(String productId) {
        return get(PRODUCTS_PATH + "/" + productId, Map.of());
    }

    public ApiResponse createProduct(CreateProductRequest request) {
        return post(PRODUCTS_PATH, request);
    }

    public ApiResponse updateProduct(String productId, UpdateProductRequest request) {
        return put(PRODUCTS_PATH + "/" + productId, request);
    }

    public ApiResponse deleteProduct(String productId) {
        return delete(PRODUCTS_PATH + "/" + productId);
    }

    public ApiResponse searchProducts(String keyword, String category) {
        return get(PRODUCTS_PATH + "/search",
                Map.of("keyword", keyword, "category", category));
    }

    // ==================== Request/Response models ====================

    @Data
    @Builder
    @Jacksonized
    public static class CreateProductRequest {
        private String name;
        private String description;
        private BigDecimal price;
        private String category;
        private int stock;
    }

    @Data
    @Builder
    @Jacksonized
    public static class UpdateProductRequest {
        private String name;
        private String description;
        private BigDecimal price;
        private int stock;
    }

    @Data
    @Builder
    @Jacksonized
    public static class ProductResponse {
        private String id;
        private String name;
        private String description;
        private BigDecimal price;
        private String category;
        private int stock;
    }
}
