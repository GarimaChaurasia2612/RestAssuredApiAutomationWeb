package com.framework.util;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request;
import com.atlassian.oai.validator.model.SimpleRequest;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.ValidationReport;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import com.framework.client.ApiResponse;
import io.restassured.filter.Filter;
import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Validates API requests and responses against OpenAPI/Swagger specifications.
 *
 * <p>Supports:
 * <ul>
 *   <li>Local spec files (classpath)</li>
 *   <li>Remote spec URLs</li>
 *   <li>Rest Assured filter integration via {@link #asFilter()}</li>
 *   <li>Direct response body validation</li>
 *   <li>Fail-fast on contract violations</li>
 * </ul>
 *
 * <p>Example — as Rest Assured filter (validates request + response automatically):
 * <pre>
 *   ContractValidator validator = ContractValidator.fromClasspath("contracts/user-api.yaml");
 *   given().filter(validator.asFilter()).get("/users/1").then().statusCode(200);
 * </pre>
 *
 * <p>Example — manual response validation:
 * <pre>
 *   validator.validateResponse("GET", "/users/1", apiResponse);
 * </pre>
 */
public class ContractValidator {

    private static final Logger log = LoggerFactory.getLogger(ContractValidator.class);
    private static final ConcurrentHashMap<String, ContractValidator> CACHE = new ConcurrentHashMap<>();

    private final OpenApiInteractionValidator interactionValidator;
    private final OpenApiValidationFilter validationFilter;
    private final String specPath;

    private ContractValidator(String specPathOrUrl) {
        this.specPath = specPathOrUrl;
        String resolvedUrl = resolveSpecUrl(specPathOrUrl);
        log.info("Loading OpenAPI spec: {}", resolvedUrl);
        this.interactionValidator = OpenApiInteractionValidator
                .createForSpecificationUrl(resolvedUrl)
                .build();
        this.validationFilter = new OpenApiValidationFilter(resolvedUrl);
    }

    /** Creates (or returns a cached) validator for a classpath spec resource. */
    public static ContractValidator fromClasspath(String resourcePath) {
        return CACHE.computeIfAbsent(resourcePath, ContractValidator::new);
    }

    /** Creates (or returns a cached) validator for a remote spec URL. */
    public static ContractValidator fromUrl(String url) {
        return CACHE.computeIfAbsent(url, ContractValidator::new);
    }

    /**
     * Returns a Rest Assured {@link Filter} that automatically validates every
     * request and response against the OpenAPI spec.
     *
     * <p>Add this filter to {@code given()} to enable contract validation on all calls:
     * <pre>
     *   given().filter(validator.asFilter()).get("/users/1");
     * </pre>
     */
    public Filter asFilter() {
        return validationFilter;
    }

    /**
     * Validates a response against the OpenAPI spec for the given method and path.
     *
     * @throws ContractViolationException if the response does not comply with the spec
     */
    public void validateResponse(String method, String path, ApiResponse response) {
        log.debug("Validating {} {} response (status={}) against spec: {}",
                method, path, response.getStatusCode(), specPath);

        SimpleResponse simpleResponse = SimpleResponse.Builder
                .status(response.getStatusCode())
                .withBody(response.getBody())
                .withContentType("application/json")
                .build();

        ValidationReport report = interactionValidator.validateResponse(
                path, Request.Method.valueOf(method.toUpperCase()), simpleResponse);

        if (report.hasErrors()) {
            List<String> messages = report.getMessages().stream()
                    .filter(m -> m.getLevel() == ValidationReport.Level.ERROR)
                    .map(ValidationReport.Message::getMessage)
                    .collect(Collectors.toList());
            throw new ContractViolationException(
                    String.format("Contract violation for %s %s:%n%s",
                            method, path, String.join("\n", messages)));
        }
        log.debug("Contract validation passed for {} {}", method, path);
    }

    /**
     * Validates the OpenAPI spec itself for correctness (no parse errors).
     */
    public static void validateSpec(String specPathOrUrl) {
        ParseOptions opts = new ParseOptions();
        opts.setResolve(true);
        SwaggerParseResult result = new OpenAPIParser().readLocation(
                resolveSpecUrl(specPathOrUrl), null, opts);
        if (!result.getMessages().isEmpty()) {
            log.warn("OpenAPI spec has warnings/errors: {}", result.getMessages());
        }
        OpenAPI api = result.getOpenAPI();
        if (api == null) {
            throw new ContractViolationException("Failed to parse OpenAPI spec: " + specPathOrUrl);
        }
        log.info("OpenAPI spec loaded: {} {}", api.getInfo().getTitle(), api.getInfo().getVersion());
    }

    private static String resolveSpecUrl(String pathOrUrl) {
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            return pathOrUrl;
        }
        var resource = ContractValidator.class.getClassLoader().getResource(pathOrUrl);
        if (resource == null) {
            throw new FrameworkException("OpenAPI spec not found on classpath: " + pathOrUrl);
        }
        return resource.toString();
    }
}
