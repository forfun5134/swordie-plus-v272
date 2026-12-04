package net.swordie.orm.connection

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import net.swordie.ms.EnvOverrides
import net.swordie.orm.migration.DatabaseSetup
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import java.util.Properties
import java.util.function.Function

class HikariCPDataSource private constructor() {

    companion object {
        private val config = HikariConfig()
        private var ds: HikariDataSource? = null

        @JvmStatic
        fun init() {
            val db = loadSettings()
            config.jdbcUrl = require(db, "url")
            config.username = require(db, "username")
            config.password = db.getProperty("password", "")
            config.leakDetectionThreshold = (1000 * 15).toLong()
            config.maximumPoolSize = 50
            config.addDataSourceProperty("cachePrepStmts", "true")
            config.addDataSourceProperty("prepStmtCacheSize", "250")
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048")
            config.addDataSourceProperty("useSSL", "false")
            config.addDataSourceProperty("rewriteBatchedStatements", "true")
            config.addDataSourceProperty("autoReconnect", "false")
            config.addDataSourceProperty("allowPublicKeyRetrieval", "true")
            config.isAutoCommit = false
            DatabaseSetup.createIfMissing(config.jdbcUrl, login())
            ds = HikariDataSource(config)
        }

        /** database.properties' keys (url, username, password) */
        private val KEYS = arrayOf("url", "username", "password")

        /** the url's parts, for setting it from the environment piece by piece */
        private val URL_PARTS = arrayOf("host", "port", "name")
        private const val DEFAULT_PORT = "3306"

        /**
         * Connection settings from database.properties in the server folder (see database.properties.example). Each key
         * can also come from the environment (SWORDIE_DB_URL, SWORDIE_DB_USERNAME, SWORDIE_DB_PASSWORD, or the url as
         * SWORDIE_DB_HOST / SWORDIE_DB_PORT / SWORDIE_DB_NAME), which then wins; with those the file isn't needed.
         */
        @JvmStatic
        fun loadSettings(): Properties {
            val props = Properties()
            val file = Path.of(net.swordie.ms.ServerConstants.DIR, "database.properties")
            if (Files.isRegularFile(file)) {
                try {
                    FileInputStream(file.toFile()).use { input: InputStream -> props.load(input) }
                } catch (e: IOException) {
                    throw IllegalStateException("Could not read $file", e)
                }
            }
            applyEnvironment(props, Function { name: String -> System.getenv(name) })
            if (props.isEmpty) {
                throw IllegalStateException(
                    "Missing $file: copy database.properties.example and fill it in" +
                            " (or set SWORDIE_DB_URL / SWORDIE_DB_HOST, SWORDIE_DB_USERNAME and SWORDIE_DB_PASSWORD)"
                )
            }
            return props
        }

        /** Puts the environment's database settings over the file's (see [loadSettings]). */
        @JvmStatic
        internal fun applyEnvironment(props: Properties, env: Function<String, String?>) {
            val host = EnvOverrides.get(EnvOverrides.DB_PREFIX, URL_PARTS[0], env)
            if (host != null) {
                val port = EnvOverrides.get(EnvOverrides.DB_PREFIX, URL_PARTS[1], env)
                val name = EnvOverrides.get(EnvOverrides.DB_PREFIX, URL_PARTS[2], env)
                if (name == null) {
                    throw IllegalStateException(
                        EnvOverrides.name(EnvOverrides.DB_PREFIX, URL_PARTS[0]) + " is set but " +
                                EnvOverrides.name(EnvOverrides.DB_PREFIX, URL_PARTS[2]) + " (the database name) isn't"
                    )
                }
                props.setProperty(KEYS[0], "jdbc:mysql://" + host + ":" + (port ?: DEFAULT_PORT) + "/" + name)
            }
            for (key in KEYS) {
                val value = EnvOverrides.get(EnvOverrides.DB_PREFIX, key, env)
                if (value != null) {
                    props.setProperty(key, value)
                }
            }
        }

        private fun require(props: Properties, key: String): String {
            val value = props.getProperty(key)
            if (value == null || value.isBlank()) {
                throw IllegalStateException("database.properties has no $key")
            }
            return value.trim()
        }

        @JvmStatic
        @Throws(SQLException::class)
        fun getConnection(): Connection = ds!!.getConnection()

        /** A connection outside the pool, for work that changes its session (setting up a new database). */
        @JvmStatic
        @Throws(SQLException::class)
        fun openUnpooled(): Connection = DriverManager.getConnection(config.jdbcUrl, login())

        private fun login(): Properties {
            val login = Properties()
            login.putAll(config.getDataSourceProperties())
            login.setProperty("user", config.username)
            login.setProperty("password", config.password)
            return login
        }
    }
}
