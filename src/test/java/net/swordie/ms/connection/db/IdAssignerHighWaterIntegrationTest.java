package net.swordie.ms.connection.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.swordie.ms.client.character.items.Item;
import net.swordie.orm.connection.HikariCPDataSource;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;
import java.util.UUID;

import static org.junit.Assert.assertEquals;

/**
 * The item id high-water on a database of its own: a swordie_heroic_test_boot_* schema of the disposable test database
 * (HEROIC_TEST_JDBC_URL). It starts with items (highest id 41) and the receipt tables the high-water reads, empty.
 */
public class IdAssignerHighWaterIntegrationTest {
    /** Hex digits of a run's own schema name (MySQL names are at most 64 characters). */
    private static final int SCHEMA_ID_LENGTH = 12;

    private String baseUrl;
    private String schema;
    private Properties credentials;
    private Field poolField;
    private Object previous;
    private HikariDataSource pool;

    @Before
    public void schema() throws Exception {
        baseUrl = System.getenv("HEROIC_TEST_JDBC_URL");
        Assume.assumeTrue("Disposable JDBC required", baseUrl != null);
        if (!baseUrl.matches(
                "jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):[0-9]+/swordie_heroic_test_[a-zA-Z0-9_]+(?:\\?.*)?")) {
            throw new IllegalArgumentException("Disposable local database only");
        }
        credentials = new Properties();
        credentials.setProperty("user", Objects.requireNonNull(System.getenv("HEROIC_TEST_JDBC_USER")));
        credentials.setProperty("password", Objects.requireNonNull(System.getenv("HEROIC_TEST_JDBC_PASSWORD")));
        credentials.setProperty("allowPublicKeyRetrieval", "true");
        credentials.setProperty("useSSL", "false");
        String id = UUID.randomUUID().toString().replace("-", "").substring(0, SCHEMA_ID_LENGTH);
        schema = "swordie_heroic_test_boot_ids_" + id;
        try (var c = DriverManager.getConnection(baseUrl, credentials); var s = c.createStatement()) {
            s.execute("CREATE DATABASE " + schema);
        }
        sql("CREATE TABLE items (id BIGINT NOT NULL PRIMARY KEY)",
                "INSERT INTO items VALUES (41)",
                "CREATE TABLE heroic_crystal_sales (item_id BIGINT NOT NULL PRIMARY KEY)",
                "CREATE TABLE heroic_rp_purchase_items (item_id BIGINT NOT NULL PRIMARY KEY)",
                "CREATE TABLE heroic_collection_box_states (item_serial BIGINT NOT NULL PRIMARY KEY)",
                "CREATE TABLE heroic_cash_purchase_items (item_id BIGINT NOT NULL PRIMARY KEY)");
        var cfg = new HikariConfig();
        cfg.setJdbcUrl(schemaUrl());
        cfg.setUsername(credentials.getProperty("user"));
        cfg.setPassword(credentials.getProperty("password"));
        cfg.addDataSourceProperty("allowPublicKeyRetrieval", "true");
        cfg.addDataSourceProperty("useSSL", "false");
        cfg.setAutoCommit(false); // as HikariCPDataSource
        cfg.setMaximumPoolSize(1);
        poolField = HikariCPDataSource.class.getDeclaredField("ds");
        poolField.setAccessible(true);
        previous = poolField.get(null);
        pool = new HikariDataSource(cfg);
        poolField.set(null, pool);
    }

    @After
    public void drop() throws Exception {
        if (poolField != null) {
            poolField.set(null, previous);
        }
        if (pool != null) {
            pool.close();
        }
        if (schema != null && credentials != null) {
            try (var c = DriverManager.getConnection(baseUrl, credentials); var s = c.createStatement()) {
                s.execute("DROP DATABASE IF EXISTS " + schema);
            }
        }
    }

    @Test
    public void idsStartAboveItemsWhenThereAreNoReceipts() {
        assertEquals(42, nextId());
    }

    @Test
    public void idsStartAboveTheRewardPointPurchaseReceipts() throws Exception {
        sql("INSERT INTO heroic_rp_purchase_items VALUES (60)");
        assertEquals(61, nextId());
    }

    /** A used-up NX item has left items, but its purchase receipt keeps the id: a restart doesn't hand it out again. */
    @Test
    public void aConsumedNxItemsIdIsNotReusedAfterARestart() throws Exception {
        sql("INSERT INTO heroic_cash_purchase_items VALUES (77)");
        assertEquals(78, nextId());
    }

    /** A database without the receipt tables (started without its migrations) still starts, above items. */
    @Test
    public void missingReceiptTablesAreSkipped() throws Exception {
        sql("DROP TABLE heroic_crystal_sales", "DROP TABLE heroic_cash_purchase_items");
        assertEquals(42, nextId());
    }

    private long nextId() {
        var item = new Item();
        new IdAssigner<Item>(Item.class).assignId(item);
        return item.getId();
    }

    private String schemaUrl() {
        return baseUrl.replaceFirst("/swordie_heroic_test_[a-zA-Z0-9_]+", "/" + schema);
    }

    private void sql(String... statements) throws SQLException {
        try (var c = DriverManager.getConnection(schemaUrl(), credentials); var s = c.createStatement()) {
            for (String statement : statements) {
                s.execute(statement);
            }
        }
    }
}
