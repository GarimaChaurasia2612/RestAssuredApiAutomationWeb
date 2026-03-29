package com.framework.rest;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
import com.framework.service.ProductService;
import com.framework.service.ProductService.CreateProductRequest;
import com.framework.util.AssertionUtil;
import com.framework.util.SchemaValidator;
import io.qameta.allure.*;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.math.BigDecimal;

/**
 * REST API tests for the Product resource.
 */
@Epic("Product Management")
@Feature("REST API - Products")
public class ProductApiTest extends BaseTest {

    private ProductService productService;

    @BeforeClass
    public void setUpClass() {
        productService = new ProductService();
    }

    @Test(groups = {"smoke", "regression"})
    @Story("Get Products")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify the list products endpoint returns HTTP 200")
    public void testGetAllProducts_returns200() {
        ApiResponse response = productService.getAllProducts(1, 10);
        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertBodyNotEmpty(response);
    }

    @Test(groups = {"smoke", "regression"})
    @Story("Get Product by ID")
    @Severity(SeverityLevel.CRITICAL)
    public void testGetProductById_validId_returns200() {
        ApiResponse response = productService.getProductById("1");

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.isSuccess()).isTrue();
        });

        SchemaValidator.validate(response, "schemas/product-schema.json");
    }

    @Test(groups = {"regression"})
    @Story("Create Product")
    @Severity(SeverityLevel.NORMAL)
    public void testCreateProduct_validPayload_returns201() {
        CreateProductRequest request = CreateProductRequest.builder()
                .name("Test Product " + System.currentTimeMillis())
                .description("A test product description")
                .price(new BigDecimal("29.99"))
                .category("Electronics")
                .stock(100)
                .build();

        ApiResponse response = productService.createProduct(request);
        AssertionUtil.assertStatusCode(response, 201);
        attachToAllure("Created Product", response.getBody());
    }

    @Test(groups = {"regression"})
    @Story("Search Products")
    @Severity(SeverityLevel.NORMAL)
    public void testSearchProducts_returns200() {
        ApiResponse response = productService.searchProducts("laptop", "Electronics");
        AssertionUtil.softAssert(softly ->
                softly.assertThat(response.getStatusCode()).isIn(200, 404));
    }

    @Test(groups = {"regression"})
    @Story("Delete Product")
    @Severity(SeverityLevel.NORMAL)
    public void testDeleteProduct_existingId_returns204() {
        ApiResponse response = productService.deleteProduct("1");
        AssertionUtil.assertStatusCode(response, 204);
    }
}
