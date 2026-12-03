package net.swordie.ms.connection.db

import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.SQLException
import java.time.Instant

/**
 * Account edits Server Control queued while the server ran (`logs/control/desktop-queue.json`), applied at boot before
 * logins open. The queue is moved to `desktop-queue.applying.json` first and shrunk after each entry, so a crash part
 * way never applies an entry twice; failures go back into the queue with their error. Same SQL as Server Control's
 * `db.js`.
 */
object QueuedAccountChanges {

    private val log = LogManager.getLogger()

    private val DIR: Path = Path.of("logs", "control")
    private val QUEUE: Path = DIR.resolve("desktop-queue.json")
    private val APPLYING: Path = DIR.resolve("desktop-queue.applying.json")
    private val AUDIT: Path = DIR.resolve("desktop-audit.jsonl")

    @JvmStatic
    fun applyAtBoot() {
        try {
            if (!Files.exists(APPLYING)) {
                val queued = read(QUEUE)
                if (queued == null || queued.isEmpty) {
                    return
                }
                Files.move(QUEUE, APPLYING, StandardCopyOption.ATOMIC_MOVE)
            }
            val pending = read(APPLYING)
            if (pending == null) {
                log.error("Queued account changes: $APPLYING is unreadable; left as is.")
                return
            }
            val failed = JSONArray()
            val applied = HashSet<String>()
            while (!pending.isEmpty) {
                val entry = pending.getJSONObject(0)
                val text = entry.optString("text", "?")
                val user = entry.optString("userName", "?")
                try {
                    apply(entry.getInt("userId"), entry.getJSONObject("change"))
                    applied.add(entry.optString("id"))
                    audit(entry, null)
                    log.info("Queued account change applied: $user: $text")
                } catch (e: Exception) {
                    entry.put("error", e.message ?: e.toString())
                    failed.put(entry)
                    audit(entry, entry.getString("error"))
                    log.error("Queued account change failed (stays queued): $user: $text: ${e.message}")
                }
                pending.remove(0)
                write(APPLYING, pending)
            }
            // Server Control may have queued more meanwhile: keep those, drop any copy of an entry just applied
            val current = read(QUEUE)
            val next = JSONArray()
            for (i in 0 until failed.length()) {
                next.put(failed.get(i))
            }
            if (current != null) {
                for (i in 0 until current.length()) {
                    val entry = current.optJSONObject(i)
                    if (entry != null && !applied.contains(entry.optString("id"))) {
                        next.put(entry)
                    }
                }
            }
            write(QUEUE, next)
            Files.deleteIfExists(APPLYING)
            log.info("Queued account changes: ${applied.size} applied, ${failed.length()} failed.")
        } catch (e: Exception) {
            log.error("Queued account changes were not applied", e)
        }
    }

    @Throws(SQLException::class)
    private fun apply(userId: Int, change: JSONObject) {
        val action = change.getString("action")
        HikariCPDataSource.getConnection().use { con ->
            try {
                when (action) {
                    "account-type" ->
                        update(con, "UPDATE users SET accounttype = ? WHERE id = ?", change.getInt("accountType"), userId)
                    "password" ->
                        update(con, "UPDATE users SET password = ? WHERE id = ?", change.getString("hash"), userId)
                    "character-slots" ->
                        update(con, "UPDATE users SET characterslots = ? WHERE id = ?", change.getInt("characterSlots"), userId)
                    "ban" -> {
                        val days = change.optInt("days", 0)
                        val reason = change.optString("reason", "Banned by an admin")
                        if (days <= 0) {
                            update(
                                con,
                                "UPDATE users SET banExpireDate = DATE_ADD(NOW(), INTERVAL 100 YEAR), banReason = ? WHERE id = ?",
                                reason, userId,
                            )
                        } else {
                            update(
                                con,
                                "UPDATE users SET banExpireDate = DATE_ADD(NOW(), INTERVAL ? DAY), banReason = ? WHERE id = ?",
                                days, reason, userId,
                            )
                        }
                    }
                    "unban" -> update(con, "UPDATE users SET banExpireDate = NULL, banReason = NULL WHERE id = ?", userId)
                    "delete" -> {
                        con.prepareStatement(
                            "SELECT (SELECT COUNT(*) FROM characters c INNER JOIN accounts a ON a.id = c.accid" +
                                " WHERE a.userid = ?) + (SELECT COUNT(*) FROM characters WHERE userid = ?)",
                        ).use { ps ->
                            ps.setInt(1, userId)
                            ps.setInt(2, userId)
                            ps.executeQuery().use { rs ->
                                if (rs.next() && rs.getLong(1) != 0L) {
                                    throw SQLException(
                                        "This login still has characters. Only logins without characters can be deleted."
                                    )
                                }
                            }
                        }
                        update(con, "DELETE FROM users WHERE id = ?", userId)
                    }
                    else -> throw SQLException("Unknown account change: $action")
                }
                con.commit()
            } catch (e: SQLException) {
                con.rollback()
                throw e
            } catch (e: RuntimeException) {
                con.rollback()
                throw e
            }
        }
    }

    @Throws(SQLException::class)
    private fun update(con: Connection, sql: String, vararg args: Any?) {
        con.prepareStatement(sql).use { ps: PreparedStatement ->
            for (i in args.indices) {
                ps.setObject(i + 1, args[i])
            }
            ps.executeUpdate()
        }
    }

    private fun read(file: Path): JSONArray? {
        return try {
            if (!Files.exists(file)) {
                return null
            }
            val text = Files.readString(file, StandardCharsets.UTF_8).trim()
            if (text.isEmpty()) JSONArray() else JSONArray(text)
        } catch (e: Exception) {
            null
        }
    }

    @Throws(Exception::class)
    private fun write(file: Path, list: JSONArray) {
        Files.createDirectories(DIR)
        val tmp = Files.createTempFile(DIR, file.fileName.toString(), ".tmp")
        Files.writeString(tmp, list.toString(2), StandardCharsets.UTF_8)
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    // same line format as Server Control's audit log
    private fun audit(entry: JSONObject, error: String?) {
        try {
            val line = JSONObject()
            line.put("time", Instant.now().toString())
            line.put("by", "server:boot")
            line.put(
                "action",
                if (error == null) {
                    "accounts." + entry.getJSONObject("change").optString("action")
                } else {
                    "accounts.queue-failed"
                },
            )
            line.put("userId", entry.optInt("userId"))
            line.put("user", entry.optString("userName"))
            line.put("change", entry.optString("text"))
            line.put("queued", true)
            line.put("automatic", true)
            if (error != null) {
                line.put("error", error)
            }
            Files.writeString(
                AUDIT, "$line\n", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND,
            )
        } catch (ignored: Exception) {
            // the change itself already happened
        }
    }
}
