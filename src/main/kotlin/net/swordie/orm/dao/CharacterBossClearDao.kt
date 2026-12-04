package net.swordie.orm.dao

import java.sql.Connection
import java.sql.SQLException

/** Uses the caller's transaction. No account cooldowns are read or migrated. */
class CharacterBossClearDao {

    @Throws(SQLException::class)
    fun blockedUntil(c: Connection, character: Int, group: String): Long {
        c.prepareStatement(
            "SELECT MAX(until_time) FROM (SELECT reset_at until_time FROM heroic_boss_clears" +
                " WHERE character_id=? AND reset_group=? UNION ALL SELECT entry_until FROM heroic_boss_entries" +
                " WHERE character_id=? AND reset_group=?) limits"
        ).use { s ->
            s.setInt(1, character)
            s.setString(2, group)
            s.setInt(3, character)
            s.setString(4, group)
            s.executeQuery().use { r -> return if (r.next()) r.getLong(1) else 0L }
        }
    }

    /** @return whether the clear was recorded (a clear already there for the period is not) */
    @Throws(SQLException::class)
    fun record(c: Connection, character: Int, group: String, period: String, reset: Long): Boolean {
        c.prepareStatement(
            "INSERT IGNORE INTO heroic_boss_clears(character_id,reset_group,period_key,reset_at) VALUES(?,?,?,?)"
        ).use { s ->
            s.setInt(1, character)
            s.setString(2, group)
            s.setString(3, period)
            s.setLong(4, reset)
            return s.executeUpdate() == 1
        }
    }

    /** @param until when the entry period ends; an earlier value already stored is kept */
    @Throws(SQLException::class)
    fun entry(c: Connection, character: Int, group: String, until: Long) {
        c.prepareStatement(
            "INSERT INTO heroic_boss_entries(character_id,reset_group,entry_until) VALUES(?,?,?)" +
                " ON DUPLICATE KEY UPDATE entry_until=GREATEST(entry_until,VALUES(entry_until))"
        ).use { s ->
            s.setInt(1, character)
            s.setString(2, group)
            s.setLong(3, until)
            s.executeUpdate()
        }
    }

    @Throws(SQLException::class)
    fun reset(c: Connection, character: Int) {
        for (table in arrayOf("heroic_boss_clears", "heroic_boss_entries")) {
            c.prepareStatement("DELETE FROM $table WHERE character_id=?").use { s ->
                s.setInt(1, character)
                s.executeUpdate()
            }
        }
    }
}
