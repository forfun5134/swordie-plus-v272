package net.swordie.ms.world.settings;

import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.registry.WorldRegistryImport;
import net.swordie.ms.world.registry.WorldRegistryService;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * The worlds and each world's game settings, made ready as the server starts and before anything reads them: the
 * world files' one-time import into the registry, the type changes saved for live worlds applied or dropped
 * ({@link WorldRegistryService#applyPendingTypes}), the registry's worlds and the worlds accounts are in, then
 * {@link WorldFeatureBootstrap}, all in one transaction, its result loaded, and the commit. A server that shares the
 * live database (test.readMostly) only reads them and writes nothing. Nothing is put in effect here; a failure rolls
 * the transaction back and says what to do, and the start opens nothing.
 */
public final class WorldSettingsStartup {
    private static final Logger log = LogManager.getLogger();

    /** The migration that makes the tables below. */
    public static final String MIGRATION = "V273_World_Feature_Profiles.sql";
    private static final List<String> TABLES = List.of(WorldFeatureBootstrap.TABLE, WorldFeatureStore.PROFILE_TABLE,
            WorldFeatureStore.VALUE_TABLE, WorldFeatureStore.LOG_TABLE);
    private static final List<String> REGISTRY_TABLES = List.of(WorldRegistryStore.TABLE,
            WorldRegistryStore.IMPORT_TABLE, WorldRegistryStore.FILES_TABLE);
    private static final String LIVE_SERVER_FIRST = "Start the live server once with this update first, then start "
            + "this test server again.";

    /** The world settings couldn't be made ready; the message says why. */
    public static final class NotReadyException extends Exception {
        NotReadyException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private WorldSettingsStartup() {
    }

    /**
     * @param connections     where the settings live; the service keeps it for later saves
     * @param worldDirectory  the world files (resources/world), read to define worlds only by the one-time import
     * @param legacyPreset    features.preset as the server reads it, for a first start after the upgrade
     * @param migratesOnStart whether this start ran the migrations, for the advice when the tables are missing
     * @param sharedLive      test.readMostly: the database is the live server's, so nothing is written to it (not
     *                        even a lock); whatever only the live server's own start can set up stops this start
     * @return every world's settings, loaded (and committed, unless shared); not yet in effect
     * @throws NotReadyException nothing was committed and nothing may open
     */
    public static WorldFeatureService prepare(WorldFeatureService.Connections connections, File worldDirectory,
                                              Preset legacyPreset, boolean migratesOnStart, boolean sharedLive)
            throws NotReadyException {
        Connection con;
        try {
            con = connections.open();
        } catch (SQLException e) {
            throw new NotReadyException("The database couldn't be reached for the world settings: " + e.getMessage(),
                    e);
        }
        WorldFeatureService service;
        try {
            service = sharedLive ? readOnly(con, connections, worldDirectory)
                    : setUp(con, connections, worldDirectory, legacyPreset, migratesOnStart);
        } catch (NotReadyException e) {
            close(con, e);
            throw e;
        }
        try {
            con.close();
        } catch (SQLException e) {
            throw new NotReadyException((sharedLive ? "The world settings were read" : "The world settings were set up "
                    + "and committed") + ", but their database connection couldn't be closed (" + e.getMessage()
                    + "): start again.", e);
        }
        return service;
    }

    private static WorldFeatureService setUp(Connection con, WorldFeatureService.Connections connections,
                                             File worldDirectory, Preset legacyPreset, boolean migratesOnStart)
            throws NotReadyException {
        try {
            con.setAutoCommit(false);
            List<String> missing = missingTables(con, TABLES);
            if (!missing.isEmpty()) {
                throw new NotReadyException(updateAdvice(missing, MIGRATION, migratesOnStart), null);
            }
            missing = missingTables(con, REGISTRY_TABLES);
            if (!missing.isEmpty()) {
                throw new NotReadyException(updateAdvice(missing, WorldRegistryImport.MIGRATION, migratesOnStart),
                        null);
            }
            if (!WorldRegistryImport.run(con, worldDirectory)) {
                reportChangedFiles(con, worldDirectory);
            }
            List<String> notices = WorldRegistryService.applyPendingTypes(con);
            WorldInventory.Snapshot inventory = WorldInventory.read(con);
            requireKnownWorlds(inventory);
            Map<Integer, Profile> profiles = WorldFeatureBootstrap.initialize(con, inventory, legacyPreset);
            WorldFeatureService service = new WorldFeatureService(connections);
            service.load(profiles, inventory);
            service.setStartNotices(notices);
            con.commit();
            notices.forEach(notice -> log.info("[World registry] " + notice));
            log.info(String.format("[World settings] Ready for world(s) %s; playing %s.", profiles.keySet(),
                    inventory.enabledIds()));
            return service;
        } catch (SQLException | IOException | RuntimeException e) {
            UnitOfWork.rollback(con, e);
            throw new NotReadyException("Setting up the world settings failed and was rolled back: " + e.getMessage(),
                    e);
        }
    }

    /** test.readMostly: reads, then rolls its reads back; no row is written or locked. */
    private static WorldFeatureService readOnly(Connection con, WorldFeatureService.Connections connections,
                                                File worldDirectory) throws NotReadyException {
        try {
            con.setAutoCommit(false);
            List<String> missing = missingTables(con, TABLES);
            missing.addAll(missingTables(con, REGISTRY_TABLES));
            if (!missing.isEmpty()) {
                throw new NotReadyException("This test server (test.readMostly) shares the live database, which "
                        + "doesn't have the tables each world and its game settings are kept in yet ("
                        + String.join(", ", missing) + "). " + LIVE_SERVER_FIRST, null);
            }
            if (!WorldRegistryStore.importCompleted(con)) {
                throw new NotReadyException("This test server (test.readMostly) shares the live database, where the "
                        + "world files haven't been imported into the world registry yet. " + LIVE_SERVER_FIRST, null);
            }
            reportChangedFiles(con, worldDirectory);
            WorldInventory.Snapshot inventory = WorldInventory.read(con);
            requireKnownWorlds(inventory);
            Map<Integer, Profile> profiles = WorldFeatureBootstrap.readWithoutWriting(con, inventory);
            WorldFeatureService service = new WorldFeatureService(connections);
            service.load(profiles, inventory);
            con.rollback();
            log.info(String.format("[World settings] Read for world(s) %s; playing %s (test.readMostly: nothing "
                    + "written).", profiles.keySet(), inventory.enabledIds()));
            return service;
        } catch (WorldFeatureBootstrap.NotSetUpException e) {
            UnitOfWork.rollback(con, e);
            throw new NotReadyException("This test server (test.readMostly) shares the live database, where "
                    + e.getMessage() + ". " + LIVE_SERVER_FIRST, e);
        } catch (SQLException | RuntimeException e) {
            UnitOfWork.rollback(con, e);
            throw new NotReadyException("Reading the world settings failed: " + e.getMessage(), e);
        }
    }

    /**
     * A world file that differs from what the import read, or is new, defines nothing now: only says so, once a start.
     * Files that can't be read only make that a warning: the worlds come from the registry either way.
     */
    private static void reportChangedFiles(Connection con, File worldDirectory) throws SQLException {
        List<String> changed;
        try {
            changed = WorldRegistryImport.filesChangedSince(con, worldDirectory);
        } catch (IOException e) {
            log.warn(String.format("[World registry] The world files in %s couldn't be checked against what was "
                    + "imported (%s); the worlds come from the registry, so the start goes on.",
                    worldDirectory.getPath(), e.getMessage()));
            return;
        }
        if (!changed.isEmpty()) {
            log.warn(String.format("[World registry] World file(s) %s in %s differ from what was imported or are new: "
                    + "nothing in them was applied. Worlds are managed from the launcher's Worlds tab now, not the "
                    + "world files.", changed, worldDirectory.getPath()));
        }
    }

    /** @throws IllegalStateException a world of the registry has a number the game has no world for */
    private static void requireKnownWorlds(WorldInventory.Snapshot inventory) {
        for (WorldConfig.Descriptor world : inventory.configured().values()) {
            try {
                WorldId.fromVal(world.worldId());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("World " + world.worldId() + " (" + world.name() + ") is in the world "
                        + "registry, but the game has no world with that number, so no world was made.", e);
            }
        }
    }

    private static List<String> missingTables(Connection con, List<String> tables) throws SQLException {
        List<String> missing = new ArrayList<>(tables);
        try (PreparedStatement ps = con.prepareStatement("SELECT TABLE_NAME FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN (" + String.join(", ",
                Collections.nCopies(tables.size(), "?")) + ")")) {
            for (int i = 0; i < tables.size(); i++) {
                ps.setString(i + 1, tables.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String present = rs.getString(1);
                    missing.removeIf(table -> table.equalsIgnoreCase(present));
                }
            }
        }
        return missing;
    }

    private static String updateAdvice(List<String> missing, String migration, boolean migratesOnStart) {
        String tables = "Each world and its game settings are kept in tables this database doesn't have yet ("
                + String.join(", ", missing) + "). ";
        if (migratesOnStart) {
            return tables + "The migrations ran without making them: check that sql/migration/" + migration
                    + " is there and what migration_history says about it, then start again.";
        }
        return tables + "Run the update first: start once with db.migrateOnStart=true in server.properties, or run "
                + "sql/migration/" + migration + " against the database, then start again.";
    }

    private static void close(Connection con, Exception failure) {
        try {
            con.close();
        } catch (SQLException e) {
            failure.addSuppressed(e);
        }
    }
}
