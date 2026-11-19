package net.swordie.ms.world.registry;

import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.WorldType;
import org.apache.logging.log4j.Level;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.mockutil.HeroicTestDatabase.rows;
import static org.junit.Assert.*;

/** The first start after the update copies every world file, and the worlds only accounts are in, into the registry. */
public class WorldRegistryImportIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final Path SHIPPED_WORLDS = Path.of("resources", "world");
    private static final int BERA = WorldId.Bera.getVal();
    private static final int AURORA = WorldId.Aurora.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int SCANIA = WorldId.Scania.getVal();
    private static final int ACCOUNT_ONLY = WorldId.Broa.getVal();
    private static final int FIRST_ACCOUNT = 2_000_000_500;
    private static final int FIRST_CHARACTER = 2_000_000_600;
    private static final String WORLD_FILE = "Bera.properties";

    private File worlds;
    private int accounts;
    private int characters;

    @Before
    public void emptyRegistry() throws Exception {
        SettingsRouteFixture.clearWorldRegistry(db);
        worlds = folder.newFolder("world");
    }

    @After
    public void leaveItEmpty() throws Exception {
        SettingsRouteFixture.clearWorldRegistry(db);
    }

    @Test
    public void shippedFilesComeThroughAsTheyAre() throws Exception {
        shippedFiles();
        try (Connection con = transaction()) {
            account(con, BERA, 0);
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));
            Map<Integer, WorldRecord> records = WorldRegistryStore.readAll(con);

            // v272 ships Bera closed (df62f4d1f) and Challenger and Quanah open (df62f4d1f, 0ae2cdc80)
            assertEquals(Set.of(1, 17, 40, 45, 52), records.keySet());
            assertFalse(records.get(1).open());
            assertEquals(2, records.get(1).channels());
            assertFalse(records.get(17).open());
            assertEquals(20, records.get(17).channels());
            assertEquals(WorldType.Reboot, records.get(45).type());
            assertTrue("Bera has an account", records.get(1).everOpened());
            assertFalse(records.get(17).everOpened());
            assertFalse(records.get(45).open());
            assertFalse(records.get(45).everOpened());
            for (int open : List.of(40, 52)) {
                assertTrue(records.get(open).open());
                assertTrue(records.get(open).everOpened());
                assertEquals(WorldType.Reboot, records.get(open).type());
                assertEquals(2, records.get(open).channels());
            }
            assertEquals("Bera", records.get(1).name());
            assertEquals("Aurora", records.get(17).name());
            assertEquals("Quanah", records.get(40).name());
            assertEquals("Kronos", records.get(45).name());
            assertEquals("Challenger", records.get(52).name());
            for (WorldRecord record : records.values()) {
                assertFalse(record.hadCharacter());
                assertFalse(record.typeUnverified());
                assertFalse(record.deleted());
                assertNull(record.pendingType());
                assertEquals(0L, record.revision());
            }
            assertTrue(WorldRegistryStore.importCompleted(con));
            assertEquals(List.of(), WorldRegistryImport.filesChangedSince(con, worlds));
            assertEquals(5L, count(con, "SELECT COUNT(*) FROM " + WorldRegistryStore.FILES_TABLE));
            con.rollback();
        }
    }

    @Test
    public void customNameAndMissingTypeAreKept() throws Exception {
        configure(WORLD_FILE, "world.enabled=true", "world.id=Bera", "world.name=MyServer", "world.maxChannels=3");
        Map<Integer, WorldRecord> records = importAndRollBack();

        assertEquals("MyServer", records.get(1).name());
        assertEquals(WorldType.Normal, records.get(1).type());
        assertEquals(3, records.get(1).channels());
        assertEquals(new WorldRecord(BERA, "MyServer", WorldType.Normal, 3, true, records.get(1).firstOpenedAt(),
                false, null, false, false, 0).descriptor(), records.get(1).descriptor());
    }

    @Test
    public void theLogGivesEachImportedWorldsTypeAndChannels() throws Exception {
        shippedFiles();
        try (SettingsRouteFixture.Logs logs = SettingsRouteFixture.Logs.of(WorldRegistryImport.class.getName());
             Connection con = transaction()) {
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));
            logs.assertLogged(Level.INFO, "[World registry] Imported from the world files: world 1 (Bera) interactive, "
                    + "2 channel(s), not open; world 17 (Aurora) interactive, 20 channel(s), not open; world 40 (Quanah) "
                    + "heroic, 2 channel(s), open; world 45 (Kronos) heroic, 2 channel(s), not open; world 52 "
                    + "(Challenger) heroic, 2 channel(s), open. From now on the worlds are managed from the launcher, "
                    + "not the world files.");
            con.rollback();
        }
    }

    @Test
    public void aLongCustomNameIsKept() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + WorldRegistryStore.TABLE);
        SettingsRouteFixture.clearWorldRegistry(db);
        String name = "W".repeat(WorldRegistryStore.NAME_LENGTH);
        configure(WORLD_FILE, "world.enabled=true", "world.id=Bera", "world.name=" + name, "world.maxChannels=2");

        assertEquals(name, importAndRollBack().get(BERA).name());
    }

    @Test
    public void aNameTooLongForTheRegistryNamesTheFile() throws Exception {
        configure(WORLD_FILE, "world.enabled=true", "world.id=Bera",
                "world.name=" + "W".repeat(WorldRegistryStore.NAME_LENGTH + 1), "world.maxChannels=2");
        assertMalformed(WORLD_FILE, "world.name");
    }

    @Test
    public void rebootAliasIsKronos() throws Exception {
        configure("Kronos.properties", "world.enabled=true", "world.id=Reboot", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
        Map<Integer, WorldRecord> records = importAndRollBack();

        assertEquals(Set.of(45), records.keySet());
        assertTrue(records.get(45).open());
        assertEquals(WorldType.Reboot, records.get(45).type());
    }

    @Test
    public void disabledFileWithCharactersIsClosedNotNew() throws Exception {
        fixtureFiles();
        try (SettingsRouteFixture.Logs logs = SettingsRouteFixture.Logs.of(WorldRegistryImport.class.getName());
             Connection con = transaction()) {
            account(con, KRONOS, 1);
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));
            Map<Integer, WorldRecord> records = WorldRegistryStore.readAll(con);

            assertFalse(records.get(45).open());
            assertTrue(records.get(45).everOpened());
            assertTrue(records.get(45).hadCharacter());
            assertFalse(records.get(45).typeUnverified());
            assertFalse(records.get(1).hadCharacter());
            logs.assertLogged(Level.WARN, "[World registry] World 45 (Kronos) has 1 character(s)");
            con.rollback();
        }
    }

    @Test
    public void accountOnlyWorldIsClosedInteractiveAndUnverified() throws Exception {
        fixtureFiles();
        try (SettingsRouteFixture.Logs logs = SettingsRouteFixture.Logs.of(WorldRegistryImport.class.getName());
             Connection con = transaction()) {
            account(con, ACCOUNT_ONLY, 2);
            account(con, ACCOUNT_ONLY, 0);
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));
            Map<Integer, WorldRecord> records = WorldRegistryStore.readAll(con);

            assertEquals(Set.of(1, 2, 17, 45), records.keySet());
            assertFalse(records.get(2).open());
            assertEquals(WorldType.Normal, records.get(2).type());
            assertEquals(1, records.get(2).channels());
            assertTrue(records.get(2).typeUnverified());
            assertTrue(records.get(2).everOpened());
            assertTrue(records.get(2).hadCharacter());
            assertEquals(WorldId.Broa.name(), records.get(2).name());
            logs.assertLogged(Level.WARN, "[World registry] World 2 has accounts and 2 character(s) but no world file");
            con.rollback();
        }
    }

    @Test
    public void duplicateIdsStopTheImportAndWriteNothing() throws Exception {
        fixtureFiles();
        configure("Bera2.properties", "world.enabled=false", "world.id=Bera", "world.name=Bera",
                "world.maxChannels=2");
        try (Connection con = transaction()) {
            Connection caller = HeroicTestDatabase.callerTransaction(con);
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> WorldRegistryImport.run(caller, worlds));
            assertTrue(e.getMessage(), e.getMessage().contains("configured twice"));
            assertTrue(e.getMessage(), e.getMessage().contains("World 1 "));
            assertTrue(e.getMessage(), e.getMessage().contains(WORLD_FILE));
            assertTrue(e.getMessage(), e.getMessage().contains("Bera2.properties"));
            assertNothingWritten(con);
            con.rollback();
        }
    }

    @Test
    public void aliasAndNameOfTheSameWorldAreDuplicates() throws Exception {
        configure("Kronos.properties", "world.enabled=true", "world.id=Kronos", "world.type=heroic",
                "world.maxChannels=2");
        configure("Reboot.properties", "world.enabled=false", "world.id=Reboot", "world.type=heroic",
                "world.maxChannels=2");
        IllegalStateException e = assertRefused(IllegalStateException.class);
        assertTrue(e.getMessage(), e.getMessage().contains("World 45 "));
    }

    @Test
    public void malformedIdentityNamesTheFileAndSetting() throws Exception {
        configure("Atlantis.properties", "world.enabled=false", "world.id=Atlantis", "world.maxChannels=2");
        assertMalformed("Atlantis.properties", "world.id");
        Files.delete(new File(worlds, "Atlantis.properties").toPath());
        configure("Broken.properties", "world.enabled=false", "world.id=Bera", "\\uZZZZ");
        assertMalformed("Broken.properties", "properties");
    }

    @Test
    public void enabledFileWithoutAWorldIdFails() throws Exception {
        configure("NoId.properties", "world.enabled=true", "world.name=Nameless", "world.maxChannels=2");
        assertMalformed("NoId.properties", "world.id");
    }

    @Test
    public void enabledWorldWithABadChannelCountFails() throws Exception {
        configure(WORLD_FILE, "world.enabled=true", "world.id=Bera", "world.maxChannels=two");
        assertMalformed(WORLD_FILE, "world.maxChannels");
    }

    @Test
    public void disabledWorldWithABadChannelCountIsImportedWithNone() throws Exception {
        configure("Aurora.properties", "world.enabled=false", "world.id=Aurora", "world.name=Aurora",
                "world.maxChannels=twenty");
        configure("Kronos.properties", "world.enabled=false", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic");
        Map<Integer, WorldRecord> records = importAndRollBack();

        assertEquals(0, records.get(AURORA).channels());
        assertEquals(0, records.get(KRONOS).channels());
        assertFalse(records.get(AURORA).open());
        assertEquals(WorldType.Reboot, records.get(KRONOS).type());
    }

    @Test
    public void filesThatAreNotWorldFilesAreSkippedButRemembered() throws Exception {
        configure(WORLD_FILE, "world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2");
        configure("desktop.ini", "[.ShellClassInfo]", "IconResource=C:\\Windows\\System32\\SHELL32.dll,4");
        configure("README.txt", "One file per world, named after it.", "Copy Bera.properties to add another.");
        configure("Draft.properties", "world.name=Next world", "world.enabled=false", "world.maxChannels=4");
        configure("Thumbs.db", "\\uZZZZ");
        Files.write(new File(worlds, ".DS_Store").toPath(), new byte[]{0, 0, 0, 1, 'B', 'u', 'd', '1', 0, 16});
        try (Connection con = transaction()) {
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));

            assertEquals(Set.of(BERA), WorldRegistryStore.readAll(con).keySet());
            assertEquals("a stray file isn't new at every start", List.of(),
                    WorldRegistryImport.filesChangedSince(con, worlds));
            assertEquals(6L, count(con, "SELECT COUNT(*) FROM " + WorldRegistryStore.FILES_TABLE));
            con.rollback();
        }
    }

    private void assertMalformed(String fileName, String setting) throws Exception {
        IllegalArgumentException e = assertRefused(IllegalArgumentException.class);
        assertTrue(e.getMessage(), e.getMessage().contains(fileName));
        assertTrue(e.getMessage(), e.getMessage().contains(setting));
    }

    /** The import stops with this exception and writes nothing. */
    private <T extends Exception> T assertRefused(Class<T> failure) throws Exception {
        try (Connection con = transaction()) {
            Connection caller = HeroicTestDatabase.callerTransaction(con);
            T e = assertThrows(failure, () -> WorldRegistryImport.run(caller, worlds));
            assertNothingWritten(con);
            con.rollback();
            return e;
        }
    }

    @Test
    public void malformedFileStopsTheImportAndWritesNothing() throws Exception {
        fixtureFiles();
        configure("Broken.properties", "world.enabled=true", "world.id=Broa", "world.type=casual",
                "world.maxChannels=2");
        try (Connection con = transaction()) {
            Connection caller = HeroicTestDatabase.callerTransaction(con);
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> WorldRegistryImport.run(caller, worlds));
            assertTrue(e.getMessage(), e.getMessage().contains("Broken.properties")
                    && e.getMessage().contains("world.type"));
            assertNothingWritten(con);
            con.rollback();
        }
    }

    @Test
    public void autocommitIsRefusedAndWritesNothing() throws Exception {
        fixtureFiles();
        try (Connection con = db.open()) {
            assertThrows(IllegalArgumentException.class, () -> WorldRegistryImport.run(con, worlds));
            assertNothingWritten(con);
        }
    }

    @Test
    public void aFileChangedWhileImportingStopsTheImport() throws Exception {
        fixtureFiles();
        try (Connection con = transaction()) {
            Connection caller = HeroicTestDatabase.callerTransaction(con, sql -> {
                if (sql.startsWith("INSERT INTO " + WorldRegistryStore.FILES_TABLE)) {
                    try {
                        configure(WORLD_FILE, "world.enabled=true", "world.id=Bera", "world.name=Bera",
                                "world.maxChannels=4");
                    } catch (IOException e) {
                        throw new AssertionError(e);
                    }
                }
            });
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> WorldRegistryImport.run(caller, worlds));
            assertTrue(e.getMessage(), e.getMessage().startsWith("World 1 was imported as"));
            assertFalse(WorldRegistryStore.importCompleted(con));
            con.rollback();
        }
    }

    @Test
    public void secondRunImportsNothing() throws Exception {
        fixtureFiles();
        try (Connection con = transaction()) {
            Connection caller = HeroicTestDatabase.callerTransaction(con);
            assertTrue(WorldRegistryImport.run(caller, worlds));
            List<List<Object>> imported = rows(con, "SELECT * FROM " + WorldRegistryStore.TABLE + " ORDER BY world_id");
            configure("Scania.properties", "world.enabled=true", "world.id=Scania", "world.name=Scania",
                    "world.maxChannels=1");

            assertFalse(WorldRegistryImport.run(caller, worlds));
            assertEquals(imported, rows(con, "SELECT * FROM " + WorldRegistryStore.TABLE + " ORDER BY world_id"));
            con.rollback();
        }
    }

    @Test
    public void filesOverwrittenAfterTheImportChangeNothing() throws Exception {
        fixtureFiles();
        try (Connection con = transaction()) {
            Connection caller = HeroicTestDatabase.callerTransaction(con);
            assertTrue(WorldRegistryImport.run(caller, worlds));
            configure(WORLD_FILE, "world.enabled=false", "world.id=Bera", "world.name=Bera", "world.maxChannels=2");
            configure("Scania.properties", "world.enabled=true", "world.id=Scania", "world.name=Scania",
                    "world.maxChannels=1");

            assertEquals(List.of("Bera.properties", "Scania.properties"),
                    WorldRegistryImport.filesChangedSince(con, worlds));
            assertFalse(WorldRegistryImport.run(caller, worlds));
            assertTrue(WorldRegistryStore.read(con, BERA).open());
            assertNull(WorldRegistryStore.read(con, SCANIA));
            con.rollback();
        }
    }

    @Test
    public void databaseWithNoAccountsImportsTheFilesOnly() throws Exception {
        fixtureFiles();
        Map<Integer, WorldRecord> records = importAndRollBack();

        assertEquals(Set.of(1, 17, 45), records.keySet());
        assertTrue(records.get(BERA).everOpened());
        assertFalse(records.get(AURORA).everOpened());
        assertFalse(records.get(KRONOS).everOpened());
    }

    @Test
    public void updateRaisesTheRevisionAndRefusesAStaleOne() throws Exception {
        fixtureFiles();
        try (Connection con = transaction()) {
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));
            WorldRecord aurora = WorldRegistryStore.read(con, AURORA);
            WorldRecord changed = new WorldRecord(AURORA, aurora.name(), WorldType.Reboot, 4, true,
                    aurora.firstOpenedAt(), aurora.hadCharacter(), null, false, false, aurora.revision());

            WorldRecord saved = WorldRegistryStore.update(con, changed, aurora.revision(), "tester");
            assertEquals(aurora.revision() + 1, saved.revision());
            assertEquals(saved, WorldRegistryStore.read(con, AURORA));
            assertEquals(WorldType.Reboot, saved.type());
            assertEquals(4, saved.channels());
            assertTrue(saved.open());
            assertEquals(List.of(List.of("tester")), rows(con, "SELECT updated_by FROM " + WorldRegistryStore.TABLE
                    + " WHERE world_id = " + AURORA));

            WorldRegistryStore.StaleRevisionException stale = assertThrows(
                    WorldRegistryStore.StaleRevisionException.class,
                    () -> WorldRegistryStore.update(con, changed, aurora.revision(), "tester"));
            assertEquals(saved.revision(), stale.getActual());
            assertEquals(saved, WorldRegistryStore.read(con, AURORA));
            con.rollback();
        }
    }

    @Test
    public void openingAndTheFirstCharacterAreRecordedOnce() throws Exception {
        fixtureFiles();
        try (Connection con = transaction()) {
            account(con, ACCOUNT_ONLY, 0);
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));
            WorldRecord before = WorldRegistryStore.read(con, AURORA);
            WorldRecord guessed = WorldRegistryStore.read(con, ACCOUNT_ONLY);
            WorldRecord bera = WorldRegistryStore.read(con, BERA);

            WorldRegistryStore.markOpened(con, List.of(AURORA, BERA));
            WorldRegistryStore.markHadCharacter(con, AURORA);
            WorldRecord opened = WorldRegistryStore.read(con, AURORA);
            assertTrue(opened.everOpened());
            assertTrue(opened.hadCharacter());
            assertEquals("a view from before the opening is stale", before.revision() + 2, opened.revision());
            assertEquals("an opened world keeps its first opening", bera, WorldRegistryStore.read(con, BERA));

            WorldRegistryStore.markOpened(con, List.of(AURORA));
            WorldRegistryStore.markHadCharacter(con, AURORA);
            assertEquals(opened, WorldRegistryStore.read(con, AURORA));

            WorldRegistryStore.markOpened(con, List.of(ACCOUNT_ONLY));
            WorldRecord reopened = WorldRegistryStore.read(con, ACCOUNT_ONLY);
            assertFalse("a reopened world's type is known", reopened.typeUnverified());
            assertEquals(guessed.firstOpenedAt(), reopened.firstOpenedAt());
            assertEquals(guessed.revision() + 1, reopened.revision());

            WorldRecord closed = new WorldRecord(AURORA, opened.name(), opened.type(), opened.channels(), false, null,
                    false, null, false, false, opened.revision());
            WorldRecord saved = WorldRegistryStore.update(con, closed, opened.revision(), "tester");
            assertTrue("the first opening is permanent", saved.everOpened());
            assertTrue("having had a character is permanent", saved.hadCharacter());
            con.rollback();
        }
    }

    @Test
    public void theMigrationRunsAgainWithoutChangingAnything() throws Exception {
        File migration = new File("sql/migration", WorldRegistryImport.MIGRATION);
        assertTrue(DatabaseManager.executeFile(migration));
        db.sql("UPDATE " + WorldRegistryStore.IMPORT_TABLE + " SET completed = TRUE");
        try (Connection con = db.open()) {
            List<List<Object>> before = rows(con, "SELECT * FROM " + WorldRegistryStore.IMPORT_TABLE);
            assertTrue(DatabaseManager.executeFile(migration));
            assertEquals(before, rows(con, "SELECT * FROM " + WorldRegistryStore.IMPORT_TABLE));
            assertTrue(WorldRegistryStore.importCompleted(con));
        }
    }

    /** The world files as shipped before v272 closed Bera (df62f4d1f) and added Challenger and Quanah (0ae2cdc80). */
    private void fixtureFiles() throws IOException {
        configure(WORLD_FILE, "world.enabled=true", "world.id=Bera", "world.name=Bera", "world.maxChannels=2");
        configure("Aurora.properties", "world.enabled=false", "world.id=Aurora", "world.name=Aurora",
                "world.maxChannels=20");
        configure("Kronos.properties", "world.enabled=false", "world.id=Kronos", "world.name=Kronos",
                "world.type=heroic", "world.maxChannels=2");
    }

    private void shippedFiles() throws IOException {
        try (var files = Files.list(SHIPPED_WORLDS)) {
            for (Path file : files.toList()) {
                Files.copy(file, worlds.toPath().resolve(file.getFileName()));
            }
        }
    }

    private void configure(String fileName, String... lines) throws IOException {
        Files.writeString(new File(worlds, fileName).toPath(), String.join("\n", lines) + "\n");
    }

    /** A start's transaction, on a database that has no accounts or characters but the ones a test adds. */
    private Connection transaction() throws SQLException {
        Connection con = SettingsRouteFixture.transaction(db.open());
        try (Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("DELETE FROM characters");
            s.execute("DELETE FROM accounts");
            s.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
        return con;
    }

    private Map<Integer, WorldRecord> importAndRollBack() throws Exception {
        try (Connection con = transaction()) {
            assertTrue(WorldRegistryImport.run(HeroicTestDatabase.callerTransaction(con), worlds));
            Map<Integer, WorldRecord> records = WorldRegistryStore.readAll(con);
            con.rollback();
            return records;
        }
    }

    /** One account in this world, with this many characters. */
    private void account(Connection con, int worldId, int characterCount) throws SQLException {
        int account = FIRST_ACCOUNT + accounts++;
        try (Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("INSERT INTO accounts (id, worldid) VALUES (" + account + ", " + worldId + ")");
            for (int i = 0; i < characterCount; i++) {
                int character = FIRST_CHARACTER + characters++;
                s.execute("INSERT INTO characters (id, accid, avatardata) VALUES (" + character + ", " + account + ", "
                        + character + ")");
            }
            s.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }

    /** Seen from the import's own transaction, so a write that wasn't committed counts too. */
    private static void assertNothingWritten(Connection con) throws SQLException {
        assertEquals(0L, count(con, "SELECT COUNT(*) FROM " + WorldRegistryStore.TABLE));
        assertEquals(0L, count(con, "SELECT COUNT(*) FROM " + WorldRegistryStore.FILES_TABLE));
        assertFalse(WorldRegistryStore.importCompleted(con));
    }

    private static long count(Connection con, String sql) throws SQLException {
        return (Long) rows(con, sql).get(0).get(0);
    }
}
