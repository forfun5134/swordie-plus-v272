package net.swordie.ms.constants

import net.swordie.ms.constants.ServerFeatures.Feature
import net.swordie.ms.constants.ServerFeatures.Scope
import net.swordie.ms.world.WorldConfig
import net.swordie.ms.world.settings.WorldFeatureService
import org.apache.logging.log4j.LogManager
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.util.Locale

/**
 * Writes the setting and rate definitions for the desktop Server Control app, so it can show and validate them
 * while the server is off: control/definitions.json at boot, run/definitions-new.json from a new jar (main), and
 * control/features-active.json with the values in effect after each load or reload.
 *
 * Format version 2: every setting names its scope. The server-wide settings are in "server"; every world of the
 * registry, run by this start ("enabled") or not, is in "worlds" by its world number, with that world's own values
 * and the defaults it was set up with. Nothing describes one world's game settings as the whole server's: the
 * version 1 fields (a world setting's "default", and "values" and "atBoot" in features-active.json) are written only
 * while exactly one world is configured, as that world's.
 *
 * Loading this class must not touch the database: only the enums and their getters are used.
 */
object DefinitionsExport {

    private val log = LogManager.getLogger()

    @JvmField
    val DEFINITIONS: Path = Path.of("control", "definitions.json")

    @JvmField
    val ACTIVE: Path = Path.of("control", "features-active.json")

    @JvmField
    val NEW_BUILD: Path = Path.of("run", "definitions-new.json")

    const val VERSION = 2

    /** @return when this jar (or class folder) was built, as an ISO instant, or "" */
    private fun buildStamp(): String {
        return try {
            val where = java.io.File(DefinitionsExport::class.java.protectionDomain.codeSource.location.toURI())
            Instant.ofEpochMilli(where.lastModified()).toString()
        } catch (e: Exception) {
            ""
        }
    }

    /** [definitions] with the running server's worlds (none before they are set up). */
    @JvmStatic
    fun definitions(): JSONObject = definitions(ServerFeatures.installedWorldFeatures())

    /** @param worlds every world's settings, or null for a build that runs no server: then no world is listed */
    @JvmStatic
    fun definitions(worlds: WorldFeatureService?): JSONObject {
        val onlyWorld = onlyConfiguredWorld(worlds)
        val onlyWorldDefaults: Map<Feature, Any?>? = if (onlyWorld == null) null
        else worlds!!.state(onlyWorld.worldId()).profile().defaults().values()
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("build", buildStamp())
        root.put("written", Instant.now().toString())
        root.put(
            "actions",
            JSONArray().put("reloadScripts").put("clearCache").put("unstuck").put("reloadFeatures").put("reloadDailyGift")
        )

        val categories = JSONArray()
        for (c in ServerFeatures.Category.entries) {
            categories.put(JSONObject().put("key", c.name).put("label", c.getLabel()))
        }
        root.put("categories", categories)

        val features = JSONArray()
        for (f in ServerFeatures.Feature.entries) {
            val o = JSONObject()
            o.put("key", f.getKey())
            o.put("scope", scopeName(f.getScope()))
            o.put("category", f.getCategory().name)
            o.put("label", f.getLabel())
            o.put("description", f.getDescription())
            o.put("type", f.getType().name.lowercase(Locale.ROOT))
            if (f.getScope() == Scope.SERVER) {
                o.put("default", f.format(f.getDefaultValue()))
            } else if (onlyWorldDefaults != null) {
                o.put("default", f.format(onlyWorldDefaults[f]))
            }
            o.put("vanilla", f.getVanillaText() ?: JSONObject.NULL)
            o.put("min", f.getMin())
            o.put("max", f.getMax())
            o.put("choices", JSONArray(f.getChoices()))
            if (f.getChoiceLabels().isNotEmpty()) {
                o.put("choiceLabels", JSONObject(f.getChoiceLabels() as Map<*, *>))
            }
            o.put("restartRequired", f.isRestartRequired())
            features.put(o)
        }
        root.put("features", features)

        val rates = JSONArray()
        for (r in ServerRates.Rate.entries) {
            val o = JSONObject()
            o.put("key", r.getKey())
            o.put("label", r.getLabel())
            o.put("description", r.getDescription())
            o.put("default", r.getDefaultValue())
            o.put("min", r.getMin())
            o.put("max", r.getMax())
            o.put("decimal", r.isDecimal())
            // the buffed channel rates are re-read by BuffedChannels every minute; the rest at the next start
            o.put("applies", if (r.getKey().startsWith("buffed")) "minute" else "restart")
            rates.put(o)
        }
        root.put("rates", rates)
        // name -> every setting's value as saved text (the desktop app's Game Settings page fills its form from these)
        val presets = JSONObject()
        for (p in ServerFeatures.Preset.entries) {
            presets.put(p.getName(), JSONObject(p.getValueTexts() as Map<*, *>))
        }
        root.put("presets", presets)

        val serverKeys = JSONArray()
        val serverDefaults = JSONObject()
        for (f in Feature.entries) {
            if (f.getScope() == Scope.SERVER) {
                serverKeys.put(f.getKey())
                serverDefaults.put(f.getKey(), f.format(f.getDefaultValue()))
            }
        }
        root.put("server", JSONObject().put("features", serverKeys).put("defaults", serverDefaults))
        val worldList = JSONArray()
        if (worlds != null) {
            worlds.configured().forEach { (worldId, world) ->
                worldList.put(
                    identity(world, worlds)
                        .put("defaults", texts(worlds.state(worldId).profile().defaults().values()))
                )
            }
        }
        root.put("worlds", worldList)
        return root
    }

    /** [active] with the running server's worlds. */
    @JvmStatic
    fun active(): JSONObject = active(ServerFeatures.getWorldFeatures())

    /** The values in effect now and at boot, the server-wide ones and each configured world's, and the rates. */
    @JvmStatic
    fun active(worlds: WorldFeatureService?): JSONObject {
        val serverValues = JSONObject()
        val serverAtBoot = JSONObject()
        for (f in Feature.entries) {
            if (f.getScope() == Scope.SERVER) {
                serverValues.put(f.getKey(), f.format(ServerFeatures.get(f)))
                serverAtBoot.put(f.getKey(), f.format(ServerFeatures.getAtBoot(f)))
            }
        }
        val worldList = JSONArray()
        worlds!!.configured().forEach { (worldId, world) ->
            val state = worlds.state(worldId)
            worldList.put(
                identity(world, worlds)
                    .put("revision", state.profile().revision())
                    .put("status", state.status().name)
                    .put("values", texts(state.runtime().values()))
                    .put("atBoot", texts(state.atBoot().values()))
                    .put("saved", texts(state.profile().saved().values()))
            )
        }
        val rates = JSONObject()
        for (r in ServerRates.Rate.entries) {
            rates.put(r.getKey(), ServerRates.get(r))
        }
        val root = JSONObject().put("version", VERSION).put("written", Instant.now().toString())
            .put("server", JSONObject().put("values", serverValues).put("atBoot", serverAtBoot))
            .put("worlds", worldList).put("rates", rates)
        val onlyWorld = onlyConfiguredWorld(worlds)
        if (onlyWorld != null) {
            val state = worlds.state(onlyWorld.worldId())
            root.put("values", merged(texts(state.runtime().values()), serverValues))
            root.put("atBoot", merged(texts(state.atBoot().values()), serverAtBoot))
        }
        return root
    }

    /** @return the registry's one world, or null with none or several (closed ones count) */
    @JvmStatic
    fun onlyConfiguredWorld(worlds: WorldFeatureService?): WorldConfig.Descriptor? {
        if (worlds == null || worlds.configured().size != 1) {
            return null
        }
        return worlds.configured().values.iterator().next()
    }

    /** enabled is whether this start runs the world: a close or a launch saved since changes it at the next start. */
    private fun identity(world: WorldConfig.Descriptor, worlds: WorldFeatureService): JSONObject {
        return JSONObject().put("id", world.worldId()).put("name", world.name())
            .put("type", WorldConfig.typeName(world.type())).put("enabled", worlds.runs(world.worldId()))
    }

    private fun scopeName(scope: Scope): String = scope.name.lowercase(Locale.ROOT)

    /** @return each setting as the text it is saved as, by key */
    private fun texts(values: Map<Feature, Any?>): JSONObject {
        val res = JSONObject()
        values.forEach { (feature, value) -> res.put(feature.getKey(), feature.format(value)) }
        return res
    }

    private fun merged(world: JSONObject, server: JSONObject): JSONObject {
        for (key in server.keySet()) {
            world.put(key, server.get(key))
        }
        return world
    }

    private fun write(file: Path, json: JSONObject) {
        val dir = file.toAbsolutePath().parent
        Files.createDirectories(dir)
        val tmp = Files.createTempFile(dir, file.fileName.toString(), ".tmp")
        Files.writeString(tmp, json.toString(2), StandardCharsets.UTF_8)
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    /** Called once while the server starts, after the world settings are in effect. Never throws. */
    @JvmStatic
    fun writeAtBoot() {
        try {
            write(DEFINITIONS, definitions())
        } catch (e: Exception) {
            log.warn("[Features] Could not write $DEFINITIONS: ${e.message}")
        }
        writeActive()
    }

    /** Called after every load or reload. Never throws. */
    @JvmStatic
    fun writeActive() {
        try {
            write(ACTIVE, active())
        } catch (e: Exception) {
            log.warn("[Features] Could not write $ACTIVE: ${e.message}")
        }
    }

    /** tools/build.ps1: java -cp run/server-new.jar net.swordie.ms.constants.DefinitionsExport run/definitions-new.json */
    @JvmStatic
    fun main(args: Array<String>) {
        val file = if (args.isNotEmpty()) Path.of(args[0]) else NEW_BUILD
        write(file, definitions(null))
    }
}
