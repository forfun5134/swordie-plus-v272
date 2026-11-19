package net.swordie.ms.world.mesomarket;

import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** Runs on the disposable database: the Meso Market's migration makes both tables with their keys. */
public class MesoMarketMigrationIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final List<String> ORDER_COLUMNS = List.of("id", "char_id", "user_id", "world_id", "buy", "price",
            "units", "traded", "paid", "state", "created", "day");
    private static final List<String> TRADE_COLUMNS = List.of("id", "world_id", "price", "units", "by_server", "at");

    @Test
    public void theMigrationMakesBothTablesWithTheirColumnsAndKeys() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + MesoMarket.TRADES, "DROP TABLE IF EXISTS " + MesoMarket.ORDERS);
        db.migrate(MesoMarket.MIGRATION);

        assertEquals(ORDER_COLUMNS, columns(MesoMarket.ORDERS));
        assertEquals(TRADE_COLUMNS, columns(MesoMarket.TRADES));
        assertEquals(1, keys(MesoMarket.ORDERS, "meso_market_char"));
        assertEquals(1, keys(MesoMarket.ORDERS, "meso_market_book"));
        assertEquals(1, keys(MesoMarket.TRADES, "meso_market_trades_world"));
    }

    @Test
    public void runningTheMigrationAgainChangesNothing() throws Exception {
        db.migrate(MesoMarket.MIGRATION);
        db.sql("DELETE FROM " + MesoMarket.TRADES,
                "INSERT INTO " + MesoMarket.TRADES + " (world_id, price, units, by_server, at) VALUES (1, 1000, 1, 0, 1)");
        db.migrate(MesoMarket.MIGRATION);

        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + MesoMarket.TRADES));
        db.sql("DELETE FROM " + MesoMarket.TRADES);
    }

    private List<String> columns(String table) throws Exception {
        try (var con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE "
                    + "TABLE_SCHEMA = DATABASE() AND TABLE_NAME = '" + table + "' ORDER BY ORDINAL_POSITION").stream()
                    .map(row -> (String) row.get(0)).toList();
        }
    }

    private long keys(String table, String key) throws Exception {
        return db.scalar("SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS WHERE "
                + "TABLE_SCHEMA = DATABASE() AND TABLE_NAME = '" + table + "' AND INDEX_NAME = '" + key + "'");
    }
}
