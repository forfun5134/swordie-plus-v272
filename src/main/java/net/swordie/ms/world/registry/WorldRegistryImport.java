package net.swordie.ms.world.registry;

import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.settings.WorldInventory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Copies the world files into the registry once, on the first start after the update: one record per world file,
 * enabled or not, and one for every world accounts are in that has no file. Each file's SHA-256 is kept, so a later
 * start can say which files changed; it never reads them to define a world again. The files stay as they are.
 * <p>
 * Everything runs in the caller's transaction and nothing is committed or rolled back here.
 */
public final class WorldRegistryImport {
    private static final Logger log = LogManager.getLogger();

    /** The migration that makes the registry's tables. */
    public static final String MIGRATION = "V275_World_Registry.sql";
    static final String IMPORT_ACTOR = "world file import";
    /** A world only accounts are in: the import can't know its channel count, so it starts with the fewest. */
    private static final int ACCOUNT_ONLY_CHANNELS = 1;
    private static final String DIGEST_ALGORITHM = "SHA-256";

    private WorldRegistryImport() {
    }

    /**
     * @param con            a connection in a transaction: autocommit would release the import row's lock after each
     *                       statement and keep half an import when one fails
     * @param worldDirectory the world files (resources/world)
     * @return true when this call imported, false when the import had already been done
     * @throws IllegalArgumentException the connection commits each statement, or a world file is malformed (see
     *                                  {@link WorldConfig#describe}); nothing was written
     * @throws IllegalStateException    two world files have the same world id, the registry has records from before
     *                                  the import, or what was written doesn't match the files
     */
    public static boolean run(Connection con, File worldDirectory) throws SQLException, IOException {
        if (con.getAutoCommit()) {
            throw new IllegalArgumentException("The world files are imported in one transaction, not with autocommit");
        }
        if (lockImport(con)) {
            return false;
        }
        Map<Integer, WorldRecord> before = WorldRegistryStore.readAll(con);
        if (!before.isEmpty()) {
            throw new IllegalStateException("The world registry already has world(s) " + before.keySet()
                    + ", but the world files were never imported into it");
        }
        WorldInventory.Snapshot inventory = fromFiles(worldDirectory, con);
        Map<String, String> digests = digests(worldDirectory);
        Map<Integer, Integer> characters = characterCounts(con);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Map<Integer, WorldRecord> records = records(inventory, characters, now);
        for (WorldRecord record : records.values()) {
            WorldRegistryStore.insert(con, record, IMPORT_ACTOR);
        }
        WorldRegistryStore.insertFileDigests(con, digests);

        verify(con, worldDirectory, characters, now);
        complete(con);
        report(inventory, records, characters);
        return true;
    }

    /**
     * @return the files in the folder that differ from what the import read, or that it never saw, by name; empty
     *         when every file is as imported
     */
    public static List<String> filesChangedSince(Connection con, File worldDirectory) throws SQLException, IOException {
        Map<String, String> imported = WorldRegistryStore.readFileDigests(con);
        List<String> changed = new ArrayList<>();
        digests(worldDirectory).forEach((name, digest) -> {
            if (!digest.equals(imported.get(name))) {
                changed.add(name);
            }
        });
        return changed;
    }

    private static Map<Integer, WorldRecord> records(WorldInventory.Snapshot inventory,
                                                     Map<Integer, Integer> characters, Instant now) {
        Map<Integer, WorldRecord> records = new TreeMap<>();
        for (int worldId : inventory.worldIds()) {
            WorldConfig.Descriptor file = inventory.configured().get(worldId);
            boolean hadCharacter = characters.getOrDefault(worldId, 0) > 0;
            if (file == null) {
                records.put(worldId, new WorldRecord(worldId, defaultName(worldId), WorldConfig.parseWorldType(null),
                        ACCOUNT_ONLY_CHANNELS, false, now, hadCharacter, null, true, false, 0));
                continue;
            }
            boolean opened = file.enabled() || inventory.accountWorldIds().contains(worldId);
            records.put(worldId, new WorldRecord(worldId, file.name() == null ? defaultName(worldId) : file.name(),
                    file.type(), file.maxChannels(), file.enabled(), opened ? now : null, hadCharacter, null, false,
                    false, 0));
        }
        return records;
    }

    private static String defaultName(int worldId) {
        try {
            return WorldId.fromVal(worldId).name();
        } catch (IllegalArgumentException noSuchWorld) {
            return String.valueOf(worldId);
        }
    }

    /**
     * Every world file, enabled or disabled, and the worlds accounts are in. Other files in the folder are skipped
     * ({@link WorldConfig#describe}).
     *
     * @throws IllegalArgumentException a world file is malformed (see {@link WorldConfig#describe})
     * @throws IllegalStateException    two world files have the same world id
     */
    private static WorldInventory.Snapshot fromFiles(File worldDirectory, Connection con)
            throws IOException, SQLException {
        File[] files = worldDirectory.listFiles(File::isFile);
        if (files == null) {
            throw new IOException("Can't list the world files in " + worldDirectory);
        }
        Arrays.sort(files, Comparator.comparing(File::getName));
        Map<Integer, WorldConfig.Descriptor> configured = new TreeMap<>();
        Map<Integer, File> sources = new HashMap<>();
        for (File file : files) {
            WorldConfig.Descriptor world = WorldConfig.describe(file);
            if (world == null) {
                continue;
            }
            checkName(file, world.name());
            File other = sources.putIfAbsent(world.worldId(), file);
            if (other != null) {
                throw new IllegalStateException("World " + world.worldId() + " is configured twice, in "
                        + other.getPath() + " and " + file.getPath() + "; keep one of them.");
            }
            configured.put(world.worldId(), world);
        }
        return new WorldInventory.Snapshot(configured, WorldInventory.accountWorldIds(con));
    }

    /** @throws IllegalArgumentException the name is longer than the registry keeps */
    private static void checkName(File file, String name) {
        int length = name == null ? 0 : name.codePointCount(0, name.length());
        if (length > WorldRegistryStore.NAME_LENGTH) {
            throw new IllegalArgumentException(file.getPath() + ": world.name is " + length + " characters long; a "
                    + "world's name can have at most " + WorldRegistryStore.NAME_LENGTH + ". Shorten it and start "
                    + "again.");
        }
    }

    /**
     * Before anything is committed: the files read again give exactly the records written, for every file and every
     * world accounts are in, and no file changed while importing.
     */
    private static void verify(Connection con, File worldDirectory, Map<Integer, Integer> characters, Instant now)
            throws SQLException, IOException {
        Map<Integer, WorldRecord> expected = records(fromFiles(worldDirectory, con), characters, now);
        Map<Integer, WorldRecord> written = WorldRegistryStore.readAll(con);
        if (!expected.keySet().equals(written.keySet())) {
            throw new IllegalStateException("The world registry has world(s) " + written.keySet()
                    + " after importing, instead of " + expected.keySet());
        }
        for (WorldRecord want : expected.values()) {
            WorldRecord got = written.get(want.worldId());
            if (!sameImport(want, got)) {
                throw new IllegalStateException("World " + want.worldId() + " was imported as " + got + " instead of "
                        + want);
            }
        }
        List<String> changed = filesChangedSince(con, worldDirectory);
        if (!changed.isEmpty()) {
            throw new IllegalStateException("World file(s) " + changed + " changed while they were imported");
        }
    }

    /** The first opening is compared as set or not: its time went through the database's time zone. */
    private static boolean sameImport(WorldRecord a, WorldRecord b) {
        return a.worldId() == b.worldId() && a.name().equals(b.name()) && a.type() == b.type()
                && a.channels() == b.channels() && a.open() == b.open() && a.everOpened() == b.everOpened()
                && a.hadCharacter() == b.hadCharacter() && Objects.equals(a.pendingType(), b.pendingType())
                && a.typeUnverified() == b.typeUnverified() && a.deleted() == b.deleted()
                && a.revision() == b.revision();
    }

    private static void report(WorldInventory.Snapshot inventory, Map<Integer, WorldRecord> records,
                               Map<Integer, Integer> characters) {
        for (WorldRecord record : records.values()) {
            int count = characters.getOrDefault(record.worldId(), 0);
            if (!inventory.configured().containsKey(record.worldId())) {
                log.warn(String.format("[World registry] World %d has accounts and %d character(s) but no world file: "
                                + "imported closed, %s, with %d channel. Its type stays editable in the launcher's "
                                + "Worlds tab until it is reopened.", record.worldId(), count,
                        WorldConfig.typeName(record.type()), record.channels()));
            } else if (!record.open() && count > 0) {
                log.warn(String.format("[World registry] World %d (%s) has %d character(s) but its world file is "
                                + "disabled: imported closed. Reopen it from the launcher's Worlds tab to play it.",
                        record.worldId(), record.name(), count));
            }
        }
        log.info("[World registry] Imported from the world files: {}. From now on the worlds are managed from the "
                + "launcher, not the world files.", records.values().stream().map(WorldRegistryImport::imported)
                .collect(Collectors.joining("; ")));
    }

    private static String imported(WorldRecord record) {
        return String.format("world %d (%s) %s, %d channel(s), %s", record.worldId(), record.name(),
                WorldConfig.typeName(record.type()), record.channels(), record.open() ? "open" : "not open");
    }

    /** @return the number of characters in each world, by the world of their account */
    private static Map<Integer, Integer> characterCounts(Connection con) throws SQLException {
        Map<Integer, Integer> counts = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT a.worldid, COUNT(*) FROM characters c "
                + "JOIN accounts a ON a.id = c.accid WHERE a.worldid IS NOT NULL GROUP BY a.worldid");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getInt(1), rs.getInt(2));
            }
        }
        return counts;
    }

    /** @return each file's SHA-256 by file name, every file in the folder, world file or not */
    private static Map<String, String> digests(File worldDirectory) throws IOException {
        File[] files = worldDirectory.listFiles(File::isFile);
        if (files == null) {
            throw new IOException("Can't list the world files in " + worldDirectory);
        }
        Map<String, String> digests = new TreeMap<>();
        for (File file : files) {
            digests.put(file.getName(), sha256(Files.readAllBytes(file.toPath())));
        }
        return digests;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(DIGEST_ALGORITHM).digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Locks the one import row until the caller's transaction ends, so a second start waits for the first.
     *
     * @return whether the import was already done
     */
    private static boolean lockImport(Connection con) throws SQLException {
        // an upsert takes the row's exclusive lock at once; INSERT IGNORE would share-lock it and two starts deadlock
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + WorldRegistryStore.IMPORT_TABLE
                + " (id) VALUES (?) ON DUPLICATE KEY UPDATE id = id")) {
            ps.setInt(1, WorldRegistryStore.IMPORT_ROW);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT completed FROM " + WorldRegistryStore.IMPORT_TABLE
                + " WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, WorldRegistryStore.IMPORT_ROW);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("No " + WorldRegistryStore.IMPORT_TABLE + " row after writing it");
                }
                return rs.getBoolean(1);
            }
        }
    }

    private static void complete(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + WorldRegistryStore.IMPORT_TABLE
                + " SET completed = TRUE, completed_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setInt(1, WorldRegistryStore.IMPORT_ROW);
            ps.executeUpdate();
        }
    }
}
