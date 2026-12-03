package net.swordie.ms

import org.apache.logging.log4j.LogManager
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap

/**
 * Settings from server.properties in the server folder (see server.properties.example), on top of
 * resources/server.defaults.properties: the tested setup every server starts with. An environment variable
 * ([EnvOverrides], e.g. SWORDIE_NET_LOGIN_PORT) wins over both.
 */
object ServerSettings {

    private val log = LogManager.getLogger()

    private val DEFAULTS: Properties = loadDefaults()
    private val PROPS: Properties = load(DEFAULTS)

    /** keys already logged as set from the environment */
    private val FROM_ENV: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private fun loadDefaults(): Properties {
        val defaults = Properties()
        val defaultsFile = Path.of(System.getProperty("user.dir"), "resources", "server.defaults.properties")
        if (Files.isRegularFile(defaultsFile)) {
            try {
                FileInputStream(defaultsFile.toFile()).use { input: InputStream -> defaults.load(input) }
            } catch (e: IOException) {
                log.error("Could not read " + defaultsFile + ": " + e.message)
            }
        } else {
            log.error("Missing " + defaultsFile + ": the packet filter is off, unchecked packets can crash the game")
        }
        return defaults
    }

    /** The server.properties file this server reads. */
    @JvmStatic
    fun file(): Path = Path.of(System.getProperty("user.dir"), "server.properties")

    private fun load(defaults: Properties): Properties {
        val props = Properties(defaults)
        val filePath = file()
        if (Files.isRegularFile(filePath)) {
            try {
                FileInputStream(filePath.toFile()).use { input: InputStream -> props.load(input) }
            } catch (e: IOException) {
                log.error("Could not read " + filePath + ": " + e.message)
            }
        }
        return props
    }

    /** The key's value: its environment variable, else server.properties, else the defaults file. */
    private fun value(key: String): String? {
        val fromEnv = EnvOverrides.get(EnvOverrides.PREFIX, key)
        if (fromEnv != null) {
            if (FROM_ENV.add(key)) {
                log.info("Setting " + key + " from " + EnvOverrides.name(EnvOverrides.PREFIX, key))
            }
            return fromEnv
        }
        return PROPS.getProperty(key)
    }

    /** The value the server uses now: the environment, else server.properties as read at start, else the defaults. */
    @JvmStatic
    fun current(key: String): String? = value(key)

    /** @return the defaults file's value, or null */
    @JvmStatic
    fun defaultValue(key: String): String? = DEFAULTS.getProperty(key)

    /** @return server.properties' own value as read at start (or set live since), or null */
    @JvmStatic
    fun fileValueInUse(key: String): String? {
        val own = PROPS[key]
        return own?.toString()
    }

    @JvmStatic
    fun isFromEnv(key: String): Boolean = EnvOverrides.get(EnvOverrides.PREFIX, key) != null

    /**
     * Uses a new server.properties value now, for a setting read each time it is used; null goes back to the
     * default.
     */
    @JvmStatic
    fun setLive(key: String, value: String?) {
        if (value == null) {
            PROPS.remove(key)
        } else {
            PROPS.setProperty(key, value)
        }
    }

    @JvmStatic
    fun getString(key: String, def: String): String {
        val v = value(key)
        return if (v == null || v.isBlank()) def else v.trim()
    }

    /**
     * A comma-separated list from both files: the defaults' entries plus the ones server.properties adds, instead of
     * the live value replacing the default one.
     */
    @JvmStatic
    fun getMergedList(key: String): String {
        val base = DEFAULTS.getProperty(key, "")
        val fromEnv = EnvOverrides.get(EnvOverrides.PREFIX, key)
        val own = fromEnv ?: PROPS[key]
        return if (own == null) base.trim() else (base + "," + own).trim()
    }

    @JvmStatic
    fun getBoolean(key: String, def: Boolean): Boolean {
        val v = value(key)
        return if (v == null || v.isBlank()) def else v.trim().toBoolean()
    }

    @JvmStatic
    fun getInt(key: String, def: Int): Int {
        val v = value(key)
        return try {
            if (v == null || v.isBlank()) def else v.trim().toInt()
        } catch (e: NumberFormatException) {
            log.error("server.properties: " + key + " is not a number: " + v)
            def
        }
    }

    @JvmStatic
    fun getLong(key: String, def: Long): Long {
        val v = value(key)
        return try {
            if (v == null || v.isBlank()) def else v.trim().toLong()
        } catch (e: NumberFormatException) {
            log.error("server.properties: " + key + " is not a number: " + v)
            def
        }
    }
}
