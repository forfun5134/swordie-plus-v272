package net.swordie.ms.world.registry

import net.swordie.ms.enums.WorldId
import net.swordie.ms.world.WorldConfig
import net.swordie.ms.world.settings.WorldInventory
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.sql.Connection
import java.sql.SQLException
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.HexFormat
import java.util.Objects
import java.util.TreeMap
import java.util.TreeSet

/**
 * Copies the world files into the registry once, on the first start after the update: one record per world file,
 * enabled or not, and one for every world accounts are in that has no file. Each file's SHA-256 is kept, so a later
 * start can say which files changed; it never reads them to define a world again. The files stay as they are.
 *
 * Everything runs in the caller's transaction and nothing is committed or rolled back here.
 */
object WorldRegistryImport {

    private val log = LogManager.getLogger()

    /** The migration that makes the registry's tables. */
    const val MIGRATION: String = "V275_World_Registry.sql"

    const val IMPORT_ACTOR: String = "world file import"

    /** A world only accounts are in: the import can't know its channel count, so it starts with the fewest. */
    private const val ACCOUNT_ONLY_CHANNELS = 1
    private const val DIGEST_ALGORITHM = "SHA-256"

    /**
     * @param con            a connection in a transaction: autocommit would release the import row's lock after each
     *                       statement and keep half an import when one fails
     * @param worldDirectory the world files (resources/world)
     * @return true when this call imported, false when the import had already been done
     * @throws IllegalArgumentException the connection commits each statement, or a world file is malformed (see
     *                                  [WorldConfig.describe]); nothing was written
     * @throws IllegalStateException    two world files have the same world id, the registry has records from before
     *                                  the import, or what was written doesn't match the files
     */
    @JvmStatic
    @Throws(SQLException::class, IOException::class)
    fun run(con: Connection, worldDirectory: File): Boolean {
        if (con.autoCommit) {
            throw IllegalArgumentException("The world files are imported in one transaction, not with autocommit")
        }
        if (lockImport(con)) {
            return false
        }
        val before: Map<Int, WorldRecord> = WorldRegistryStore.readAll(con)
        if (before.isNotEmpty()) {
            throw IllegalStateException(
                "The world registry already has world(s) " + before.keys +
                    ", but the world files were never imported into it"
            )
        }
        val inventory = fromFiles(worldDirectory, con)
        val digests = digests(worldDirectory)
        val characters = characterCounts(con)
        val now = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        val records = records(inventory, characters, now)
        for (record in records.values) {
            WorldRegistryStore.insert(con, record, IMPORT_ACTOR)
        }
        WorldRegistryStore.insertFileDigests(con, digests)

        verify(con, worldDirectory, characters, now)
        complete(con)
        report(inventory, records, characters)
        return true
    }

    /**
     * @return the files in the folder that differ from what the import read, or that it never saw, by name; empty
     *         when every file is as imported
     */
    @JvmStatic
    @Throws(SQLException::class, IOException::class)
    fun filesChangedSince(con: Connection, worldDirectory: File): MutableList<String> {
        val imported = WorldRegistryStore.readFileDigests(con)
        val changed = ArrayList<String>()
        for ((name, digest) in digests(worldDirectory)) {
            if (digest != imported[name]) {
                changed.add(name)
            }
        }
        return changed
    }

    private fun records(
        inventory: WorldInventory.Snapshot,
        characters: Map<Int, Int>,
        now: Instant,
    ): MutableMap<Int, WorldRecord> {
        val records = TreeMap<Int, WorldRecord>()
        for (worldId in inventory.worldIds()) {
            val file = inventory.configured()[worldId]
            val hadCharacter = (characters[worldId] ?: 0) > 0
            if (file == null) {
                records[worldId] = WorldRecord(
                    worldId, defaultName(worldId), WorldConfig.parseWorldType(null),
                    ACCOUNT_ONLY_CHANNELS, false, now, hadCharacter, null, true, false, 0
                )
                continue
            }
            val opened = file.enabled || inventory.accountWorldIds().contains(worldId)
            records[worldId] = WorldRecord(
                worldId, if (file.name == null) defaultName(worldId) else file.name!!,
                file.type, file.maxChannels, file.enabled, if (opened) now else null, hadCharacter, null, false,
                false, 0
            )
        }
        return records
    }

    private fun defaultName(worldId: Int): String {
        try {
            return WorldId.fromVal(worldId).name
        } catch (noSuchWorld: IllegalArgumentException) {
            return worldId.toString()
        }
    }

    /**
     * Every world file, enabled or disabled, and the worlds accounts are in. Other files in the folder are skipped
     * ([WorldConfig.describe]).
     *
     * @throws IllegalArgumentException a world file is malformed (see [WorldConfig.describe])
     * @throws IllegalStateException    two world files have the same world id
     */
    @Throws(IOException::class, SQLException::class)
    private fun fromFiles(worldDirectory: File, con: Connection): WorldInventory.Snapshot {
        val files: Array<File>? = worldDirectory.listFiles(File::isFile)
        if (files == null) {
            throw IOException("Can't list the world files in " + worldDirectory)
        }
        files.sortBy { it.name }
        val configured = TreeMap<Int, WorldConfig.Descriptor>()
        val sources = HashMap<Int, File>()
        for (file in files) {
            val world = WorldConfig.describe(file)
            if (world == null) {
                continue
            }
            checkName(file, world.name)
            val other = sources.putIfAbsent(world.worldId, file)
            if (other != null) {
                throw IllegalStateException(
                    "World " + world.worldId + " is configured twice, in " +
                        other.path + " and " + file.path + "; keep one of them."
                )
            }
            configured[world.worldId] = world
        }
        return WorldInventory.Snapshot(configured, WorldInventory.accountWorldIds(con))
    }

    /** @throws IllegalArgumentException the name is longer than the registry keeps */
    private fun checkName(file: File, name: String?) {
        val length = if (name == null) 0 else name.codePointCount(0, name.length)
        if (length > WorldRegistryStore.NAME_LENGTH) {
            throw IllegalArgumentException(
                file.path + ": world.name is " + length + " characters long; a " +
                    "world's name can have at most " + WorldRegistryStore.NAME_LENGTH + ". Shorten it and start " +
                    "again."
            )
        }
    }

    /**
     * Before anything is committed: the files read again give exactly the records written, for every file and every
     * world accounts are in, and no file changed while importing.
     */
    @Throws(SQLException::class, IOException::class)
    private fun verify(con: Connection, worldDirectory: File, characters: Map<Int, Int>, now: Instant) {
        val expected = records(fromFiles(worldDirectory, con), characters, now)
        val written = WorldRegistryStore.readAll(con)
        if (expected.keys != written.keys) {
            throw IllegalStateException(
                "The world registry has world(s) " + written.keys +
                    " after importing, instead of " + expected.keys
            )
        }
        for (want in expected.values) {
            val got = written[want.worldId]
            if (!sameImport(want, got!!)) {
                throw IllegalStateException(
                    "World " + want.worldId + " was imported as " + got + " instead of " +
                        want
                )
            }
        }
        val changed = filesChangedSince(con, worldDirectory)
        if (changed.isNotEmpty()) {
            throw IllegalStateException("World file(s) " + changed + " changed while they were imported")
        }
    }

    /** The first opening is compared as set or not: its time went through the database's time zone. */
    private fun sameImport(a: WorldRecord, b: WorldRecord): Boolean {
        return a.worldId == b.worldId && a.name == b.name && a.type == b.type &&
            a.channels == b.channels && a.open == b.open && a.everOpened() == b.everOpened() &&
            a.hadCharacter == b.hadCharacter && Objects.equals(a.pendingType, b.pendingType) &&
            a.typeUnverified == b.typeUnverified && a.deleted == b.deleted &&
            a.revision == b.revision
    }

    private fun report(
        inventory: WorldInventory.Snapshot,
        records: Map<Int, WorldRecord>,
        characters: Map<Int, Int>,
    ) {
        for (record in records.values) {
            val count = characters[record.worldId] ?: 0
            if (!inventory.configured().containsKey(record.worldId)) {
                log.warn(
                    String.format(
                        "[World registry] World %d has accounts and %d character(s) but no world file: " +
                            "imported closed, %s, with %d channel. Its type stays editable in the launcher's " +
                            "Worlds tab until it is reopened.", record.worldId, count,
                        WorldConfig.typeName(record.type), record.channels
                    )
                )
            } else if (!record.open && count > 0) {
                log.warn(
                    String.format(
                        "[World registry] World %d (%s) has %d character(s) but its world file is " +
                            "disabled: imported closed. Reopen it from the launcher's Worlds tab to play it.",
                        record.worldId, record.name, count
                    )
                )
            }
        }
        log.info(
            "[World registry] Imported from the world files: {}. From now on the worlds are managed from the " +
                "launcher, not the world files.", records.values.map { imported(it) }.joinToString("; ")
        )
    }

    private fun imported(record: WorldRecord): String {
        return String.format(
            "world %d (%s) %s, %d channel(s), %s", record.worldId, record.name,
            WorldConfig.typeName(record.type), record.channels, if (record.open) "open" else "not open"
        )
    }

    /** @return the number of characters in each world, by the world of their account */
    @Throws(SQLException::class)
    private fun characterCounts(con: Connection): MutableMap<Int, Int> {
        val counts = HashMap<Int, Int>()
        con.prepareStatement(
            "SELECT a.worldid, COUNT(*) FROM characters c " +
                "JOIN accounts a ON a.id = c.accid WHERE a.worldid IS NOT NULL GROUP BY a.worldid"
        ).use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    counts[rs.getInt(1)] = rs.getInt(2)
                }
            }
        }
        return counts
    }

    /** @return each file's SHA-256 by file name, every file in the folder, world file or not */
    @Throws(IOException::class)
    private fun digests(worldDirectory: File): MutableMap<String, String> {
        val files: Array<File>? = worldDirectory.listFiles(File::isFile)
        if (files == null) {
            throw IOException("Can't list the world files in " + worldDirectory)
        }
        val digests = TreeMap<String, String>()
        for (file in files) {
            digests[file.name] = sha256(Files.readAllBytes(file.toPath()))
        }
        return digests
    }

    private fun sha256(bytes: ByteArray): String {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(DIGEST_ALGORITHM).digest(bytes))
        } catch (e: NoSuchAlgorithmException) {
            throw IllegalStateException(e)
        }
    }

    /**
     * Locks the one import row until the caller's transaction ends, so a second start waits for the first.
     *
     * @return whether the import was already done
     */
    @Throws(SQLException::class)
    private fun lockImport(con: Connection): Boolean {
        // an upsert takes the row's exclusive lock at once; INSERT IGNORE would share-lock it and two starts deadlock
        con.prepareStatement(
            "INSERT INTO " + WorldRegistryStore.IMPORT_TABLE +
                " (id) VALUES (?) ON DUPLICATE KEY UPDATE id = id"
        ).use { ps ->
            ps.setInt(1, WorldRegistryStore.IMPORT_ROW)
            ps.executeUpdate()
        }
        con.prepareStatement(
            "SELECT completed FROM " + WorldRegistryStore.IMPORT_TABLE +
                " WHERE id = ? FOR UPDATE"
        ).use { ps ->
            ps.setInt(1, WorldRegistryStore.IMPORT_ROW)
            ps.executeQuery().use { rs ->
                if (!rs.next()) {
                    throw IllegalStateException("No " + WorldRegistryStore.IMPORT_TABLE + " row after writing it")
                }
                return rs.getBoolean(1)
            }
        }
    }

    @Throws(SQLException::class)
    private fun complete(con: Connection) {
        con.prepareStatement(
            "UPDATE " + WorldRegistryStore.IMPORT_TABLE +
                " SET completed = TRUE, completed_at = CURRENT_TIMESTAMP WHERE id = ?"
        ).use { ps ->
            ps.setInt(1, WorldRegistryStore.IMPORT_ROW)
            ps.executeUpdate()
        }
    }
}
