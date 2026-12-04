package net.swordie.ms.world

import net.swordie.ms.enums.WorldId
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.util.Properties

class WorldConfig {

    private var worldId: WorldId? = null
    private var worldType: WorldType = WorldType.Normal

    private var name: String? = null

    private var maxChannels: Int = 0

    private var eventMessage: String? = null

    private var mobExpMultiplier: Int = 0

    private var nxExpMultiplier: Int = 0

    /** What a world file says about its world, enabled or not. */
    @JvmRecord
    data class Descriptor(
        val worldId: Int,
        val name: String?,
        val type: WorldType,
        val enabled: Boolean,
        val maxChannels: Int,
    )

    /** @deprecated worlds come from the world registry, not world files; [World.getConfig] is always null */
    @Deprecated("worlds come from the world registry, not world files; World.getConfig is always null")
    fun toWorld(): World {
        val world = World(worldId!!, name!!, maxChannels, eventMessage!!, worldType)
        world.setConfig(this)
        return world
    }

    fun getWorldId(): WorldId? = worldId

    fun getName(): String? = name

    fun getWorldType(): WorldType = worldType

    fun getMobExpMultiplier(): Int = mobExpMultiplier

    fun getNxExpMultiplier(): Int = nxExpMultiplier

    companion object {

        private val log = LogManager.getLogger(WorldConfig::class.java)

        private const val UNREADABLE_CHANNEL_COUNT = 0
        private const val INTERACTIVE = "interactive"
        private const val HEROIC = "heroic"

        /** @deprecated worlds come from the world registry, not world files; [World.getConfig] is always null */
        @Deprecated("worlds come from the world registry, not world files; World.getConfig is always null")
        @JvmStatic
        fun byConfigFile(file: File): WorldConfig? {
            try {
                FileInputStream(file).use { input: InputStream ->
                    val prop = Properties()

                    // load a properties file
                    prop.load(input)

                    val cfg = WorldConfig()
                    val enabled = java.lang.Boolean.parseBoolean(prop.getProperty("world.enabled"))
                    if (!enabled) {
                        return null
                    }
                    try {
                        cfg.worldType = parseWorldType(prop.getProperty("world.type"))
                    } catch (e: IllegalArgumentException) {
                        throw IllegalArgumentException(file.path + ": " + e.message, e)
                    }
                    cfg.worldId = WorldId.fromConfig(prop.getProperty("world.id"))
                    cfg.name = prop.getProperty("world.name")
                    cfg.maxChannels = Integer.parseInt(prop.getProperty("world.maxChannels"))
                    cfg.eventMessage = prop.getProperty("world.eventMessage")
                    cfg.mobExpMultiplier = Integer.parseInt(prop.getProperty("world.mobExpMultiplier"))
                    cfg.nxExpMultiplier = Integer.parseInt(prop.getProperty("world.nxExpMultiplier"))

                    return cfg
                }
            } catch (ex: IOException) {
                log.error("WorldConfig.byConfigFile", ex)
            }

            return null
        }

        /**
         * Reads a world file, disabled ones included, without creating its World. Its id goes through
         * [WorldId.fromConfig], as in [byConfigFile]. Only a file that names a world.id or is enabled is a
         * world file; any other file in the folder (desktop.ini, a README) is skipped with a log line.
         *
         * @return null for a file that isn't a world file
         * @throws IllegalArgumentException a world file's world.id or world.type is missing or invalid, it can't be read
         *                                  whole, or it is enabled and its world.maxChannels is invalid; the message names
         *                                  the file and the setting
         */
        @JvmStatic
        fun describe(file: File): Descriptor? {
            val prop = Properties()
            var unreadable: String? = null
            try {
                FileInputStream(file).use { input: InputStream -> prop.load(input) }
            } catch (e: IOException) {
                unreadable = e.message
            } catch (e: IllegalArgumentException) {
                unreadable = e.message
            }
            val enabled = java.lang.Boolean.parseBoolean(prop.getProperty("world.enabled"))
            if (prop.getProperty("world.id") == null && !enabled) {
                if (unreadable == null) {
                    log.info(file.path + " names no world.id and isn't enabled: not a world file, skipped.")
                } else {
                    log.warn(file.path + " can't be read as a world file (" + unreadable + "): skipped.")
                }
                return null
            }
            try {
                if (unreadable != null) {
                    throw IllegalArgumentException("can't be read as properties: " + unreadable)
                }
                return Descriptor(
                    parseWorldId(prop.getProperty("world.id")).getVal(), prop.getProperty("world.name"),
                    parseWorldType(prop.getProperty("world.type")), enabled,
                    maxChannels(file, prop.getProperty("world.maxChannels"), enabled)
                )
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException(file.path + ": " + e.message, e)
            }
        }

        private fun parseWorldId(value: String?): WorldId {
            if (value == null) {
                throw IllegalArgumentException("world.id is missing.")
            }
            try {
                return WorldId.fromConfig(value)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("Invalid world.id '" + value + "'; expected a world name such as Bera.", e)
            }
        }

        /** A disabled world's unreadable channel count only shows as 0; an enabled world needs a real one to start. */
        private fun maxChannels(file: File, value: String?, enabled: Boolean): Int {
            try {
                return Integer.parseInt(value)
            } catch (e: NumberFormatException) {
                if (enabled) {
                    throw IllegalArgumentException(
                        "Invalid world.maxChannels '" + value + "'; expected a whole number.",
                        e
                    )
                }
                log.warn(
                    file.path + ": " + (if (value == null) "no world.maxChannels" else "invalid world.maxChannels '" +
                        value + "'") + " in a disabled world; listed with " + UNREADABLE_CHANNEL_COUNT + " channels."
                )
                return UNREADABLE_CHANNEL_COUNT
            }
        }

        @JvmStatic
        fun parseWorldType(value: String?): WorldType {
            if (value == null) {
                return WorldType.Normal
            }
            return when (value.trim().lowercase(java.util.Locale.ROOT)) {
                INTERACTIVE -> WorldType.Normal
                HEROIC -> WorldType.Reboot
                else -> throw IllegalArgumentException(
                    "Invalid world.type '" + value +
                        "'; expected interactive or heroic."
                )
            }
        }

        /** @return the world.type a world file gives this type: heroic or interactive */
        @JvmStatic
        fun typeName(type: WorldType): String {
            return if (type.isHeroic()) HEROIC else INTERACTIVE
        }
    }
}
