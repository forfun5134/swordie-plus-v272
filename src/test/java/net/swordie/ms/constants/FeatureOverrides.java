package net.swordie.ms.constants;

import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Origin;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;

import java.lang.reflect.Field;
import java.sql.SQLException;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Overrides settings without a database; clear restores the snapshots and the world settings registry from before the
 * first override.
 */
public final class FeatureOverrides {
    private static final WorldFeatureService.Connections NO_DATABASE = () -> {
        throw new SQLException("Overridden world settings have no database");
    };
    private static Object previousActive;
    private static Object previousBoot;
    private static boolean overridden;
    private static Object previousWorldFeatures;
    private static boolean worldFeaturesOverridden;
    private static final Map<Integer, Map<ServerFeatures.Feature, Object>> worlds = new TreeMap<>();

    private FeatureOverrides() {
    }

    /**
     * Gives a running world these settings, its other world settings their defaults. Game code reads them as it reads
     * the installed ones, through the world of the account, character or map that owns the read.
     */
    public static synchronized void setWorld(int worldId, Map<ServerFeatures.Feature, Object> values) {
        Map<ServerFeatures.Feature, Object> saved = worldScope(ServerFeatures.defaults());
        saved.putAll(values);
        worlds.put(worldId, saved);
        FeatureValues defaults = new FeatureValues(worldScope(ServerFeatures.defaults()));
        Map<Integer, Profile> profiles = new TreeMap<>();
        worlds.forEach((id, world) -> profiles.put(id, new Profile(id, Origin.LEGACY, null,
                WorldFeatureStore.CATALOGUE_REVISION, 0, new FeatureValues(world), defaults)));
        WorldFeatureService service = new WorldFeatureService(NO_DATABASE);
        service.load(profiles, profiles.keySet());
        installWorldFeatures(service);
    }

    /** @return one world's settings: these values, its other settings their defaults (nothing is installed) */
    public static FeatureValues worldValues(Map<ServerFeatures.Feature, Object> values) {
        Map<ServerFeatures.Feature, Object> world = worldScope(ServerFeatures.defaults());
        world.putAll(values);
        return new FeatureValues(world);
    }

    /** Installs a loaded service as the server's world settings, as the start does. */
    public static synchronized void installWorldFeatures(WorldFeatureService service) {
        try {
            Field registry = field("worldFeatures");
            if (!worldFeaturesOverridden) {
                previousWorldFeatures = registry.get(null);
                worldFeaturesOverridden = true;
            }
            registry.set(null, service);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /**
     * Puts server-wide settings in effect for a test.
     *
     * @throws IllegalArgumentException a world setting: those have no server-wide value, see {@link #setWorld}
     */
    public static synchronized void set(Map<ServerFeatures.Feature, Object> values) {
        for (ServerFeatures.Feature feature : values.keySet()) {
            if (feature.getScope() != Scope.SERVER) {
                throw new IllegalArgumentException(feature.getKey() + " is a world setting: use setWorld");
            }
        }
        Map<ServerFeatures.Feature, Object> snapshot = new EnumMap<>(ServerFeatures.defaults());
        snapshot.putAll(values);
        try {
            Field active = field("active");
            if (!overridden) {
                previousActive = active.get(null);
                previousBoot = field("atBoot").get(null);
                overridden = true;
            }
            active.set(null, Collections.unmodifiableMap(snapshot));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    public static synchronized void clear() {
        try {
            if (overridden) {
                field("active").set(null, previousActive);
                field("atBoot").set(null, previousBoot);
                previousActive = null;
                previousBoot = null;
                overridden = false;
            }
            if (worldFeaturesOverridden) {
                field("worldFeatures").set(null, previousWorldFeatures);
                previousWorldFeatures = null;
                worldFeaturesOverridden = false;
            }
            worlds.clear();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** @return the world settings among these (a preset or snapshot also holds the server-wide ones) */
    public static Map<ServerFeatures.Feature, Object> worldScope(Map<ServerFeatures.Feature, Object> all) {
        Map<ServerFeatures.Feature, Object> world = new EnumMap<>(ServerFeatures.Feature.class);
        all.forEach((feature, value) -> {
            if (feature.getScope() == Scope.WORLD) {
                world.put(feature, value);
            }
        });
        return world;
    }

    private static Field field(String name) throws NoSuchFieldException {
        Field field = ServerFeatures.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
