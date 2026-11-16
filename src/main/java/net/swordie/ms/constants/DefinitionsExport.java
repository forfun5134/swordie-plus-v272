package net.swordie.ms.constants;

import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

/**
 * Writes the setting and rate definitions for the desktop Server Control app, so it can show and validate them
 * while the server is off: control/definitions.json at boot, run/definitions-new.json from a new jar (main), and
 * control/features-active.json with the values in effect after each load or reload.
 * <p>
 * Format version 2: every setting names its scope. The server-wide settings are in "server"; every world of the
 * registry, run by this start ("enabled") or not, is in "worlds" by its world number, with that world's own values
 * and the defaults it was set up with. Nothing describes one world's game settings as the whole server's: the
 * version 1 fields (a world setting's "default", and "values" and "atBoot" in features-active.json) are written only
 * while exactly one world is configured, as that world's.
 * <p>
 * Loading this class must not touch the database: only the enums and their getters are used.
 */
public final class DefinitionsExport {
    private static final Logger log = LogManager.getLogger();

    public static final Path DEFINITIONS = Path.of("control", "definitions.json");
    public static final Path ACTIVE = Path.of("control", "features-active.json");
    public static final Path NEW_BUILD = Path.of("run", "definitions-new.json");
    public static final int VERSION = 2;

    private DefinitionsExport() {
    }

    /** @return when this jar (or class folder) was built, as an ISO instant, or "" */
    private static String buildStamp() {
        try {
            File where = new File(DefinitionsExport.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Instant.ofEpochMilli(where.lastModified()).toString();
        } catch (Exception e) {
            return "";
        }
    }

    /** {@link #definitions(WorldFeatureService)} with the running server's worlds (none before they are set up). */
    public static JSONObject definitions() {
        return definitions(ServerFeatures.installedWorldFeatures());
    }

    /** @param worlds every world's settings, or null for a build that runs no server: then no world is listed */
    public static JSONObject definitions(WorldFeatureService worlds) {
        WorldConfig.Descriptor onlyWorld = onlyConfiguredWorld(worlds);
        Map<Feature, Object> onlyWorldDefaults = onlyWorld == null ? null
                : worlds.state(onlyWorld.worldId()).profile().defaults().values();
        JSONObject root = new JSONObject();
        root.put("version", VERSION);
        root.put("build", buildStamp());
        root.put("written", Instant.now().toString());
        root.put("actions", new JSONArray().put("reloadScripts").put("clearCache").put("unstuck").put("reloadFeatures").put("reloadDailyGift"));

        JSONArray categories = new JSONArray();
        for (ServerFeatures.Category c : ServerFeatures.Category.values()) {
            categories.put(new JSONObject().put("key", c.name()).put("label", c.getLabel()));
        }
        root.put("categories", categories);

        JSONArray features = new JSONArray();
        for (ServerFeatures.Feature f : ServerFeatures.Feature.values()) {
            JSONObject o = new JSONObject();
            o.put("key", f.getKey());
            o.put("scope", scopeName(f.getScope()));
            o.put("category", f.getCategory().name());
            o.put("label", f.getLabel());
            o.put("description", f.getDescription());
            o.put("type", f.getType().name().toLowerCase(Locale.ROOT));
            if (f.getScope() == Scope.SERVER) {
                o.put("default", f.format(f.getDefaultValue()));
            } else if (onlyWorldDefaults != null) {
                o.put("default", f.format(onlyWorldDefaults.get(f)));
            }
            o.put("vanilla", f.getVanillaText() == null ? JSONObject.NULL : f.getVanillaText());
            o.put("min", f.getMin());
            o.put("max", f.getMax());
            o.put("choices", new JSONArray(f.getChoices()));
            if (!f.getChoiceLabels().isEmpty()) {
                o.put("choiceLabels", new JSONObject(f.getChoiceLabels()));
            }
            o.put("restartRequired", f.isRestartRequired());
            features.put(o);
        }
        root.put("features", features);

        JSONArray rates = new JSONArray();
        for (ServerRates.Rate r : ServerRates.Rate.values()) {
            JSONObject o = new JSONObject();
            o.put("key", r.getKey());
            o.put("label", r.getLabel());
            o.put("description", r.getDescription());
            o.put("default", r.getDefaultValue());
            o.put("min", r.getMin());
            o.put("max", r.getMax());
            o.put("decimal", r.isDecimal());
            // the buffed channel rates are re-read by BuffedChannels every minute; the rest at the next start
            o.put("applies", r.getKey().startsWith("buffed") ? "minute" : "restart");
            rates.put(o);
        }
        root.put("rates", rates);
        // name -> every setting's value as saved text (the desktop app's Game Settings page fills its form from these)
        JSONObject presets = new JSONObject();
        for (ServerFeatures.Preset p : ServerFeatures.Preset.values()) {
            presets.put(p.getName(), new JSONObject(p.getValueTexts()));
        }
        root.put("presets", presets);

        JSONArray serverKeys = new JSONArray();
        JSONObject serverDefaults = new JSONObject();
        for (Feature f : Feature.values()) {
            if (f.getScope() == Scope.SERVER) {
                serverKeys.put(f.getKey());
                serverDefaults.put(f.getKey(), f.format(f.getDefaultValue()));
            }
        }
        root.put("server", new JSONObject().put("features", serverKeys).put("defaults", serverDefaults));
        JSONArray worldList = new JSONArray();
        if (worlds != null) {
            worlds.configured().forEach((worldId, world) -> worldList.put(identity(world, worlds)
                    .put("defaults", texts(worlds.state(worldId).profile().defaults().values()))));
        }
        root.put("worlds", worldList);
        return root;
    }

    /** {@link #active(WorldFeatureService)} with the running server's worlds. */
    public static JSONObject active() {
        return active(ServerFeatures.getWorldFeatures());
    }

    /** The values in effect now and at boot, the server-wide ones and each configured world's, and the rates. */
    public static JSONObject active(WorldFeatureService worlds) {
        JSONObject serverValues = new JSONObject();
        JSONObject serverAtBoot = new JSONObject();
        for (Feature f : Feature.values()) {
            if (f.getScope() == Scope.SERVER) {
                serverValues.put(f.getKey(), f.format(ServerFeatures.get(f)));
                serverAtBoot.put(f.getKey(), f.format(ServerFeatures.getAtBoot(f)));
            }
        }
        JSONArray worldList = new JSONArray();
        worlds.configured().forEach((worldId, world) -> {
            WorldFeatureService.State state = worlds.state(worldId);
            worldList.put(identity(world, worlds)
                    .put("revision", state.profile().revision())
                    .put("status", state.status().name())
                    .put("values", texts(state.runtime().values()))
                    .put("atBoot", texts(state.atBoot().values()))
                    .put("saved", texts(state.profile().saved().values())));
        });
        JSONObject rates = new JSONObject();
        for (ServerRates.Rate r : ServerRates.Rate.values()) {
            rates.put(r.getKey(), ServerRates.get(r));
        }
        JSONObject root = new JSONObject().put("version", VERSION).put("written", Instant.now().toString())
                .put("server", new JSONObject().put("values", serverValues).put("atBoot", serverAtBoot))
                .put("worlds", worldList).put("rates", rates);
        WorldConfig.Descriptor onlyWorld = onlyConfiguredWorld(worlds);
        if (onlyWorld != null) {
            WorldFeatureService.State state = worlds.state(onlyWorld.worldId());
            root.put("values", merged(texts(state.runtime().values()), serverValues));
            root.put("atBoot", merged(texts(state.atBoot().values()), serverAtBoot));
        }
        return root;
    }

    /** @return the registry's one world, or null with none or several (closed ones count) */
    public static WorldConfig.Descriptor onlyConfiguredWorld(WorldFeatureService worlds) {
        if (worlds == null || worlds.configured().size() != 1) {
            return null;
        }
        return worlds.configured().values().iterator().next();
    }

    /** enabled is whether this start runs the world: a close or a launch saved since changes it at the next start. */
    private static JSONObject identity(WorldConfig.Descriptor world, WorldFeatureService worlds) {
        return new JSONObject().put("id", world.worldId()).put("name", world.name())
                .put("type", WorldConfig.typeName(world.type())).put("enabled", worlds.runs(world.worldId()));
    }

    private static String scopeName(Scope scope) {
        return scope.name().toLowerCase(Locale.ROOT);
    }

    /** @return each setting as the text it is saved as, by key */
    private static JSONObject texts(Map<Feature, Object> values) {
        JSONObject res = new JSONObject();
        values.forEach((feature, value) -> res.put(feature.getKey(), feature.format(value)));
        return res;
    }

    private static JSONObject merged(JSONObject world, JSONObject server) {
        for (String key : server.keySet()) {
            world.put(key, server.get(key));
        }
        return world;
    }

    private static void write(Path file, JSONObject json) throws Exception {
        Path dir = file.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path tmp = Files.createTempFile(dir, file.getFileName().toString(), ".tmp");
        Files.writeString(tmp, json.toString(2), StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Called once while the server starts, after the world settings are in effect. Never throws. */
    public static void writeAtBoot() {
        try {
            write(DEFINITIONS, definitions());
        } catch (Exception e) {
            log.warn("[Features] Could not write " + DEFINITIONS + ": " + e.getMessage());
        }
        writeActive();
    }

    /** Called after every load or reload. Never throws. */
    public static void writeActive() {
        try {
            write(ACTIVE, active());
        } catch (Exception e) {
            log.warn("[Features] Could not write " + ACTIVE + ": " + e.getMessage());
        }
    }

    /** tools/build.ps1: java -cp run\server-new.jar net.swordie.ms.constants.DefinitionsExport run\definitions-new.json */
    public static void main(String[] args) throws Exception {
        Path file = args.length > 0 ? Path.of(args[0]) : NEW_BUILD;
        write(file, definitions(null));
    }
}
