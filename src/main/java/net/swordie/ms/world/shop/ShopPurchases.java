package net.swordie.ms.world.shop;

import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * How many of each stocked NPC shop row a character bought today (table shop_purchases, migration V341). A row's stock
 * is what the shop still sells that character: the listed stock less what they bought, kept across visits and back to
 * full at the daily reset.
 */
public final class ShopPurchases {

    private static final Logger log = LogManager.getLogger(ShopPurchases.class);

    interface Store {
        /** @return item id to the amount bought at this shop on that reset day, or null when it couldn't be read */
        Map<Integer, Long> load(int charId, int shopId, LocalDate day);

        /** @return whether the purchase was saved, counted from 0 when the row's last one was on an earlier day */
        boolean add(int charId, int shopId, int itemId, long quantity, LocalDate day);
    }

    private static volatile Store store = new DbStore();

    private ShopPurchases() {
    }

    static Store setStore(Store newStore) {
        Store old = store;
        store = newStore;
        return old;
    }

    /** @return what the character bought of this shop's stocked rows, by item id (empty when it can't be read) */
    public static Map<Integer, Long> bought(int charId, NpcShopDlg nsd) {
        if (nsd == null || nsd.getItems().stream().noneMatch(ShopPurchases::stocked)) {
            return Map.of();
        }
        Map<Integer, Long> bought = store.load(charId, nsd.getShopID(), ResetClock.today());
        return bought == null ? Map.of() : bought;
    }

    /** @return how many of this row the character bought, or -1 when it couldn't be read */
    public static long bought(int charId, int shopId, NpcShopItem nsi) {
        if (!stocked(nsi)) {
            return 0;
        }
        Map<Integer, Long> bought = store.load(charId, shopId, ResetClock.today());
        return bought == null ? -1 : bought.getOrDefault(nsi.getItemID(), 0L);
    }

    public static boolean record(int charId, int shopId, NpcShopItem nsi, int quantity) {
        return !stocked(nsi) || store.add(charId, shopId, nsi.getItemID(), quantity, ResetClock.today());
    }

    static boolean stocked(NpcShopItem nsi) {
        return nsi != null && !nsi.isBuyBack() && nsi.getBuyLimit() > 0;
    }

    private static final class DbStore implements Store {

        @Override
        public Map<Integer, Long> load(int charId, int shopId, LocalDate day) {
            try (Connection con = HikariCPDataSource.getConnection()) {
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT itemid, bought FROM shop_purchases WHERE charid = ? AND shopid = ? AND day = ?")) {
                    ps.setInt(1, charId);
                    ps.setInt(2, shopId);
                    ps.setObject(3, day);
                    Map<Integer, Long> bought = new HashMap<>();
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            bought.put(rs.getInt(1), rs.getLong(2));
                        }
                    } finally {
                        con.commit();
                    }
                    return bought;
                }
            } catch (Exception e) {
                log.error("Could not read the purchases of character {} at shop {}", charId, shopId, e);
                return null;
            }
        }

        @Override
        public boolean add(int charId, int shopId, int itemId, long quantity, LocalDate day) {
            try (Connection con = HikariCPDataSource.getConnection()) {
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO shop_purchases (charid, shopid, itemid, "
                        + "bought, day) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                        + "bought = IF(day = VALUES(day), bought + VALUES(bought), VALUES(bought)), day = VALUES(day)")) {
                    ps.setInt(1, charId);
                    ps.setInt(2, shopId);
                    ps.setInt(3, itemId);
                    ps.setLong(4, quantity);
                    ps.setObject(5, day);
                    ps.executeUpdate();
                    con.commit();
                    return true;
                }
            } catch (Exception e) {
                log.error("Could not save a purchase of {} x{} by character {} at shop {}", itemId, quantity, charId,
                        shopId, e);
                return false;
            }
        }
    }
}
