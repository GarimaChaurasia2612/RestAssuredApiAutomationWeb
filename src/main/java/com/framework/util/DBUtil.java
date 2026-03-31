package com.framework.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Database utility for validating API side-effects against a relational database.
 *
 * <p>Supports any JDBC-compatible database. Configure the connection via
 * environment variables or directly via {@link #configure(String, String, String)}.
 *
 * <p>Default (test) configuration reads from:
 * <ul>
 *   <li>{@code DB_URL}      – e.g. {@code jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1}</li>
 *   <li>{@code DB_USERNAME} – e.g. {@code sa}</li>
 *   <li>{@code DB_PASSWORD} – e.g. (empty)</li>
 * </ul>
 *
 * <p>Example usage:
 * <pre>
 *   DBUtil.configure("jdbc:h2:mem:testdb", "sa", "");
 *   int count = DBUtil.countRows("SELECT COUNT(*) FROM users WHERE email = ?", "alice@example.com");
 *   DBUtil.assertRowExists("SELECT 1 FROM users WHERE id = ?", "123");
 * </pre>
 */
public final class DBUtil {

    private static final Logger log = LoggerFactory.getLogger(DBUtil.class);

    private static String dbUrl;
    private static String dbUsername;
    private static String dbPassword;

    static {
        dbUrl      = System.getenv().getOrDefault("DB_URL",      "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1");
        dbUsername = System.getenv().getOrDefault("DB_USERNAME", "sa");
        dbPassword = System.getenv().getOrDefault("DB_PASSWORD", "");
    }

    private DBUtil() {}

    /**
     * Overrides the JDBC connection details at runtime.
     */
    public static void configure(String url, String username, String password) {
        dbUrl      = url;
        dbUsername = username;
        dbPassword = password;
        log.info("DBUtil configured with URL: {}", url);
    }

    // ==================== Connection ====================

    private static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(dbUrl, dbUsername, dbPassword);
    }

    // ==================== Query Helpers ====================

    /**
     * Executes a SELECT query and returns the result as a list of rows,
     * each row being a map of column-name → value.
     */
    public static List<Map<String, Object>> query(String sql, Object... params) {
        log.debug("DB query: {}", sql);
        List<Map<String, Object>> results = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = buildStatement(conn, sql, params);
             ResultSet rs = stmt.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            int cols = meta.getColumnCount();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= cols; i++) {
                    row.put(meta.getColumnLabel(i), rs.getObject(i));
                }
                results.add(row);
            }
        } catch (SQLException e) {
            throw new FrameworkException("DB query failed: " + sql, e);
        }
        return results;
    }

    /**
     * Returns the integer value from the first column of the first row.
     * Useful for {@code COUNT(*)} queries.
     */
    public static int countRows(String sql, Object... params) {
        List<Map<String, Object>> rows = query(sql, params);
        if (rows.isEmpty()) return 0;
        Object value = rows.get(0).values().iterator().next();
        return value == null ? 0 : ((Number) value).intValue();
    }

    /**
     * Executes a DML statement (INSERT / UPDATE / DELETE) and returns the affected row count.
     */
    public static int execute(String sql, Object... params) {
        log.debug("DB execute: {}", sql);
        try (Connection conn = getConnection();
             PreparedStatement stmt = buildStatement(conn, sql, params)) {
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new FrameworkException("DB execute failed: " + sql, e);
        }
    }

    // ==================== Assertion Helpers ====================

    /**
     * Asserts that the given SELECT query returns at least one row.
     *
     * @throws AssertionError if no rows are found
     */
    public static void assertRowExists(String sql, Object... params) {
        List<Map<String, Object>> rows = query(sql, params);
        if (rows.isEmpty()) {
            throw new AssertionError("Expected at least one DB row for query: " + sql);
        }
        log.debug("assertRowExists passed – {} row(s) found", rows.size());
    }

    /**
     * Asserts that the given SELECT query returns no rows.
     *
     * @throws AssertionError if any row is found
     */
    public static void assertRowNotExists(String sql, Object... params) {
        List<Map<String, Object>> rows = query(sql, params);
        if (!rows.isEmpty()) {
            throw new AssertionError("Expected no DB rows but found " + rows.size() + " for query: " + sql);
        }
    }

    /**
     * Asserts the exact number of rows returned by the query.
     */
    public static void assertRowCount(String countSql, int expectedCount, Object... params) {
        int actual = countRows(countSql, params);
        if (actual != expectedCount) {
            throw new AssertionError(String.format(
                    "Expected %d row(s) but got %d for query: %s", expectedCount, actual, countSql));
        }
        log.debug("assertRowCount({}) passed", expectedCount);
    }

    /**
     * Asserts that a specific column value equals the expected value in the first result row.
     */
    public static void assertColumnValue(String sql, String columnName, Object expectedValue, Object... params) {
        List<Map<String, Object>> rows = query(sql, params);
        if (rows.isEmpty()) {
            throw new AssertionError("No rows returned by query: " + sql);
        }
        Object actual = rows.get(0).get(columnName);
        if (!expectedValue.equals(actual)) {
            throw new AssertionError(String.format(
                    "Column '%s': expected '%s' but got '%s'", columnName, expectedValue, actual));
        }
    }

    // ==================== Private Helpers ====================

    private static PreparedStatement buildStatement(Connection conn, String sql, Object[] params)
            throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            stmt.setObject(i + 1, params[i]);
        }
        return stmt;
    }
}
