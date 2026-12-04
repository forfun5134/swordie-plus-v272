package net.swordie.orm.dao

import java.sql.Connection
import java.sql.SQLException

/** Authoritative per-character rental/cooldown, including a recoverable free-travel reservation. */
class WorldMapTravelDao {

    /** @param pendingFreeAt a free travel that was begun but not finished, so it can be recovered */
    @JvmRecord
    data class State(
        val rentalUntil: Long,
        val nextFreeAt: Long,
        val fromField: Int,
        val toField: Int,
        val pendingFreeAt: Long,
    )

    @Throws(SQLException::class)
    fun read(c: Connection, characterId: Int): State {
        c.prepareStatement(
            "SELECT rental_until,next_free_at,from_field,to_field,pending_free_at" +
                " FROM heroic_world_map_travel WHERE character_id=?"
        ).use { s ->
            s.setInt(1, characterId)
            s.executeQuery().use { r ->
                return if (r.next()) {
                    State(r.getLong(1), r.getLong(2), r.getInt(3), r.getInt(4), r.getLong(5))
                } else {
                    State(0, 0, 0, 0, 0)
                }
            }
        }
    }

    @Throws(SQLException::class)
    fun save(c: Connection, characterId: Int, state: State) {
        c.prepareStatement(
            "INSERT INTO heroic_world_map_travel(character_id,rental_until,next_free_at,from_field,to_field," +
                "pending_free_at) VALUES(?,?,?,?,?,?) ON DUPLICATE KEY UPDATE rental_until=?,next_free_at=?," +
                "from_field=?,to_field=?,pending_free_at=?"
        ).use { s ->
            s.setInt(1, characterId)
            for (offset in intArrayOf(2, 7)) {
                s.setLong(offset, state.rentalUntil)
                s.setLong(offset + 1, state.nextFreeAt)
                s.setInt(offset + 2, state.fromField)
                s.setInt(offset + 3, state.toField)
                s.setLong(offset + 4, state.pendingFreeAt)
            }
            s.executeUpdate()
        }
    }
}
