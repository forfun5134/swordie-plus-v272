package net.swordie.ms.client.character.events

import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.util.LinkedHashMap
import java.util.function.Function

/**
 * Account-wide quest-ex records (table account_event_record, migration V351): what GMS shares between the characters
 * of an account for an event. A change reads the records it needs with their rows locked, decides, and writes them in
 * one transaction, so two characters of an account (or two packets) never both get a reward.
 */
object AccountRecords {

    private val log = LogManager.getLogger(AccountRecords::class.java)

    /** "k=v;k=v" as a map that keeps the keys' order. */
    @JvmStatic
    fun parse(value: String?): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        if (value == null) {
            return map
        }
        for (part in value.split(";")) {
            val eq = part.indexOf('=')
            if (eq > 0) {
                map[part.substring(0, eq)] = part.substring(eq + 1)
            }
        }
        return map
    }

    @JvmStatic
    fun format(map: Map<String, String>): String {
        val sb = StringBuilder()
        for ((key, value) in map) {
            if (sb.isNotEmpty()) {
                sb.append(';')
            }
            sb.append(key).append('=').append(value)
        }
        return sb.toString()
    }

    @JvmStatic
    fun intOf(map: Map<String, String>, key: String): Int =
        try {
            (map[key] ?: "0").toInt()
        } catch (e: NumberFormatException) {
            0
        }

    /** What a change decided: whether the edited maps are written, and what the caller does afterwards. */
    @JvmRecord
    data class Outcome<T>(val write: Boolean, val value: T?) {

        companion object {
            @JvmStatic
            fun <T> keep(value: T?): Outcome<T> = Outcome(false, value)

            @JvmStatic
            fun <T> write(value: T?): Outcome<T> = Outcome(true, value)
        }
    }

    /** @return the account's records (empty maps for those it has none of), or null when they couldn't be read */
    @JvmStatic
    fun load(accountId: Int, vararg recordIds: Int): Map<Int, Map<String, String>>? =
        change(accountId, recordIds) { records -> Outcome.keep(records) }?.value

    /**
     * Reads the records with their rows locked, lets the change edit the maps and writes them when it says so.
     *
     * @return what the change decided, or null when the database failed (nothing was written then)
     */
    @JvmStatic
    fun <T> change(
        accountId: Int,
        recordIds: IntArray,
        change: Function<Map<Int, Map<String, String>>, Outcome<T>>,
    ): Outcome<T>? {
        if (accountId <= 0) {
            return null
        }
        try {
            HikariCPDataSource.getConnection().use { con ->
                val auto = con.autoCommit
                con.autoCommit = false
                try {
                    val records = LinkedHashMap<Int, Map<String, String>>()
                    for (id in recordIds) {
                        con.prepareStatement(
                            "SELECT value FROM account_event_record WHERE accountid = ? AND recordid = ? FOR UPDATE",
                        ).use { ps ->
                            ps.setInt(1, accountId)
                            ps.setInt(2, id)
                            ps.executeQuery().use { rs ->
                                if (rs.next()) {
                                    records[id] = parse(rs.getString(1))
                                } else {
                                    records[id] = LinkedHashMap()
                                }
                            }
                        }
                    }
                    val result = change.apply(records)
                    if (result != null && result.write) {
                        for (id in recordIds) {
                            con.prepareStatement(
                                "INSERT INTO account_event_record " +
                                    "(accountid, recordid, value) VALUES (?, ?, ?) " +
                                    "ON DUPLICATE KEY UPDATE value = VALUES(value)",
                            ).use { ps ->
                                ps.setInt(1, accountId)
                                ps.setInt(2, id)
                                ps.setString(3, format(records[id]!!))
                                ps.executeUpdate()
                            }
                        }
                    }
                    con.commit()
                    return result
                } catch (e: Exception) {
                    con.rollback()
                    throw e
                } finally {
                    con.autoCommit = auto
                }
            }
        } catch (e: Exception) {
            log.error(
                String.format(
                    "Account records %s of account %d could not be changed",
                    recordIds.contentToString(),
                    accountId,
                ),
                e,
            )
            return null
        }
    }
}
