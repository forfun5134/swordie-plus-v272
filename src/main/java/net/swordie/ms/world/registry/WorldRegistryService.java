package net.swordie.ms.world.registry;

import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRefusal.Reason;
import net.swordie.ms.world.registry.WorldRegistryStore.StaleRevisionException;
import net.swordie.ms.world.settings.WorldFeatureBootstrap;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntPredicate;

/**
 * Creates, edits, launches, closes and deletes worlds by the {@link WorldRules}, each change written together with the
 * world's game settings in one transaction, then the settings service told. A change never touches a running world:
 * its channel count, a type change and opening or closing it wait for the next start. A refused change writes nothing.
 */
public final class WorldRegistryService {
    private static final Logger log = LogManager.getLogger();

    /** Who a start's type change is recorded as in the settings history. */
    static final String PENDING_TYPE_ACTOR = "pending type change";

    /** A change to a world's record: its name (world number), type or channel count; null leaves that as it is. */
    public record Edit(WorldId name, WorldType type, Integer channels) {
    }

    /** What a change wrote: the record as committed, the profile when it changed, and whether anything changed. */
    private record Written(WorldRecord record, Profile profile, boolean changed) {
    }

    @FunctionalInterface
    private interface Change {
        Written write(Connection con) throws SQLException, WorldRefusal;
    }

    private final WorldFeatureService.Connections connections;
    private final WorldFeatureService settings;
    private final IntPredicate running;
    /** The worlds known to have had a character, so only a world's first character writes. */
    private final Set<Integer> hadCharacter = ConcurrentHashMap.newKeySet();
    private volatile boolean hadCharacterRead;

    /**
     * @param connections where the registry and the settings live
     * @param settings    the world settings this start loaded, told of every change
     * @param running     whether this server process runs a world (by number)
     */
    public WorldRegistryService(WorldFeatureService.Connections connections, WorldFeatureService settings,
                                IntPredicate running) {
        this.connections = connections;
        this.settings = settings;
        this.running = running;
    }

    /** @return every record by world number, deleted ones included */
    public Map<Integer, WorldRecord> records() throws SQLException {
        try (Connection con = connections.open()) {
            return WorldRegistryStore.readAll(con);
        }
    }

    /**
     * A new world, not launched, with the preset for its type as its game settings. A deleted world's number is made
     * again from scratch.
     *
     * @throws WorldRefusal the name isn't offered or is taken, or the channel count isn't allowed
     */
    public WorldRecord create(WorldId name, WorldType type, int channels, String actor)
            throws WorldRefusal, SQLException {
        int worldId = name.getVal();
        String worldName = offeredName(worldId);
        requireRegistryType(type);
        checkChannels(worldId, channels);
        Written written = write(con -> {
            WorldRecord existing = WorldRegistryStore.lock(con, worldId);
            if (existing != null && !existing.deleted()) {
                throw nameTaken(worldId);
            }
            long revision = 0;
            if (existing != null) {
                revision = existing.revision() + 1;
                WorldRegistryStore.remove(con, worldId);
            }
            WorldRecord record = new WorldRecord(worldId, worldName, type, channels, false, null, false, null, false, false,
                    revision);
            WorldRegistryStore.insert(con, record, actor);
            Profile profile = WorldFeatureBootstrap.resetToType(con, record.descriptor(), actor);
            return new Written(WorldRegistryStore.read(con, worldId), profile, true);
        });
        follow(written.record(), () -> settings.worldAdded(written.record().descriptor(), written.profile()));
        log.info(String.format("[World registry] %s created %s.", actor, describe(written.record())));
        return written.record();
    }

    /**
     * Renames a world that was never launched (keeping its type, channels and settings), changes its type (at once,
     * with its settings reset to the type's preset, or at the next start for a running world) or its channel count
     * (for the next start).
     *
     * @throws WorldRefusal the record changed since expectedRevision, or the rules don't allow the change
     */
    public WorldRecord edit(int worldId, long expectedRevision, Edit edit, String actor)
            throws WorldRefusal, SQLException {
        boolean runs = running.test(worldId);
        if (edit.type() != null) {
            requireRegistryType(edit.type());
        }
        int targetId = edit.name() == null ? worldId : edit.name().getVal();
        boolean renamed = targetId != worldId;
        Written written = write(con -> {
            WorldRecord record = current(con, worldId, expectedRevision);
            String name = record.name();
            if (renamed) {
                if (runs || !WorldRules.nameEditable(record)) {
                    throw WorldRefusal.of(Reason.NAME_LOCKED, worldId, "World " + worldId + " was launched, so its "
                            + "name can't change");
                }
                name = offeredName(targetId);
            }
            WorldType type = record.type();
            WorldType pendingType = record.pendingType();
            boolean resetSettings = false;
            WorldType wanted = edit.type();
            if (wanted != null && wanted != (pendingType == null ? type : pendingType)) {
                if (!WorldRules.typeEditable(record)) {
                    throw WorldRefusal.of(Reason.TYPE_LOCKED, worldId, "A character was made on world " + worldId
                            + ", so its type can't change");
                }
                if (runs) {
                    pendingType = wanted == type ? null : wanted;
                } else {
                    resetSettings = wanted != type;
                    type = wanted;
                    pendingType = null;
                }
            }
            int channels = edit.channels() == null ? record.channels() : edit.channels();
            if (channels != record.channels() || renamed) {
                checkChannels(targetId, channels);
            }
            WorldRecord next = new WorldRecord(targetId, name, type, channels, record.open(), record.firstOpenedAt(),
                    record.hadCharacter(), pendingType, record.typeUnverified(), false, record.revision());
            if (next.equals(record)) {
                return new Written(record, null, false);
            }
            if (renamed) {
                return rename(con, record, next, resetSettings, actor);
            }
            WorldRecord saved = update(con, next, expectedRevision, actor);
            Profile profile = resetSettings ? WorldFeatureBootstrap.resetToType(con, saved.descriptor(), actor) : null;
            return new Written(saved, profile, true);
        });
        if (!written.changed()) {
            return written.record();
        }
        follow(written.record(), () -> {
            if (renamed) {
                settings.worldRemoved(worldId);
                settings.worldAdded(written.record().descriptor(), written.profile());
            } else {
                changedInSettings(written.record(), written.profile());
            }
        });
        log.info(String.format("[World registry] %s changed world %d: now %s.", actor, worldId,
                describe(written.record())));
        return written.record();
    }

    /**
     * Launches, closes, reopens or cancels either; the world changes at the next start. A world number the client
     * doesn't show is only kept open: a world it runs can't be launched again.
     *
     * @throws WorldRefusal the record changed since expectedRevision, or the world can't be launched
     */
    public WorldRecord setOpen(int worldId, long expectedRevision, boolean open, String actor)
            throws WorldRefusal, SQLException {
        boolean runs = running.test(worldId);
        Written written = write(con -> {
            WorldRecord record = current(con, worldId, expectedRevision);
            if (record.open() == open) {
                return new Written(record, null, false);
            }
            if (open && !runs) {
                offeredName(worldId);
                if (record.channels() < WorldRules.MIN_CHANNELS) {
                    checkChannels(worldId, record.channels());
                }
            }
            WorldRecord next = new WorldRecord(worldId, record.name(), record.type(), record.channels(), open,
                    record.firstOpenedAt(), record.hadCharacter(), record.pendingType(), record.typeUnverified(), false,
                    record.revision());
            return new Written(update(con, next, expectedRevision, actor), null, true);
        });
        if (written.changed()) {
            follow(written.record(), () -> changedInSettings(written.record(), null));
            log.info(String.format("[World registry] %s %s world %d (%s) from the next start (revision %d).", actor,
                    open ? "opened" : "closed", worldId, written.record().name(), written.record().revision()));
        }
        return written.record();
    }

    /**
     * Marks the world deleted and removes its game settings; its accounts and characters stay as they are. The number
     * is offered again, and a world made with it starts from scratch.
     *
     * @throws WorldRefusal the record changed since expectedRevision, the world runs, or it had a character (a
     *                      character found there without the record saying so is recorded, and refuses it too, with
     *                      the record's new {@link WorldRefusal#REVISION})
     */
    public void delete(int worldId, long expectedRevision, String actor) throws WorldRefusal, SQLException {
        boolean runs = running.test(worldId);
        Written written = write(con -> {
            WorldRecord record = current(con, worldId, expectedRevision);
            if (!WorldRules.deletable(record, runs)) {
                throw runs ? WorldRefusal.of(Reason.WORLD_RUNNING, worldId, "World " + worldId + " runs, so it can't "
                        + "be deleted") : hasHadCharacter(worldId);
            }
            if (WorldRegistryStore.hasCharacters(con, worldId)) {
                WorldRegistryStore.markHadCharacter(con, worldId);
                return new Written(WorldRegistryStore.read(con, worldId), null, false);
            }
            WorldRecord next = new WorldRecord(worldId, record.name(), record.type(), record.channels(), false,
                    record.firstOpenedAt(), record.hadCharacter(), null, record.typeUnverified(), true,
                    record.revision());
            WorldRecord saved = update(con, next, expectedRevision, actor);
            WorldFeatureStore.deleteProfile(con, worldId);
            return new Written(saved, null, true);
        });
        if (!written.changed()) {
            hadCharacter.add(worldId);
            long revision = written.record().revision();
            log.warn(String.format("[World registry] %s couldn't delete world %d: it has characters its record didn't "
                    + "count, which it does now (revision %d).", actor, worldId, revision));
            throw new WorldRefusal(Reason.HAS_HAD_CHARACTER, String.format("World %d has characters, so it can't be "
                    + "deleted; its record didn't count them and now does (revision %d)", worldId, revision),
                    Map.of("worldId", worldId, WorldRefusal.REVISION, revision));
        }
        follow(written.record(), () -> settings.worldRemoved(worldId));
        log.info(String.format("[World registry] %s deleted world %d (%s) and its game settings (revision %d).", actor,
                worldId, written.record().name(), written.record().revision()));
    }

    /**
     * Records that a character was made on the world, once: a world already known to have had one writes nothing.
     *
     * @throws SQLException it couldn't be recorded; the next character tries again
     */
    public void characterMade(int worldId) throws SQLException {
        if (!hadCharacterRead) {
            readHadCharacter();
        }
        if (hadCharacter.contains(worldId)) {
            return;
        }
        try (Connection con = connections.open()) {
            con.setAutoCommit(false);
            try {
                WorldRegistryStore.markHadCharacter(con, worldId);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                UnitOfWork.rollback(con, e);
                throw e;
            }
        }
        hadCharacter.add(worldId);
        log.info(String.format("[World registry] World %d had its first character.", worldId));
    }

    /**
     * Applies or drops, in a start's transaction and before the profiles load, the type changes saved for live worlds:
     * applied with the new type's preset as the world's game settings while no character was made there, dropped
     * otherwise. A character found there without the record saying so is recorded first.
     *
     * @return one line per world, saying what was applied or dropped
     */
    public static List<String> applyPendingTypes(Connection con) throws SQLException {
        List<String> notices = new ArrayList<>();
        for (WorldRecord pending : WorldRegistryStore.readAll(con).values()) {
            if (pending.deleted() || pending.pendingType() == null) {
                continue;
            }
            WorldRecord record = pending;
            if (!record.hadCharacter() && WorldRegistryStore.hasCharacters(con, record.worldId())) {
                WorldRegistryStore.markHadCharacter(con, record.worldId());
                record = WorldRegistryStore.read(con, record.worldId());
            }
            boolean applies = WorldRules.typeEditable(record);
            WorldRecord next = new WorldRecord(record.worldId(), record.name(),
                    applies ? record.pendingType() : record.type(), record.channels(), record.open(),
                    record.firstOpenedAt(), record.hadCharacter(), null, record.typeUnverified(), false,
                    record.revision());
            try {
                WorldRegistryStore.update(con, next, record.revision(), PENDING_TYPE_ACTOR);
            } catch (StaleRevisionException e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
            if (applies) {
                WorldFeatureBootstrap.resetToType(con, next.descriptor(), PENDING_TYPE_ACTOR);
                notices.add(String.format("World %d (%s) is %s now, with its type's preset as its game settings.",
                        record.worldId(), record.name(), WorldConfig.typeName(next.type())));
            } else {
                notices.add(String.format("World %d (%s) stays %s: the change to %s was dropped because a character "
                        + "was made there.", record.worldId(), record.name(), WorldConfig.typeName(record.type()),
                        WorldConfig.typeName(record.pendingType())));
            }
        }
        return notices;
    }

    private Written rename(Connection con, WorldRecord record, WorldRecord next, boolean resetSettings, String actor)
            throws SQLException, WorldRefusal {
        int worldId = record.worldId();
        int targetId = next.worldId();
        WorldRecord target = WorldRegistryStore.lock(con, targetId);
        if (target != null && !target.deleted()) {
            throw nameTaken(targetId);
        }
        long revision = Math.max(record.revision(), target == null ? 0 : target.revision()) + 1;
        if (WorldRegistryStore.hasAccounts(con, worldId)) {
            // a deleted marker keeps a later start from giving the accounts' old world a profile again
            update(con, new WorldRecord(worldId, record.name(), record.type(), record.channels(), false,
                    record.firstOpenedAt(), record.hadCharacter(), null, record.typeUnverified(), true,
                    record.revision()), record.revision(), actor);
        } else {
            WorldRegistryStore.remove(con, worldId);
        }
        if (target != null) {
            WorldRegistryStore.remove(con, targetId);
        }
        WorldRegistryStore.insert(con, new WorldRecord(targetId, next.name(), next.type(), next.channels(),
                next.open(), next.firstOpenedAt(), next.hadCharacter(), next.pendingType(), next.typeUnverified(),
                false, revision), actor);
        WorldFeatureStore.deleteProfile(con, targetId);
        boolean moved = WorldFeatureStore.moveProfile(con, worldId, targetId);
        WorldRecord saved = WorldRegistryStore.read(con, targetId);
        Profile profile = moved && !resetSettings ? WorldFeatureStore.read(con, targetId)
                : WorldFeatureBootstrap.resetToType(con, saved.descriptor(), actor);
        return new Written(saved, profile, true);
    }

    /**
     * Tells this start's world settings of a committed change. If they can't follow it, the change still stands: it is
     * logged, and the next start reads the registry.
     */
    private void follow(WorldRecord saved, Runnable update) {
        try {
            update.run();
        } catch (RuntimeException e) {
            log.error(String.format("[World registry] World %d's change was saved (revision %d), but this start's "
                    + "world settings couldn't follow it; the next start reads it from the registry.", saved.worldId(),
                    saved.revision()), e);
        }
    }

    /** A world the import found only accounts in stays out of the configured worlds until a start reopens it. */
    private void changedInSettings(WorldRecord record, Profile profile) {
        if (record.typeUnverified() && !settings.configured().containsKey(record.worldId())) {
            if (profile != null) {
                settings.applyCommitted(profile);
            }
            return;
        }
        settings.worldChanged(record.descriptor(), profile);
    }

    private synchronized void readHadCharacter() throws SQLException {
        if (hadCharacterRead) {
            return;
        }
        for (WorldRecord record : records().values()) {
            if (record.hadCharacter()) {
                hadCharacter.add(record.worldId());
            }
        }
        hadCharacterRead = true;
    }

    private Written write(Change change) throws WorldRefusal, SQLException {
        try (Connection con = connections.open()) {
            con.setAutoCommit(false);
            try {
                Written written = change.write(con);
                con.commit();
                return written;
            } catch (WorldRefusal | SQLException | RuntimeException e) {
                UnitOfWork.rollback(con, e);
                throw e;
            }
        }
    }

    /** @return the world's record, locked, at the revision the change was made against */
    private static WorldRecord current(Connection con, int worldId, long expectedRevision)
            throws SQLException, WorldRefusal {
        WorldRecord record = WorldRegistryStore.lock(con, worldId);
        if (record == null || record.deleted()) {
            throw WorldRefusal.of(Reason.WORLD_NOT_FOUND, worldId, "The world registry has no world " + worldId);
        }
        if (record.revision() != expectedRevision) {
            throw stale(worldId, expectedRevision, record.revision());
        }
        return record;
    }

    private static WorldRecord update(Connection con, WorldRecord next, long expectedRevision, String actor)
            throws SQLException, WorldRefusal {
        try {
            return WorldRegistryStore.update(con, next, expectedRevision, actor);
        } catch (StaleRevisionException e) {
            throw stale(e.getWorldId(), e.getExpected(), e.getActual());
        }
    }

    private static WorldRefusal stale(int worldId, long expected, long actual) {
        return new WorldRefusal(Reason.STALE_REVISION, String.format("World %d's record is at revision %d, not %d: "
                + "someone changed it in between", worldId, actual, expected),
                Map.of("worldId", worldId, "expected", expected, "actual", actual));
    }

    private static String describe(WorldRecord record) {
        return String.format("world %d (%s): %s%s, %d channel(s), revision %d", record.worldId(), record.name(),
                WorldConfig.typeName(record.type()), record.pendingType() == null ? ""
                        : ", becoming " + WorldConfig.typeName(record.pendingType()) + " at the next start",
                record.channels(), record.revision());
    }

    private static WorldRefusal hasHadCharacter(int worldId) {
        return WorldRefusal.of(Reason.HAS_HAD_CHARACTER, worldId, "A character was made on world " + worldId
                + ", so it can't be deleted");
    }

    private static WorldRefusal nameTaken(int worldId) {
        return WorldRefusal.of(Reason.NAME_TAKEN, worldId, "World " + worldId + " is already in the world registry");
    }

    /** @throws WorldRefusal the client doesn't show this world number with a name of its own */
    private static String offeredName(int worldId) throws WorldRefusal {
        String name = WorldNames.serverName(worldId);
        if (name == null) {
            throw WorldRefusal.of(Reason.NAME_NOT_OFFERED, worldId, "World " + worldId + " isn't one the client shows "
                    + "at world select");
        }
        return name;
    }

    private static void checkChannels(int worldId, int channels) throws WorldRefusal {
        WorldRules.checkChannels(worldId, channels, ServerConstants.LOGIN_PORT, reservedPorts());
    }

    /** The login, launcher API and web API ports, and the web API's HTTPS port when it is on. */
    private static Set<Integer> reservedPorts() {
        Set<Integer> ports = new HashSet<>(List.of(ServerConstants.LOGIN_PORT, ServerConstants.CLIENT_API_PORT,
                ServerConstants.WEB_API_PORT));
        if (ServerConstants.WEB_HTTPS_PORT > 0) {
            ports.add(ServerConstants.WEB_HTTPS_PORT);
        }
        return ports;
    }

    /** @throws IllegalArgumentException the registry keeps only Interactive and Heroic worlds */
    private static void requireRegistryType(WorldType type) {
        if (type != WorldConfig.parseWorldType(WorldConfig.typeName(type))) {
            throw new IllegalArgumentException("A world is Interactive or Heroic, not " + type);
        }
    }
}
