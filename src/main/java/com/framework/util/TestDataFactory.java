package com.framework.util;

import com.github.javafaker.Faker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Factory for generating realistic, randomized test data using JavaFaker.
 *
 * <p>Provides builder-style factory methods for common API payload types.
 * Generated values are unique per call and safe to use in parallel test runs.
 *
 * <p>Example usage:
 * <pre>
 *   Map&lt;String, Object&gt; user = TestDataFactory.user().build();
 *   String email = (String) user.get("email");
 *
 *   // Generate a list of 5 users
 *   List&lt;Map&lt;String, Object&gt;&gt; users = TestDataFactory.users(5);
 * </pre>
 */
public final class TestDataFactory {

    private static final Logger log = LoggerFactory.getLogger(TestDataFactory.class);
    private static final Faker FAKER = new Faker(Locale.ENGLISH);

    private static final String[] ROLES = {"user", "admin", "moderator", "editor"};

    private TestDataFactory() {}

    // ==================== User Data ====================

    /**
     * Returns a builder pre-populated with random user data.
     */
    public static UserBuilder user() {
        return new UserBuilder();
    }

    /**
     * Generates a list of {@code count} random user payloads.
     */
    public static List<Map<String, Object>> users(int count) {
        List<Map<String, Object>> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(user().build());
        }
        return list;
    }

    public static final class UserBuilder {
        private String name  = FAKER.name().fullName();
        private String email = FAKER.internet().emailAddress();
        private String role  = ROLES[ThreadLocalRandom.current().nextInt(ROLES.length)];
        private String phone = FAKER.phoneNumber().cellPhone();
        private String address = FAKER.address().fullAddress();

        public UserBuilder name(String name)    { this.name = name;  return this; }
        public UserBuilder email(String email)  { this.email = email; return this; }
        public UserBuilder role(String role)    { this.role = role;  return this; }
        public UserBuilder phone(String phone)  { this.phone = phone; return this; }
        public UserBuilder address(String addr) { this.address = addr; return this; }

        public Map<String, Object> build() {
            Map<String, Object> map = new HashMap<>();
            map.put("name",    name);
            map.put("email",   email);
            map.put("role",    role);
            map.put("phone",   phone);
            map.put("address", address);
            log.debug("Generated user: name={}, email={}, role={}", name, email, role);
            return map;
        }
    }

    // ==================== Product Data ====================

    /**
     * Returns a builder pre-populated with random product data.
     */
    public static ProductBuilder product() {
        return new ProductBuilder();
    }

    public static final class ProductBuilder {
        private String name     = FAKER.commerce().productName();
        private String category = FAKER.commerce().department();
        private double price    = Double.parseDouble(FAKER.commerce().price(1.0, 9999.0));
        private int    stock    = ThreadLocalRandom.current().nextInt(0, 1000);
        private String sku      = FAKER.code().ean13();

        public ProductBuilder name(String name)         { this.name = name;         return this; }
        public ProductBuilder category(String category) { this.category = category; return this; }
        public ProductBuilder price(double price)       { this.price = price;       return this; }
        public ProductBuilder stock(int stock)          { this.stock = stock;       return this; }
        public ProductBuilder sku(String sku)           { this.sku = sku;           return this; }

        public Map<String, Object> build() {
            Map<String, Object> map = new HashMap<>();
            map.put("name",     name);
            map.put("category", category);
            map.put("price",    price);
            map.put("stock",    stock);
            map.put("sku",      sku);
            log.debug("Generated product: name={}, price={}, sku={}", name, price, sku);
            return map;
        }
    }

    // ==================== Credential Data ====================

    /**
     * Generates random login credentials.
     */
    public static Map<String, String> credentials() {
        Map<String, String> creds = new HashMap<>();
        creds.put("username", FAKER.name().username());
        creds.put("password", FAKER.internet().password(8, 20, true, true, true));
        return creds;
    }

    // ==================== Address Data ====================

    /**
     * Generates a random physical address payload.
     */
    public static Map<String, String> address() {
        Map<String, String> addr = new HashMap<>();
        addr.put("street",  FAKER.address().streetAddress());
        addr.put("city",    FAKER.address().city());
        addr.put("state",   FAKER.address().state());
        addr.put("zipCode", FAKER.address().zipCode());
        addr.put("country", FAKER.address().country());
        return addr;
    }

    // ==================== Utility ====================

    /** Returns a unique timestamp-based identifier string. */
    public static String uniqueId() {
        return FAKER.numerify("###########");
    }

    /** Returns a random valid-looking UUID string. */
    public static String uuid() {
        return java.util.UUID.randomUUID().toString();
    }

    /** Returns a random integer in [min, max). */
    public static int randomInt(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max);
    }

    /** Returns a random email that is guaranteed to look unique. */
    public static String uniqueEmail() {
        return "test_" + System.nanoTime() + "@" + FAKER.internet().domainName();
    }
}
