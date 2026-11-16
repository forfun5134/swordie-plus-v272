package net.swordie.ms.connection.db;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.world.auction.AuctionItem;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class IdAssigner<T extends Saveable> implements SworDao<Long> {

    /** tables holding item ids, and their id column */
    private static final Map<String, String> ITEM_ID_SOURCES = Map.of(ItemDao.TABLE, "id",
            "heroic_crystal_sales", "item_id", "heroic_rp_purchase_items", "item_id",
            "heroic_cash_purchase_items", "item_id", "heroic_collection_box_states", "item_serial");

    private long id;

    private long getCurrentHighestId(Class clazz) {
        String tableName;
        if (clazz == Item.class) {
            return itemHighWater();
        } else if (clazz == CashItemInfo.class) {
            tableName = CashItemInfoDao.TABLE;
        } else if (clazz == AuctionItem.class) {
            tableName = AuctionItemDao.TABLE;
        } else if (clazz == MatrixRecord.class) {
            tableName = MatrixRecordDao.TABLE;
        } else if (clazz == Familiar.class) {
            tableName = FamiliarDao.TABLE_F;
        } else {
            throw new UnsupportedOperationException("Unhandled self-managed id class " + clazz);
        }

        var list = DatabaseManager.executeSelect(this, String.format("SELECT * FROM %s a ORDER BY id DESC LIMIT 1", tableName), "a");

        return list.size() > 0 ? (long) list.get(0) : -1;
    }

    /**
     * The highest item id in items and in the receipt tables: sale receipts outlive consumed items, and reusing their
     * ids after a restart would make a different item look like a replay. Only the tables this database has are read,
     * so a server started without its migrations still starts.
     */
    private static long itemHighWater() {
        try (var con = HikariCPDataSource.getConnection()) {
            Set<String> tables = new HashSet<>();
            try (var ps = con.prepareStatement(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()");
                 var rs = ps.executeQuery()) {
                while (rs.next()) {
                    tables.add(rs.getString(1).toLowerCase(Locale.ROOT));
                }
            }
            long highest = -1;
            for (var source : ITEM_ID_SOURCES.entrySet()) {
                if (!tables.contains(source.getKey())) {
                    continue;
                }
                try (var st = con.createStatement();
                     var rs = st.executeQuery("SELECT MAX(" + source.getValue() + ") FROM " + source.getKey())) {
                    if (rs.next() && rs.getObject(1) != null) {
                        highest = Math.max(highest, rs.getLong(1));
                    }
                }
            }
            return highest;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot read the item id high-water", e);
        }
    }

    public IdAssigner(Class clazz) {
        // never hand out 0: MySQL stores an explicit 0 in an AUTO_INCREMENT column as the next counter value, so that
        // row would land on an id this assigner gives out later (duplicate key on the later insert)
        id = Math.max(1, 1 + getCurrentHighestId(clazz));
    }

    public synchronized void assignId(T obj) {
        obj.setId(id++);
    }

    @Override
    public Long fromResultSet(ResultSet resultSet, String alias) {
        try {
            return resultSet.getLong("id");
        } catch (SQLException e) {
            // a wrong start would hand out ids that are already taken
            throw new DatabaseException("Could not read the highest id", e);
        }
    }
}
