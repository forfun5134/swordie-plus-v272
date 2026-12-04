package net.swordie.orm.dao

import java.sql.Connection
import java.sql.SQLException

/** Caller holds the account/world transaction scope while changing counters. */
class PowerCrystalSaleDao {

    /** @param slot   the weekly slot (the window sells up to five) */
    /** @param value  the crystal's full value before the sale */
    @JvmRecord
    data class Weekly(val slot: Int, val value: Long)

    /** @param worldSold how many crystals the account sold in this world this week */
    @JvmRecord
    data class State(val worldSold: Int, val weeklies: List<Weekly>) {

        /** the list is copied, as the caller may still hold on to the one it read */
        init {
            @Suppress("NAME_SHADOWING")
            val weeklies = java.util.List.copyOf(weeklies)
        }
    }

    @Throws(SQLException::class)
    fun read(c: Connection, user: Int, world: Int, character: Int, week: String): State {
        var sold = 0
        val values = ArrayList<Weekly>()
        c.prepareStatement(
            "SELECT sold FROM heroic_crystal_world WHERE user_id=? AND world_id=? AND week_key=?"
        ).use { s ->
            s.setInt(1, user)
            s.setInt(2, world)
            s.setString(3, week)
            s.executeQuery().use { r -> if (r.next()) sold = r.getInt(1) }
        }
        c.prepareStatement(
            "SELECT slot_no,full_value FROM heroic_crystal_weeklies WHERE character_id=? AND week_key=?" +
                " ORDER BY full_value,slot_no"
        ).use { s ->
            s.setInt(1, character)
            s.setString(2, week)
            s.executeQuery().use { r -> while (r.next()) values.add(Weekly(r.getInt(1), r.getLong(2))) }
        }
        return State(sold, values)
    }

    @Throws(SQLException::class)
    fun sold(c: Connection, item: Long): Boolean {
        c.prepareStatement("SELECT item_id FROM heroic_crystal_sales WHERE item_id=?").use { s ->
            s.setLong(1, item)
            s.executeQuery().use { r -> return r.next() }
        }
    }

    /**
     * Records one sale.
     *
     * @param replacement a sale that replaces an earlier one, so the world counter stays and the weekly takes the
     *                    first slot
     */
    @Throws(SQLException::class)
    fun record(
        c: Connection,
        user: Int,
        world: Int,
        character: Int,
        week: String,
        kind: String,
        item: Long,
        value: Long,
        paid: Long,
        replacement: Boolean,
        state: State,
    ) {
        if (!replacement) {
            c.prepareStatement(
                "INSERT INTO heroic_crystal_world(user_id,world_id,week_key,sold) VALUES(?,?,?,1)" +
                    " ON DUPLICATE KEY UPDATE sold=sold+1"
            ).use { s ->
                s.setInt(1, user)
                s.setInt(2, world)
                s.setString(3, week)
                s.executeUpdate()
            }
        }
        if (kind == "WEEKLY") {
            val slot = if (replacement) state.weeklies.first().slot else state.weeklies.size + 1
            c.prepareStatement(
                "INSERT INTO heroic_crystal_weeklies(character_id,week_key,slot_no,full_value,item_id)" +
                    " VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE full_value=VALUES(full_value),item_id=VALUES(item_id)"
            ).use { s ->
                s.setInt(1, character)
                s.setString(2, week)
                s.setInt(3, slot)
                s.setLong(4, value)
                s.setLong(5, item)
                s.executeUpdate()
            }
        }
        c.prepareStatement(
            "INSERT INTO heroic_crystal_sales(item_id,user_id,world_id,character_id,week_key,kind,full_value," +
                "paid,replacement) VALUES(?,?,?,?,?,?,?,?,?)"
        ).use { s ->
            s.setLong(1, item)
            s.setInt(2, user)
            s.setInt(3, world)
            s.setInt(4, character)
            s.setString(5, week)
            s.setString(6, kind)
            s.setLong(7, value)
            s.setLong(8, paid)
            s.setBoolean(9, replacement)
            s.executeUpdate()
        }
    }
}
