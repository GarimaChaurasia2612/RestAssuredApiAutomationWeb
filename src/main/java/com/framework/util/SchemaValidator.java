package com.framework.util;

import com.framework.client.ApiResponse;
import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;

/**
 * Validates JSON response bodies against JSON Schema files stored on the classpath.
 *
 * <p>Schema files should be placed under {@code src/test/resources/schemas/}.
 *
 * <p>Example:
 * <pre>
 *   SchemaValidator.validate(response, "schemas/user-schema.json");
 * </pre>
 */
public final class SchemaValidator {

    private static final Logger log = LoggerFactory.getLogger(SchemaValidator.class);

    private SchemaValidator() {}

    /**
     * Validates a Rest Assured {@link Response} body against a JSON schema.
     *
     * @param response     the Rest Assured response
     * @param schemaResource classpath path to the JSON schema file
     */
    public static void validate(Response response, String schemaResource) {
        log.debug("Validating response against schema: {}", schemaResource);
        InputStream schema = loadSchema(schemaResource);
        response.then().body(JsonSchemaValidator.matchesJsonSchema(schema));
        log.debug("Schema validation passed: {}", schemaResource);
    }

    /**
     * Validates an {@link ApiResponse} body string against a JSON schema.
     */
    public static void validate(ApiResponse apiResponse, String schemaResource) {
        log.debug("Validating ApiResponse against schema: {}", schemaResource);
        InputStream schema = loadSchema(schemaResource);

        io.restassured.RestAssured.given()
                .body(apiResponse.getBody())
                .then()
                .body(JsonSchemaValidator.matchesJsonSchema(schema));
        log.debug("Schema validation passed: {}", schemaResource);
    }

    /**
     * Validates a JSON string directly against a schema.
     */
    public static void validate(String jsonBody, String schemaResource) {
        log.debug("Validating JSON body against schema: {}", schemaResource);
        InputStream schema = loadSchema(schemaResource);
        io.restassured.RestAssured.given()
                .body(jsonBody)
                .then()
                .body(JsonSchemaValidator.matchesJsonSchema(schema));
        log.debug("Schema validation passed: {}", schemaResource);
    }

    private static InputStream loadSchema(String resourcePath) {
        InputStream is = SchemaValidator.class.getClassLoader().getResourceAsStream(resourcePath);
        if (is == null) {
            throw new FrameworkException("JSON schema not found on classpath: " + resourcePath);
        }
        return is;
    }
}
