package net.swordie.ms.connection.db

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord
import net.swordie.ms.life.Familiar
import net.swordie.ms.world.auction.AuctionItem
import net.swordie.ms.world.shop.cashshop.CashItemInfo
import net.swordie.orm.connection.HikariCPDataSource
import net.swordie.orm.dao.AuctionItemDao
import net.swordie.orm.dao.CashItemInfoDao
import net.swordie.orm.dao.FamiliarDao
import net.swordie.orm.dao.ItemDao
import net.swordie.orm.dao.MatrixRecordDao
import net.swordie.orm.dao.SworDao
import java.sql.ResultSet
import java.sql.SQLException
import java.util.Locale

/**
 * Hands out the ids of the entities whose ids the server itself must know before the row exists (items, familiars,
 * cash shop items, matrix records): it reads the highest id at start and counts up from there.
 *
 * The id is never 0: MySQL stores an explicit 0 in an AUTO_INCREMENT column as "the next value", so such a row would
 * land on an id this assigner gives out later.
 */
class IdAssigner<T : Saveable>(clazz: Class<*>) : SworDao<Long> {

    private var id: Long

    init {
        id = maxOf(1L, 1 + getCurrentHighestId(clazz))
    }

    private fun getCurrentHighestId(clazz: Class<*>): Long {
        val tableName = when (clazz) {
            Item::class.java -> return itemHighWater()
            CashItemInfo::class.java -> CashItemInfoDao.TABLE
            AuctionItem::class.java -> AuctionItemDao.TABLE
            MatrixRecord::class.java -> MatrixRecordDao.TABLE
            Familiar::class.java -> FamiliarDao.TABLE_F
            else -> throw UnsupportedOperationException("Unhandled self-managed id class $clazz")
        }
        val list = DatabaseManager.executeSelect(this, String.format("SELECT * FROM %s a ORDER BY id DESC LIMIT 1", tableName), "a")
        return if (list.isNotEmpty()) list[0]!! else -1
    }

    @Synchronized
    fun assignId(obj: T) {
        obj.setId(id++)
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): Long? = try {
        resultSet.getLong("id")
    } catch (e: SQLException) {
        // a wrong start would hand out ids that are already taken
        throw DatabaseException("Could not read the highest id", e)
    }

    companion object {

        /** tables holding item ids, and their id column */
        private val ITEM_ID_SOURCES: Map<String, String> = mapOf(
            ItemDao.TABLE to "id",
            "heroic_crystal_sales" to "item_id",
            "heroic_rp_purchase_items" to "item_id",
            "heroic_cash_purchase_items" to "item_id",
            "heroic_collection_box_states" to "item_serial",
        )

        /**
         * The highest item id in items and in the receipt tables: sale receipts outlive consumed items, and reusing
         * their ids after a restart would make a different item look like a replay. Only the tables this database has
         * are read, so a server started without its migrations still starts.
         */
        private fun itemHighWater(): Long {
            HikariCPDataSource.getConnection().use { con ->
                val tables = HashSet<String>()
                con.prepareStatement(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()",
                ).use { ps ->
                    ps.executeQuery().use { rs ->
                        while (rs.next()) {
                            tables.add(rs.getString(1).lowercase(Locale.ROOT))
                        }
                    }
                }
                var highest = -1L
                for ((table, column) in ITEM_ID_SOURCES) {
                    if (!tables.contains(table)) {
                        continue
                    }
                    con.createStatement().use { st ->
                        st.executeQuery("SELECT MAX($column) FROM $table").use { rs ->
                            if (rs.next() && rs.getObject(1) != null) {
                                highest = maxOf(highest, rs.getLong(1))
                            }
                        }
                    }
                }
                return highest
            }
        }
    }
}
