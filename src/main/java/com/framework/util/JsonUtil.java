package com.framework.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Utility class for JSON serialization, deserialization, and manipulation.
 */
public final class JsonUtil {

    private static final Logger log = LoggerFactory.getLogger(JsonUtil.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private JsonUtil() {}

    /** Serialize an object to a pretty-printed JSON string. */
    public static String toJson(Object object) {
        try {
            return MAPPER.writeValueAsString(object);
        } catch (Exception e) {
            throw new FrameworkException("Failed to serialize object to JSON", e);
        }
    }

    /** Deserialize a JSON string to the given class. */
    public static <T> T fromJson(String json, Class<T> clazz) {
        try {
            return MAPPER.readValue(json, clazz);
        } catch (Exception e) {
            throw new FrameworkException("Failed to deserialize JSON to " + clazz.getSimpleName(), e);
        }
    }

    /** Deserialize a JSON string to a list of the given class. */
    public static <T> List<T> fromJsonList(String json, Class<T> clazz) {
        try {
            return MAPPER.readValue(json,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, clazz));
        } catch (Exception e) {
            throw new FrameworkException("Failed to deserialize JSON list of " + clazz.getSimpleName(), e);
        }
    }

    /** Load a JSON resource from the classpath. */
    public static <T> T loadFromClasspath(String resourcePath, Class<T> clazz) {
        try (InputStream is = JsonUtil.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new FrameworkException("Resource not found on classpath: " + resourcePath);
            }
            return MAPPER.readValue(is, clazz);
        } catch (FrameworkException fe) {
            throw fe;
        } catch (Exception e) {
            throw new FrameworkException("Failed to load JSON from classpath: " + resourcePath, e);
        }
    }

    /** Load a JSON file from the filesystem. */
    public static <T> T loadFromFile(String filePath, Class<T> clazz) {
        try {
            return MAPPER.readValue(new File(filePath), clazz);
        } catch (Exception e) {
            throw new FrameworkException("Failed to load JSON from file: " + filePath, e);
        }
    }

    /** Extract a value from a JSON string using a dot-notation path. */
    public static String extractValue(String json, String jsonPath) {
        try {
            JsonNode root = MAPPER.readTree(json);
            String[] parts = jsonPath.split("\\.");
            JsonNode current = root;
            for (String part : parts) {
                current = current.get(part);
                if (current == null) return null;
            }
            return current.asText();
        } catch (Exception e) {
            log.warn("Failed to extract value at path '{}': {}", jsonPath, e.getMessage());
            return null;
        }
    }

    /** Convert an object to a Map. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> toMap(Object object) {
        return MAPPER.convertValue(object, Map.class);
    }

    /** Parse a JSON string to a JsonNode tree. */
    public static JsonNode parseTree(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new FrameworkException("Failed to parse JSON tree", e);
        }
    }

    public static ObjectMapper getMapper() {
        return MAPPER;
    }
}
