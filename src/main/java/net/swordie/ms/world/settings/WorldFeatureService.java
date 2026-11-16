package net.swordie.ms.world.settings;

import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldFeatureStore.StaleRevisionException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Each world's game settings while the server runs: its saved profile, the values in effect (runtime) and the values
 * it started with (atBoot). A save puts its live settings in effect in that world only; a setting that needs a
 * restart keeps its start value until the next start. A world that wasn't enabled when the service loaded keeps the
 * values it had then, for offline work: its saves wait for a start that runs it.
 * <p>
 * Every world's state is immutable and replaced whole, so a reader sees one world's settings from one moment.
 */
public final class WorldFeatureService {
    private static final Logger log = LogManager.getLogger();

    @FunctionalInterface
    public interface Connections {
        Connection open() throws SQLException;
    }

    /** Called after a save changed values in effect, with the world and the settings that changed. */
    @FunctionalInterface
    public interface Listener {
        void changed(int worldId, Set<Feature> changed);
    }

    public enum ApplyStatus {
        /** every saved value is in effect */
        APPLIED,
        /** a setting that needs a restart is saved with another value than the one in effect */
        PENDING_RESTART,
        /** the world wasn't enabled when the server started; its saved values apply at a start that runs it */
        WAITING_FOR_START,
        /** saved, but reading it back failed, so the values in effect were kept; {@link #reload} retries */
        SAVED_NOT_APPLIED
    }

    /**
     * @param runtime the values in effect (a world that isn't enabled keeps those it had when the service loaded)
     * @param atBoot  the values in effect when the service loaded
     * @param enabled the world was enabled when the service loaded, so its runtime values are in play
     */
    public record State(Profile profile, FeatureValues runtime, FeatureValues atBoot, ApplyStatus status,
                        boolean enabled) {
    }

    private final Connections connections;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    /** By world id; null until {@link #load}. Replaced whole under this object's lock. */
    private volatile Map<Integer, State> states;
    /** The registry's worlds as saved, by world id; empty when the service was loaded without them. */
    private volatile Map<Integer, WorldConfig.Descriptor> configured = Map.of();
    private volatile List<String> startNotices = List.of();

    public WorldFeatureService(Connections connections) {
        this.connections = connections;
    }

    /**
     * {@link #load(Map, Set)} with the worlds the start found: the registry's open worlds are the worlds it runs, and
     * its worlds are kept as the configured worlds (accounts' worlds without a record aren't among them).
     */
    public synchronized void load(Map<Integer, Profile> profiles, WorldInventory.Snapshot inventory) {
        load(profiles, inventory.enabledIds());
        configured = inventory.configured();
    }

    /**
     * @return the registry's worlds the start read, with the changes saved since ({@link #worldChanged}), open
     * (enabled) or not, by world id
     */
    public Map<Integer, WorldConfig.Descriptor> configured() {
        return configured;
    }

    /**
     * Puts every profile in effect as the server starts: an enabled world plays its saved values, and every other
     * world keeps them for offline work. Called once.
     *
     * @param enabledIds the worlds this start runs; each needs a profile
     */
    public synchronized void load(Map<Integer, Profile> profiles, Set<Integer> enabledIds) {
        if (states != null) {
            throw new IllegalStateException("The world settings are already loaded");
        }
        for (int worldId : enabledIds) {
            if (!profiles.containsKey(worldId)) {
                throw new IllegalArgumentException("World " + worldId + " is enabled but has no game settings");
            }
        }
        Map<Integer, State> loaded = new TreeMap<>();
        for (Profile profile : profiles.values()) {
            boolean enabled = enabledIds.contains(profile.worldId());
            loaded.put(profile.worldId(), new State(profile, profile.saved(), profile.saved(),
                    enabled ? ApplyStatus.APPLIED : ApplyStatus.WAITING_FOR_START, enabled));
        }
        states = Collections.unmodifiableMap(loaded);
    }

    /** @return whether the world was enabled when the service loaded, so this start runs it */
    public boolean runs(int worldId) {
        Map<Integer, State> loaded = states;
        State state = loaded == null ? null : loaded.get(worldId);
        return state != null && state.enabled();
    }

    /** @throws IllegalArgumentException the world has no game settings */
    public State state(int worldId) {
        Map<Integer, State> loaded = states;
        if (loaded == null) {
            throw new IllegalStateException("The world settings aren't loaded yet");
        }
        State state = loaded.get(worldId);
        if (state == null) {
            throw new IllegalArgumentException("World " + worldId + " has no game settings");
        }
        return state;
    }

    /**
     * Saves changes to one world and commits them, then reads them back and puts them in effect. A failure before the
     * commit leaves everything as it was and is thrown; once committed, a failed readback only keeps the values in
     * effect and reports {@link ApplyStatus#SAVED_NOT_APPLIED}.
     *
     * @param expectedRevision the profile revision the changes were made against
     * @throws StaleRevisionException   someone saved this world in between; nothing was written
     * @throws IllegalArgumentException the world has no game settings or a change isn't valid; nothing was written
     */
    public State save(int worldId, long expectedRevision, Map<Feature, Object> changes, String actor)
            throws SQLException, StaleRevisionException {
        State before = state(worldId);
        Connection con = connections.open();
        try {
            Profile committed;
            try {
                con.setAutoCommit(false);
                committed = WorldFeatureStore.save(con, worldId, expectedRevision, changes, actor);
                con.commit();
            } catch (SQLException | StaleRevisionException | RuntimeException e) {
                UnitOfWork.rollback(con, e);
                throw e;
            }
            if (committed.revision() == expectedRevision) {
                return state(worldId);
            }
            log.info(String.format("[World settings] %s saved world %d (revision %d): %s", actor, worldId,
                    committed.revision(), describeChanges(before.profile().saved(), committed.saved())));
            return applyReadBack(con, committed);
        } finally {
            close(con, worldId);
        }
    }

    /** Puts a save the caller committed on this connection in effect, as {@link #save} does after its own commit. */
    public State applyReadBack(Connection con, Profile committed) {
        int worldId = committed.worldId();
        try {
            Profile readBack = WorldFeatureStore.read(con, worldId);
            con.rollback();
            if (readBack == null) {
                throw new IllegalStateException("its profile is gone");
            }
            return applyCommitted(readBack);
        } catch (SQLException | RuntimeException e) {
            log.error(String.format("[World settings] World %d's saved settings (revision %d) couldn't be read back, "
                    + "so the ones in effect were kept; reloading the world applies them.", worldId,
                    committed.revision()), e);
            return markNotApplied(committed);
        }
    }

    /**
     * Puts a committed profile in effect in its world (its live settings; restart ones keep their start values). An
     * older revision than the one in effect is ignored.
     *
     * @return the world's state now
     */
    public State applyCommitted(Profile profile) {
        State next;
        Set<Feature> changed;
        synchronized (this) {
            State current = state(profile.worldId());
            if (profile.revision() < current.profile().revision()) {
                return current;
            }
            next = current.enabled() ? applied(current, profile)
                    : new State(profile, current.runtime(), current.atBoot(), ApplyStatus.WAITING_FOR_START, false);
            changed = changes(current.runtime(), next.runtime());
            publish(next);
        }
        if (!changed.isEmpty()) {
            notifyListeners(profile.worldId(), changed);
        }
        return next;
    }

    /** Reads a world's saved profile again and puts it in effect: the retry for {@link ApplyStatus#SAVED_NOT_APPLIED}. */
    public State reload(int worldId) throws SQLException {
        state(worldId);
        Profile profile;
        try (Connection con = connections.open()) {
            con.setAutoCommit(false);
            profile = WorldFeatureStore.read(con, worldId);
            con.rollback();
        }
        if (profile == null) {
            throw new IllegalStateException("World " + worldId + " has no saved game settings to reload");
        }
        return applyCommitted(profile);
    }

    /**
     * A world the registry gained while the server runs: its profile is kept for offline work and waits for a start
     * that runs it.
     *
     * @throws IllegalStateException this start runs a world with that number
     */
    public synchronized void worldAdded(WorldConfig.Descriptor world, Profile profile) {
        State current = loadedStates().get(world.worldId());
        if (current != null && current.enabled()) {
            throw new IllegalStateException("World " + world.worldId() + " runs, so it can't be added");
        }
        publish(new State(profile, profile.saved(), profile.saved(), ApplyStatus.WAITING_FOR_START, false));
        putConfigured(world);
    }

    /**
     * A world's record changed: its descriptor is replaced. A given profile replaces the saved profile of a world this
     * start doesn't run, which keeps the values it had for offline work until a start runs it.
     *
     * @param profileOrNull the world's profile as committed, or null when it didn't change; one older than the profile
     *                      in effect is ignored, as {@link #applyCommitted} does
     * @throws IllegalArgumentException the world has no game settings
     * @throws IllegalStateException    a profile was given for a world this start runs, whose values only a save or
     *                                  the next start change
     */
    public synchronized void worldChanged(WorldConfig.Descriptor world, Profile profileOrNull) {
        State current = state(world.worldId());
        if (profileOrNull != null) {
            if (current.enabled()) {
                throw new IllegalStateException("World " + world.worldId() + " runs, so its game settings change only "
                        + "by a save or at the next start");
            }
            if (profileOrNull.revision() >= current.profile().revision()) {
                publish(new State(profileOrNull, current.runtime(), current.atBoot(), ApplyStatus.WAITING_FOR_START,
                        false));
            }
        }
        putConfigured(world);
    }

    /**
     * A world the registry no longer has under this number (deleted, or renamed before its launch).
     *
     * @throws IllegalStateException this start runs it
     */
    public synchronized void worldRemoved(int worldId) {
        Map<Integer, State> loaded = loadedStates();
        State current = loaded.get(worldId);
        if (current != null && current.enabled()) {
            throw new IllegalStateException("World " + worldId + " runs, so it can't be removed");
        }
        Map<Integer, State> next = new TreeMap<>(loaded);
        next.remove(worldId);
        states = Collections.unmodifiableMap(next);
        Map<Integer, WorldConfig.Descriptor> worlds = new TreeMap<>(configured);
        worlds.remove(worldId);
        configured = Collections.unmodifiableMap(worlds);
    }

    /** @return what this start did with the type changes saved for live worlds, applied or dropped */
    public List<String> startNotices() {
        return startNotices;
    }

    void setStartNotices(List<String> notices) {
        startNotices = List.copyOf(notices);
    }

    private Map<Integer, State> loadedStates() {
        Map<Integer, State> loaded = states;
        if (loaded == null) {
            throw new IllegalStateException("The world settings aren't loaded yet");
        }
        return loaded;
    }

    private void putConfigured(WorldConfig.Descriptor world) {
        Map<Integer, WorldConfig.Descriptor> worlds = new TreeMap<>(configured);
        worlds.put(world.worldId(), world);
        configured = Collections.unmodifiableMap(worlds);
    }

    /** Runs after a save changed values in effect, on the saving thread: keep it short. */
    public void addListener(Listener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private static State applied(State current, Profile profile) {
        Map<Feature, Object> runtime = new EnumMap<>(Feature.class);
        boolean pendingRestart = false;
        for (Map.Entry<Feature, Object> e : profile.saved().values().entrySet()) {
            Feature feature = e.getKey();
            Object value = e.getValue();
            if (feature.isRestartRequired()) {
                value = current.atBoot().get(feature);
                pendingRestart |= !value.equals(e.getValue());
            }
            runtime.put(feature, value);
        }
        return new State(profile, new FeatureValues(runtime), current.atBoot(),
                pendingRestart ? ApplyStatus.PENDING_RESTART : ApplyStatus.APPLIED, true);
    }

    private synchronized State markNotApplied(Profile committed) {
        State current = state(committed.worldId());
        if (current.profile().revision() >= committed.revision()) {
            return current;
        }
        State next = new State(committed, current.runtime(), current.atBoot(), ApplyStatus.SAVED_NOT_APPLIED,
                current.enabled());
        publish(next);
        return next;
    }

    private void publish(State state) {
        Map<Integer, State> next = new TreeMap<>(states);
        next.put(state.profile().worldId(), state);
        states = Collections.unmodifiableMap(next);
    }

    private static Set<Feature> changes(FeatureValues before, FeatureValues after) {
        Set<Feature> changed = EnumSet.noneOf(Feature.class);
        after.values().forEach((feature, value) -> {
            if (!value.equals(before.get(feature))) {
                changed.add(feature);
            }
        });
        return Collections.unmodifiableSet(changed);
    }

    private static String describeChanges(FeatureValues before, FeatureValues after) {
        List<String> described = new ArrayList<>();
        for (Feature feature : changes(before, after)) {
            described.add(feature.getKey() + "=" + feature.format(after.get(feature)));
        }
        return String.join(", ", described);
    }

    private void notifyListeners(int worldId, Set<Feature> changed) {
        for (Listener listener : listeners) {
            try {
                listener.changed(worldId, changed);
            } catch (RuntimeException e) {
                log.warn("[World settings] A listener failed for world " + worldId + ": " + e);
            }
        }
    }

    private static void close(Connection con, int worldId) {
        try {
            con.close();
        } catch (SQLException e) {
            log.warn("[World settings] Couldn't close the connection after saving world " + worldId + ": " + e);
        }
    }
}
