package com.framework.util;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Utility for reading CSV test data files from the classpath.
 *
 * <p>The first row of the CSV is expected to be the header row.
 *
 * <p>Example CSV (users.csv):
 * <pre>
 *   name,email,role
 *   Alice,alice@example.com,admin
 *   Bob,bob@example.com,user
 * </pre>
 *
 * <p>Usage:
 * <pre>
 *   List&lt;Map&lt;String, String&gt;&gt; rows = CsvDataReader.read("data/users.csv");
 * </pre>
 */
public final class CsvDataReader {

    private static final Logger log = LoggerFactory.getLogger(CsvDataReader.class);

    private CsvDataReader() {}

    /**
     * Reads a CSV resource from the classpath and returns rows as maps (header → value).
     */
    public static List<Map<String, String>> read(String resourcePath) {
        log.debug("Reading CSV: {}", resourcePath);
        try (InputStream is = CsvDataReader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new FrameworkException("CSV resource not found: " + resourcePath);
            }
            try (CSVReader reader = new CSVReaderBuilder(
                    new InputStreamReader(is, StandardCharsets.UTF_8)).build()) {

                List<String[]> allRows = reader.readAll();
                if (allRows.isEmpty()) {
                    return List.of();
                }

                String[] headers = allRows.get(0);
                List<Map<String, String>> result = new ArrayList<>();

                for (int i = 1; i < allRows.size(); i++) {
                    String[] row = allRows.get(i);
                    Map<String, String> rowMap = new HashMap<>();
                    for (int j = 0; j < headers.length; j++) {
                        rowMap.put(headers[j].trim(), j < row.length ? row[j].trim() : "");
                    }
                    result.add(rowMap);
                }
                log.debug("Loaded {} data rows from {}", result.size(), resourcePath);
                return result;
            }
        } catch (FrameworkException fe) {
            throw fe;
        } catch (Exception e) {
            throw new FrameworkException("Failed to read CSV: " + resourcePath, e);
        }
    }

    /**
     * Reads CSV data and converts it to a TestNG DataProvider 2D array.
     */
    public static Object[][] toDataProvider(String resourcePath) {
        List<Map<String, String>> rows = read(resourcePath);
        Object[][] data = new Object[rows.size()][1];
        for (int i = 0; i < rows.size(); i++) {
            data[i][0] = rows.get(i);
        }
        return data;
    }
}
