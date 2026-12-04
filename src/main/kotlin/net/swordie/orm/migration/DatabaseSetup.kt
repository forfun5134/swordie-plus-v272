package net.swordie.orm.migration

import net.swordie.ms.ServerConstants
import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.io.BufferedReader
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import java.util.Properties
import java.util.regex.Pattern

/**
 * A brand new database: made when the server may and it doesn't exist yet, and filled from sql/init/swordie271.sql
 * when it has no tables at all. A database with any table is never touched here.
 */
object DatabaseSetup {
    private val log = LogManager.getLogger()

    @JvmField
    val BASELINE: Path = Path.of(ServerConstants.DIR, "sql", "init", "swordie271.sql")
    private const val UNKNOWN_DATABASE = 1049
    private val URL = Pattern.compile("(jdbc:mysql://[^/?]+/)([^/?]+)(.*)")
    private val CREATE_TABLE = Pattern.compile("^CREATE TABLE `([^`]+)`")

    /** The url's database name, or null when the url names none. */
    @JvmStatic
    fun databaseName(url: String): String? {
        val m = URL.matcher(url)
        return if (m.matches()) m.group(2) else null
    }

    /**
     * Makes the url's database when the MySQL server says it doesn't exist. Anything else (a wrong password, no server)
     * is left for the connection pool to report.
     */
    @JvmStatic
    fun createIfMissing(url: String?, login: Properties) {
        val m = URL.matcher(url ?: return)
        if (!m.matches()) {
            return
        }
        val name = m.group(2)
        try {
            DriverManager.getConnection(url, login).close()
            return
        } catch (e: SQLException) {
            if (e.errorCode != UNKNOWN_DATABASE) {
                return
            }
        }
        try {
            DriverManager.getConnection(m.group(1) + m.group(3), login).use { con ->
                con.createStatement().use { s ->
                    s.execute("CREATE DATABASE IF NOT EXISTS `" + name.replace("`", "``") + "` CHARACTER SET utf8mb4")
                }
            }
            log.info("[Database setup] The database $name didn't exist, so it was made.")
        } catch (e: SQLException) {
            log.error(
                "[Database setup] The database $name doesn't exist and couldn't be made (" +
                        e.message + "). Make it yourself (CREATE DATABASE " + name + ") or give " +
                        login.getProperty("user") + " the right to."
            )
        }
    }

    /** @return the name of the connection's database when it has no tables or views, else null */
    @JvmStatic
    @Throws(SQLException::class)
    fun emptyDatabase(con: Connection): String? {
        con.createStatement().use { s ->
            s.executeQuery(
                "SELECT DATABASE(), (SELECT COUNT(*) FROM information_schema.TABLES " +
                        "WHERE TABLE_SCHEMA = DATABASE())"
            ).use { r ->
                if (!r.next() || r.getString(1) == null) {
                    throw SQLException(
                        "the connection has no database: add its name to the url in " +
                                "database.properties"
                    )
                }
                return if (r.getLong(2) == 0L) r.getString(1) else null
            }
        }
    }

    /**
     * Fills an empty database from the baseline, so the migrations after it are all that run next.
     *
     * @return false when the start must stop
     */
    @JvmStatic
    fun setUpIfEmpty(): Boolean {
        val name: String?
        try {
            HikariCPDataSource.getConnection().use { con ->
                name = emptyDatabase(con)
                con.commit()
            }
        } catch (e: SQLException) {
            log.error("[Database setup] Couldn't check the database: " + e.message, e)
            return false
        }
        if (name == null) {
            return true
        }
        if (!Files.isRegularFile(BASELINE)) {
            log.error(
                "[Database setup] The database $name is empty, and $BASELINE to set it up from is " +
                        "missing."
            )
            return false
        }
        log.info(
            "[Database setup] The database $name has no tables: setting it up from sql/init/" +
                    BASELINE.fileName + "."
        )
        val start = System.currentTimeMillis()
        val created = ArrayList<String>()
        try {
            HikariCPDataSource.openUnpooled().use { con ->
                con.autoCommit = true
                try {
                    load(con, created)
                } catch (e: SQLException) {
                    log.error("[Database setup] Setting up $name failed: " + e.message, e)
                    dropCreated(con, created, name)
                    return false
                } catch (e: IOException) {
                    log.error("[Database setup] Setting up $name failed: " + e.message, e)
                    dropCreated(con, created, name)
                    return false
                }
            }
        } catch (e: SQLException) {
            log.error("[Database setup] Couldn't connect to set up $name: " + e.message, e)
            return false
        }
        log.info(
            String.format(
                "[Database setup] Set up %s: %d tables in %.1f s, with the admin / admin account.",
                name, created.size, (System.currentTimeMillis() - start) / 1000.0
            )
        )
        return true
    }

    @Throws(SQLException::class, IOException::class)
    private fun load(con: Connection, created: MutableList<String>) {
        val sqls: List<String>
        Files.newBufferedReader(BASELINE, StandardCharsets.UTF_8).use { `in` ->
            sqls = statements(`in`)
        }
        con.createStatement().use { s ->
            s.setEscapeProcessing(false)
            for (sql in sqls) {
                s.execute(sql)
                val m = CREATE_TABLE.matcher(sql)
                if (m.find()) {
                    created.add(m.group(1))
                }
            }
        }
    }

    /** Takes back what a failed setup made, so the next start finds the database empty again and retries. */
    private fun dropCreated(con: Connection, created: List<String>, name: String) {
        try {
            con.createStatement().use { s ->
                s.execute("SET FOREIGN_KEY_CHECKS = 0")
                for (table in created) {
                    s.execute("DROP TABLE IF EXISTS `$table`")
                }
                log.error(
                    "[Database setup] The " + created.size + " table(s) it made are dropped again; fix the cause " +
                            "and start again."
                )
            }
        } catch (e: SQLException) {
            log.error(
                "[Database setup] Couldn't drop the tables it made (" + e.message + "). Drop the database " +
                        name + ", make it again empty and start again."
            )
        }
    }

    /**
     * Each statement of a mysqldump file, without its closing semicolon: a statement ends at the first line ending in
     * ';' (the dump writes each row list on one line, and line breaks inside values as \n). Comment lines are skipped.
     */
    @JvmStatic
    @Throws(IOException::class)
    fun statements(`in`: BufferedReader): List<String> {
        val out = ArrayList<String>()
        val sql = StringBuilder()
        while (true) {
            val line: String = `in`.readLine() ?: break
            val trimmed = line.trim()
            if (sql.isEmpty() && (trimmed.isEmpty() || trimmed.startsWith("--"))) {
                continue
            }
            if (!trimmed.endsWith(";")) {
                sql.append(line).append('\n')
                continue
            }
            val last = line.trimEnd()
            out.add(sql.append(last, 0, last.length - 1).toString())
            sql.setLength(0)
        }
        if (!sql.toString().isBlank()) {
            out.add(sql.toString().trim())
        }
        return out
    }
}
