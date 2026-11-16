package net.swordie.orm.connection;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.swordie.ms.EnvOverrides;
import net.swordie.orm.migration.DatabaseSetup;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class HikariCPDataSource {


    private static HikariConfig config = new HikariConfig();
    private static HikariDataSource ds;

    public static void init() {
        Properties db = loadSettings();
        config.setJdbcUrl(require(db, "url"));
        config.setUsername(require(db, "username"));
        config.setPassword(db.getProperty("password", ""));
        config.setLeakDetectionThreshold(1000 * 15);
        config.setMaximumPoolSize(50);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useSSL", "false");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");
        config.addDataSourceProperty("autoReconnect", "false");
        config.addDataSourceProperty("allowPublicKeyRetrieval", "true");
        config.setAutoCommit(false);
        DatabaseSetup.createIfMissing(config.getJdbcUrl(), login());
        ds = new HikariDataSource(config);
    }

    /** database.properties' keys (url, username, password) */
    private static final String[] KEYS = {"url", "username", "password"};
    /** the url's parts, for setting it from the environment piece by piece */
    private static final String[] URL_PARTS = {"host", "port", "name"};
    private static final String DEFAULT_PORT = "3306";

    /**
     * Connection settings from database.properties in the server folder (see database.properties.example). Each key
     * can also come from the environment (SWORDIE_DB_URL, SWORDIE_DB_USERNAME, SWORDIE_DB_PASSWORD, or the url as
     * SWORDIE_DB_HOST / SWORDIE_DB_PORT / SWORDIE_DB_NAME), which then wins; with those the file isn't needed.
     */
    public static Properties loadSettings() {
        Properties props = new Properties();
        Path file = Path.of(net.swordie.ms.ServerConstants.DIR, "database.properties");
        if (Files.isRegularFile(file)) {
            try (InputStream in = new FileInputStream(file.toFile())) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + file, e);
            }
        }
        applyEnvironment(props, System::getenv);
        if (props.isEmpty()) {
            throw new IllegalStateException("Missing " + file + ": copy database.properties.example and fill it in"
                    + " (or set SWORDIE_DB_URL / SWORDIE_DB_HOST, SWORDIE_DB_USERNAME and SWORDIE_DB_PASSWORD)");
        }
        return props;
    }

    /** Puts the environment's database settings over the file's (see {@link #loadSettings()}). */
    static void applyEnvironment(Properties props, java.util.function.Function<String, String> env) {
        String host = EnvOverrides.get(EnvOverrides.DB_PREFIX, URL_PARTS[0], env);
        if (host != null) {
            String port = EnvOverrides.get(EnvOverrides.DB_PREFIX, URL_PARTS[1], env);
            String name = EnvOverrides.get(EnvOverrides.DB_PREFIX, URL_PARTS[2], env);
            if (name == null) {
                throw new IllegalStateException(EnvOverrides.name(EnvOverrides.DB_PREFIX, URL_PARTS[0]) + " is set but "
                        + EnvOverrides.name(EnvOverrides.DB_PREFIX, URL_PARTS[2]) + " (the database name) isn't");
            }
            props.setProperty(KEYS[0], "jdbc:mysql://" + host + ":" + (port == null ? DEFAULT_PORT : port) + "/" + name);
        }
        for (String key : KEYS) {
            String value = EnvOverrides.get(EnvOverrides.DB_PREFIX, key, env);
            if (value != null) {
                props.setProperty(key, value);
            }
        }
    }

    private static String require(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("database.properties has no " + key);
        }
        return value.trim();
    }

    public static Connection getConnection() throws SQLException {
        return ds.getConnection();
    }

    /** A connection outside the pool, for work that changes its session (setting up a new database). */
    public static Connection openUnpooled() throws SQLException {
        return DriverManager.getConnection(config.getJdbcUrl(), login());
    }

    private static Properties login() {
        Properties login = new Properties();
        login.putAll(config.getDataSourceProperties());
        login.setProperty("user", config.getUsername());
        login.setProperty("password", config.getPassword());
        return login;
    }

    private HikariCPDataSource(){}
}
