package net.swordie.ms.world.settings

import net.swordie.ms.world.WorldConfig
import net.swordie.ms.world.WorldType
import org.json.JSONException
import org.json.JSONObject
import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException
import java.sql.Statement
import java.sql.Timestamp
import java.time.Instant

/**
 * The game-settings presets a server's admins saved themselves, kept apart from the built-in ones in the code so an
 * update never changes them. Each holds a world's settings as key -> saved text, as world_feature_values has them.
 * Every method works in its caller's transaction and never commits.
 */
object UserPresetStore {

    const val TABLE: String = "user_presets"

    const val MIGRATION: String = "V349_User_Presets.sql"

    const val MAX_PRESETS: Int = 50

    const val MAX_NAME_LENGTH: Int = 40

    private const val COLUMNS = "id, name, world_type, values_json, created_by, created_at, updated_at"

    /**
     * @param worldType the type of the world it was saved from
     * @param values    setting key -> saved text; keys a later version dropped stay until the preset is saved again
     * @param createdBy the login id of the admin who first saved it
     */
    @JvmRecord
    data class UserPreset(
        val id: Long,
        val name: String,
        val worldType: WorldType,
        val values: Map<String, String?>,
        val createdBy: Int,
        val createdAt: Instant?,
        val updatedAt: Instant?,
    )

    /** @return every saved preset, by name */
    @JvmStatic
    @Throws(SQLException::class)
    fun list(con: Connection): MutableList<UserPreset> {
        val res = ArrayList<UserPreset>()
        con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE + " ORDER BY name, id").use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    res.add(read(rs))
                }
            }
        }
        return res
    }

    /** @return the preset with this id, locked for the rest of the transaction; null when there is none */
    @JvmStatic
    @Throws(SQLException::class)
    fun lock(con: Connection, id: Long): UserPreset? {
        con.prepareStatement(
            "SELECT " + COLUMNS + " FROM " + TABLE +
                " WHERE id = ? FOR UPDATE"
        ).use { ps ->
            ps.setLong(1, id)
            ps.executeQuery().use { rs ->
                return if (rs.next()) read(rs) else null
            }
        }
    }

    /** @return the preset with this name as the table compares names (case and accents aside); null when there is none */
    @JvmStatic
    @Throws(SQLException::class)
    fun byName(con: Connection, name: String?): UserPreset? {
        con.prepareStatement(
            "SELECT " + COLUMNS + " FROM " + TABLE +
                " WHERE name = ? FOR UPDATE"
        ).use { ps ->
            ps.setString(1, name)
            ps.executeQuery().use { rs ->
                return if (rs.next()) read(rs) else null
            }
        }
    }

    /** @return how many presets are saved, with every row locked so two saves can't both pass the limit */
    @JvmStatic
    @Throws(SQLException::class)
    fun lockedCount(con: Connection): Int {
        var count = 0
        con.prepareStatement("SELECT id FROM " + TABLE + " FOR UPDATE").use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    count++
                }
            }
        }
        return count
    }

    /** @return the new preset's id */
    @JvmStatic
    @Throws(SQLException::class)
    fun insert(
        con: Connection,
        name: String?,
        type: WorldType,
        values: Map<String, String?>?,
        createdBy: Int,
    ): Long {
        con.prepareStatement(
            "INSERT INTO " + TABLE +
                " (name, world_type, values_json, created_by) VALUES (?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS
        ).use { ps ->
            ps.setString(1, name)
            ps.setString(2, WorldConfig.typeName(type))
            ps.setString(3, JSONObject(values).toString())
            ps.setInt(4, createdBy)
            ps.executeUpdate()
            ps.generatedKeys.use { keys ->
                if (!keys.next()) {
                    throw SQLException("The new " + TABLE + " row came back without its id")
                }
                return keys.getLong(1)
            }
        }
    }

    /** @return whether a preset with this id was there to take the values */
    @JvmStatic
    @Throws(SQLException::class)
    fun replaceValues(con: Connection, id: Long, type: WorldType, values: Map<String, String?>?): Boolean {
        con.prepareStatement(
            "UPDATE " + TABLE +
                " SET world_type = ?, values_json = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?"
        ).use { ps ->
            ps.setString(1, WorldConfig.typeName(type))
            ps.setString(2, JSONObject(values).toString())
            ps.setLong(3, id)
            return ps.executeUpdate() == 1
        }
    }

    /** @return whether a preset with this id was there to rename */
    @JvmStatic
    @Throws(SQLException::class)
    fun rename(con: Connection, id: Long, name: String?): Boolean {
        con.prepareStatement(
            "UPDATE " + TABLE +
                " SET name = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?"
        ).use { ps ->
            ps.setString(1, name)
            ps.setLong(2, id)
            return ps.executeUpdate() == 1
        }
    }

    /** @return whether a preset with this id was there to delete */
    @JvmStatic
    @Throws(SQLException::class)
    fun delete(con: Connection, id: Long): Boolean {
        con.prepareStatement("DELETE FROM " + TABLE + " WHERE id = ?").use { ps ->
            ps.setLong(1, id)
            return ps.executeUpdate() == 1
        }
    }

    @Throws(SQLException::class)
    private fun read(rs: ResultSet): UserPreset {
        val id = rs.getLong("id")
        val type = rs.getString("world_type")
        val worldType: WorldType
        try {
            worldType = WorldConfig.parseWorldType(type)
        } catch (e: IllegalArgumentException) {
            throw SQLException(TABLE + " row " + id + " has the world type \"" + type + "\": " + e.message, e)
        }
        return UserPreset(
            id, rs.getString("name"), worldType, values(id, rs.getString("values_json")),
            rs.getInt("created_by"), instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("updated_at"))
        )
    }

    @Throws(SQLException::class)
    private fun values(id: Long, json: String?): Map<String, String?> {
        val obj: JSONObject
        try {
            obj = JSONObject(json)
        } catch (e: JSONException) {
            throw SQLException(TABLE + " row " + id + " holds values that aren't JSON: " + e.message, e)
        }
        val res = LinkedHashMap<String, String?>()
        for (key in obj.keySet()) {
            val value: Any? = obj.get(key)
            res[key] = if (value === JSONObject.NULL) null else value.toString()
        }
        return java.util.Collections.unmodifiableMap(res)
    }

    private fun instant(timestamp: Timestamp?): Instant? = timestamp?.toInstant()
}
