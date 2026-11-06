package prelovedbooks;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

/**
 * Class Koneksi — konfigurasi koneksi JDBC ke database prelovedbooks (MySQL/MariaDB).
 *
 * Urutan prioritas konfigurasi:
 * 1. Environment variables: PRELOVED_DB_URL / DB_URL, PRELOVED_DB_USER / DB_USER,
 *    PRELOVED_DB_PASSWORD / DB_PASSWORD
 * 2. File lokal db.local.properties (di working directory atau parent directory)
 * 3. Nilai default: jdbc:mysql://localhost:3306/prelovedbooks, root, password kosong
 *
 * Menyediakan {@link #getConnection()} (kompatibel dengan pemanggil tanpa
 * try-with-resources) dan {@link #newConnection()} untuk operasi transaksional
 * yang dikelola dengan try-with-resources.
 */
public class Koneksi {

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/prelovedbooks";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String LOCAL_CONFIG_NAME = "db.local.properties";

    private static Connection conn;

    /** Membuka koneksi baru yang aman ditutup oleh caller via try-with-resources. */
    public static Connection newConnection() throws SQLException {
        Properties props = loadLocalProperties();
        String url = resolveSetting(props, "db.url", DEFAULT_URL, false,
                "PRELOVED_DB_URL", "DB_URL");
        String user = resolveSetting(props, "db.user", DEFAULT_USER, false,
                "PRELOVED_DB_USER", "DB_USER");
        String password = resolveSetting(props, "db.password", DEFAULT_PASSWORD, true,
                "PRELOVED_DB_PASSWORD", "DB_PASSWORD");
        return DriverManager.getConnection(url, user, password);
    }

    /** Mengembalikan koneksi bersama; otomatis dibuka ulang bila belum ada atau tertutup. */
    public static Connection getConnection() {
        try {
            if (conn == null || conn.isClosed()) {
                conn = newConnection();
            }
        } catch (SQLException e) {
            System.err.println("Koneksi gagal: " + e.getMessage());
            return null;
        }
        return conn;
    }

    private static Properties loadLocalProperties() {
        Properties props = new Properties();
        Path configPath = findLocalConfig();
        if (configPath == null) {
            return props;
        }
        try (InputStream in = Files.newInputStream(configPath)) {
            props.load(in);
        } catch (IOException e) {
            System.err.println("Gagal membaca " + configPath + ": " + e.getMessage());
        }
        return props;
    }

    private static Path findLocalConfig() {
        Path direct = Path.of(LOCAL_CONFIG_NAME);
        if (Files.isRegularFile(direct)) {
            return direct;
        }
        Path parent = Path.of("..", LOCAL_CONFIG_NAME);
        if (Files.isRegularFile(parent)) {
            return parent;
        }
        return null;
    }

    private static String resolveSetting(Properties props, String propKey, String defaultVal,
            boolean allowEmpty, String... envKeys) {
        Map<String, String> env = System.getenv();
        for (String envKey : envKeys) {
            if (env.containsKey(envKey)) {
                String val = env.get(envKey);
                if (val != null && (allowEmpty || !val.trim().isEmpty())) {
                    return allowEmpty ? val : val.trim();
                }
            }
        }
        if (props.containsKey(propKey)) {
            String val = props.getProperty(propKey);
            if (val != null && (allowEmpty || !val.trim().isEmpty())) {
                return allowEmpty ? val : val.trim();
            }
        }
        return defaultVal;
    }
}
