package net.swordie.ms.world.registry;

import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRefusal.Reason;
import net.swordie.ms.world.registry.WorldRegistryService.Edit;
import net.swordie.ms.world.registry.WorldRules.Shown;
import net.swordie.ms.world.settings.WorldFeatureBootstrap;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldInventory;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static net.swordie.ms.mockutil.SettingsRouteFixture.LIVE;
import static net.swordie.ms.mockutil.SettingsRouteFixture.stored;
import static net.swordie.ms.mockutil.SettingsRouteFixture.worldRows;
import static net.swordie.ms.world.registry.WorldRules.shown;
import static org.junit.Assert.*;

/**
 * Creating, editing, launching, closing and deleting worlds on the disposable database, each written together with
 * its game settings. Fixture: Bera, Kronos and Aurora's world files imported, Bera running with one character, Kronos
 * closed with one character, Aurora not launched.
 */
public class WorldRegistryServiceIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private static final String ADMIN = "admin";
    private static final int BERA = WorldId.Bera.getVal();
    private static final int AURORA = WorldId.Aurora.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int LIVE_WORLD = WorldId.Challenger.getVal();
    private static final int SOLIS = WorldId.Euboot.getVal();
    private static final int CHALLENGER = WorldId.Burning.getVal();
    private static final int YETI = WorldId.ArcaneKR.getVal();
    private static final int FIRST_ACCOUNT = 2_000_000_700;
    private static final int FIRST_CHARACTER = 2_000_000_800;

    private WorldFeatureService settings;
    private Set<Integer> running;
    private WorldRegistryService service;
    private int accounts;
    private int characters;

    @Before
    public void importShippedWorlds() throws Exception {
        SettingsRouteFixture.clearWorldSettings(db);
        removeFixtureRows();
        try (Connection con = db.open()) {
            for (int worldId : List.of(SOLIS, CHALLENGER, YETI, LIVE_WORLD)) {
                assertFalse("another test left characters in world " + worldId,
                        WorldRegistryStore.hasCharacters(con, worldId));
            }
        }
        account(BERA, 1);
        account(KRONOS, 1);
        SettingsRouteFixture.importWorlds(db, fixtureWorlds());
        // the shared test database keeps other tests' accounts: only the fixture's worlds are kept as they say
        db.sql("DELETE FROM " + WorldRegistryStore.TABLE + " WHERE type_unverified",
                "UPDATE " + WorldRegistryStore.TABLE + " SET first_opened_at = NULL, had_character = FALSE "
                        + "WHERE world_id = " + AURORA);
        start();
        assertEquals(Shown.LIVE, shown(read(BERA), true));
        assertTrue(read(BERA).hadCharacter());
        assertEquals(Shown.CLOSED, shown(read(KRONOS), false));
        assertTrue(read(KRONOS).hadCharacter());
        assertEquals(Shown.NOT_LAUNCHED, shown(read(AURORA), false));
    }

    /** The world files as shipped before v272 closed Bera (df62f4d1f) and added Challenger and Quanah (0ae2cdc80). */
    private File fixtureWorlds() throws IOException {
        File worlds = folder.newFolder("world");
        Files.writeString(worlds.toPath().resolve("Bera.properties"),
                "world.enabled=true\nworld.id=Bera\nworld.name=Bera\nworld.maxChannels=2\n");
        Files.writeString(worlds.toPath().resolve("Aurora.properties"),
                "world.enabled=false\nworld.id=Aurora\nworld.name=Aurora\nworld.maxChannels=20\n");
        Files.writeString(worlds.toPath().resolve("Kronos.properties"),
                "world.enabled=false\nworld.id=Kronos\nworld.name=Kronos\nworld.type=heroic\nworld.maxChannels=2\n");
        return worlds;
    }

    @After
    public void putTheDatabaseBack() throws Exception {
        removeFixtureRows();
        SettingsRouteFixture.clearWorldRegistry(db);
        SettingsRouteFixture.clearWorldSettings(db);
    }

    @Test
    public void createWritesTheWorldAndItsPresetTogether() throws Exception {
        List<List<Object>> beraRowsBefore = worldRows(db, BERA);
        List<List<Object>> ratesBefore = rates();

        WorldRecord solis = service.create(WorldId.Euboot, WorldType.Reboot, 2, ADMIN);

        assertEquals(Shown.NOT_LAUNCHED, shown(solis, false));
        assertEquals("Solis", solis.name());
        assertEquals(solis, read(SOLIS));
        assertEquals(Preset.HEROIC, stored(db, SOLIS).initialPreset());
        assertEquals(beraRowsBefore, worldRows(db, BERA));
        assertEquals(ratesBefore, rates());
        assertEquals(WorldFeatureService.ApplyStatus.WAITING_FOR_START, settings.state(SOLIS).status());
        assertFalse(settings.configured().get(SOLIS).enabled());
    }

    @Test
    public void createRefusals() throws Exception {
        List<List<Object>> before = registryRows();

        assertRefused(Reason.NAME_TAKEN, () -> service.create(WorldId.Bera, WorldType.Normal, 2, ADMIN));
        assertRefused(Reason.NAME_TAKEN, () -> service.create(WorldId.Kronos, WorldType.Reboot, 2, ADMIN));
        assertRefused(Reason.NAME_NOT_OFFERED, () -> service.create(WorldId.Aurora, WorldType.Normal, 2, ADMIN));
        assertRefused(Reason.NAME_NOT_OFFERED, () -> service.create(WorldId.Scania, WorldType.Normal, 2, ADMIN));
        assertRefused(Reason.CHANNELS_OUT_OF_RANGE,
                () -> service.create(WorldId.Burning, WorldType.Normal, 21, ADMIN));
        assertEquals(before, registryRows());
        assertNull(stored(db, CHALLENGER));
    }

    @Test
    public void renameBeforeLaunchKeepsTypeChannelsAndSettings() throws Exception {
        WorldRecord solis = service.create(WorldId.Euboot, WorldType.Reboot, 2, ADMIN);
        int editedValue = SettingsRouteFixture.otherLiveValue(stored(db, SOLIS));
        settings.save(SOLIS, stored(db, SOLIS).revision(), Map.of(LIVE, editedValue), ADMIN);

        WorldRecord challenger = service.edit(SOLIS, solis.revision(), new Edit(WorldId.Burning, null, null), ADMIN);

        assertNull(read(SOLIS));
        assertEquals(challenger, read(CHALLENGER));
        assertEquals("Burning", challenger.name());
        assertEquals(WorldType.Reboot, challenger.type());
        assertEquals(2, challenger.channels());
        assertTrue(challenger.revision() > solis.revision());
        assertEquals(editedValue, stored(db, CHALLENGER).saved().get(LIVE));
        assertNull(stored(db, SOLIS));
        assertEquals(editedValue, settings.state(CHALLENGER).profile().saved().get(LIVE));
        assertThrows(IllegalArgumentException.class, () -> settings.state(SOLIS));
        assertFalse(settings.configured().containsKey(SOLIS));
    }

    @Test
    public void typeChangeOnAWorldThatIsntRunningResetsItsSettingsNow() throws Exception {
        WorldRecord challenger = renamedChallenger();
        Object edited = stored(db, CHALLENGER).saved().get(LIVE);
        Object gms = Preset.GMS_LIKE.getValues().get(LIVE);
        assertNotEquals(gms, edited);

        WorldRecord normal = service.edit(CHALLENGER, challenger.revision(), new Edit(null, WorldType.Normal, null),
                ADMIN);

        assertEquals(WorldType.Normal, normal.type());
        assertNull(normal.pendingType());
        assertEquals(gms, stored(db, CHALLENGER).saved().get(LIVE));
        assertEquals(gms, stored(db, CHALLENGER).defaults().get(LIVE));
        assertEquals(Preset.GMS_LIKE, stored(db, CHALLENGER).initialPreset());
        assertEquals(gms, settings.state(CHALLENGER).profile().saved().get(LIVE));
        assertEquals(WorldType.Normal, settings.configured().get(CHALLENGER).type());
        List<List<Object>> history = SettingsRouteFixture.worldHistory(db, CHALLENGER);
        assertTrue(history.toString(), history.contains(List.of(LIVE.getKey(), LIVE.format(edited), LIVE.format(gms),
                ADMIN)));
    }

    @Test
    public void channelCountOfALiveWorldIsSavedForTheNextStart() throws Exception {
        assertEquals(3, service.edit(BERA, rev(BERA), new Edit(null, null, 3), ADMIN).channels());
        assertEquals(3, read(BERA).channels());
        assertRefused(Reason.CHANNELS_OUT_OF_RANGE, () -> service.edit(BERA, rev(BERA), new Edit(null, null, 0),
                ADMIN));
    }

    @Test
    public void anImportedChannelCountIsCheckedOnlyWhenItChanges() throws Exception {
        db.sql("UPDATE " + WorldRegistryStore.TABLE + " SET channels = 30 WHERE world_id = " + BERA);
        assertEquals(30, service.edit(BERA, rev(BERA), new Edit(null, null, 30), ADMIN).channels());
        assertEquals(30, service.setOpen(BERA, rev(BERA), false, ADMIN).channels());
        assertRefused(Reason.CHANNELS_OUT_OF_RANGE, () -> service.edit(BERA, rev(BERA), new Edit(null, null, 25),
                ADMIN));
    }

    @Test
    public void typeChangeOnALiveWorldWaitsThenApplies() throws Exception {
        liveWorld();

        service.edit(LIVE_WORLD, rev(LIVE_WORLD), new Edit(null, WorldType.Reboot, null), ADMIN);

        assertEquals(WorldType.Normal, read(LIVE_WORLD).type());
        assertEquals(WorldType.Reboot, read(LIVE_WORLD).pendingType());
        assertEquals(Preset.GMS_LIKE, stored(db, LIVE_WORLD).initialPreset());
        List<String> report = start();
        assertEquals(WorldType.Reboot, read(LIVE_WORLD).type());
        assertNull(read(LIVE_WORLD).pendingType());
        assertEquals(Preset.HEROIC, stored(db, LIVE_WORLD).initialPreset());
        assertEquals(1, report.size());
        assertTrue(report.get(0), report.get(0).contains("World " + LIVE_WORLD));
    }

    @Test
    public void pendingTypeIsDroppedWhenACharacterWasMade() throws Exception {
        liveWorld();
        service.edit(LIVE_WORLD, rev(LIVE_WORLD), new Edit(null, WorldType.Reboot, null), ADMIN);
        start();

        service.edit(LIVE_WORLD, rev(LIVE_WORLD), new Edit(null, WorldType.Normal, null), ADMIN);
        service.characterMade(LIVE_WORLD);
        Profile before = stored(db, LIVE_WORLD);
        List<String> report = start();

        assertEquals(WorldType.Reboot, read(LIVE_WORLD).type());
        assertNull(read(LIVE_WORLD).pendingType());
        assertEquals(before, stored(db, LIVE_WORLD));
        assertEquals(1, report.size());
        assertTrue(report.get(0), report.get(0).contains("dropped"));
    }

    @Test
    public void aPendingTypeChangedBackIsCancelled() throws Exception {
        liveWorld();
        service.edit(LIVE_WORLD, rev(LIVE_WORLD), new Edit(null, WorldType.Reboot, null), ADMIN);
        service.edit(LIVE_WORLD, rev(LIVE_WORLD), new Edit(null, WorldType.Normal, null), ADMIN);

        assertNull(read(LIVE_WORLD).pendingType());
        assertEquals(List.of(), start());
    }

    @Test
    public void locks() throws Exception {
        List<List<Object>> before = registryRows();

        assertRefused(Reason.NAME_LOCKED, () -> service.edit(BERA, rev(BERA), new Edit(WorldId.ArcaneKR, null, null),
                ADMIN));
        assertRefused(Reason.NAME_LOCKED, () -> service.edit(KRONOS, rev(KRONOS),
                new Edit(WorldId.ArcaneKR, null, null), ADMIN));
        assertRefused(Reason.TYPE_LOCKED, () -> service.edit(BERA, rev(BERA), new Edit(null, WorldType.Reboot, null),
                ADMIN));
        assertRefused(Reason.TYPE_LOCKED, () -> service.edit(KRONOS, rev(KRONOS),
                new Edit(null, WorldType.Normal, null), ADMIN));
        assertRefused(Reason.WORLD_NOT_FOUND, () -> service.edit(YETI, 0, new Edit(null, null, 2), ADMIN));
        assertEquals(before, registryRows());
    }

    @Test
    public void renameRefusals() throws Exception {
        WorldRecord solis = service.create(WorldId.Euboot, WorldType.Reboot, 2, ADMIN);
        assertRefused(Reason.NAME_TAKEN, () -> service.edit(SOLIS, solis.revision(),
                new Edit(WorldId.Kronos, null, null), ADMIN));
        assertRefused(Reason.NAME_NOT_OFFERED, () -> service.edit(SOLIS, solis.revision(),
                new Edit(WorldId.Elysium, null, null), ADMIN));
        assertEquals(solis, read(SOLIS));
    }

    @Test
    public void openCloseAndCancel() throws Exception {
        WorldRecord challenger = service.create(WorldId.Burning, WorldType.Normal, 1, ADMIN);

        assertEquals(Shown.OPENS_AT_RESTART, shown(service.setOpen(CHALLENGER, challenger.revision(), true, ADMIN),
                false));
        assertTrue(settings.configured().get(CHALLENGER).enabled());
        assertEquals(Shown.NOT_LAUNCHED, shown(service.setOpen(CHALLENGER, rev(CHALLENGER), false, ADMIN), false));
        assertEquals(Shown.CLOSES_AT_RESTART, shown(service.setOpen(BERA, rev(BERA), false, ADMIN), true));
        assertEquals(Shown.LIVE, shown(service.setOpen(BERA, rev(BERA), true, ADMIN), true));
        assertEquals(Shown.OPENS_AT_RESTART, shown(service.setOpen(KRONOS, rev(KRONOS), true, ADMIN), false));
    }

    @Test
    public void aWorldTheClientDoesntShowIsntLaunchedButAnOpenOneStaysOpen() throws Exception {
        List<List<Object>> before = registryRows();
        assertRefused(Reason.NAME_NOT_OFFERED, () -> service.setOpen(AURORA, rev(AURORA), true, ADMIN));
        assertEquals(before, registryRows());

        db.sql("UPDATE " + WorldRegistryStore.TABLE + " SET is_open = TRUE, first_opened_at = CURRENT_TIMESTAMP "
                + "WHERE world_id = " + AURORA);
        start();
        assertEquals(Shown.CLOSES_AT_RESTART, shown(service.setOpen(AURORA, rev(AURORA), false, ADMIN), true));
        assertEquals(Shown.LIVE, shown(service.setOpen(AURORA, rev(AURORA), true, ADMIN), true));
    }

    @Test
    public void deleteLeavesAccountsAndForgetsTheProfile() throws Exception {
        WorldRecord challenger = service.create(WorldId.Burning, WorldType.Reboot, 1, ADMIN);
        account(CHALLENGER, 0);
        long accountRowsBefore = db.scalar("SELECT COUNT(*) FROM accounts");

        service.delete(CHALLENGER, challenger.revision(), ADMIN);

        assertNull(stored(db, CHALLENGER));
        assertEquals(accountRowsBefore, db.scalar("SELECT COUNT(*) FROM accounts"));
        assertTrue(read(CHALLENGER).deleted());
        assertFalse(settings.configured().containsKey(CHALLENGER));
        try (Connection con = db.open()) {
            assertFalse(WorldInventory.read(con).worldIds().contains(CHALLENGER));
        }
        start();
        assertNull("a later start gives the deleted world no profile", stored(db, CHALLENGER));
        assertTrue(WorldNames.available(service.records().values()).contains(WorldId.Burning));

        WorldRecord again = service.create(WorldId.Burning, WorldType.Normal, 1, ADMIN);
        assertEquals(Preset.GMS_LIKE, stored(db, CHALLENGER).initialPreset());
        assertEquals(Shown.NOT_LAUNCHED, shown(again, false));
        assertFalse(again.deleted());
        assertTrue(again.revision() > challenger.revision());

        assertRefused(Reason.HAS_HAD_CHARACTER, () -> service.delete(KRONOS, rev(KRONOS), ADMIN));
        assertRefused(Reason.WORLD_RUNNING, () -> service.delete(BERA, rev(BERA), ADMIN));
        assertRefused(Reason.WORLD_NOT_FOUND, () -> service.delete(YETI, 0, ADMIN));
    }

    @Test
    public void aCharacterTheFlagMissedRefusesTheDeleteAndIsRecorded() throws Exception {
        WorldRecord challenger = service.create(WorldId.Burning, WorldType.Normal, 1, ADMIN);
        account(CHALLENGER, 1);
        assertFalse(read(CHALLENGER).hadCharacter());

        WorldRefusal recorded = assertThrows(WorldRefusal.class, () -> service.delete(CHALLENGER,
                challenger.revision(), ADMIN));

        assertEquals(Reason.HAS_HAD_CHARACTER, recorded.reason());
        assertEquals("the refusal names the revision the record moved to", rev(CHALLENGER),
                recorded.details().get(WorldRefusal.REVISION));
        assertEquals(challenger.revision() + 1, rev(CHALLENGER));
        assertTrue(read(CHALLENGER).hadCharacter());
        assertFalse(read(CHALLENGER).deleted());
        assertNotNull(stored(db, CHALLENGER));
        assertNotNull(settings.state(CHALLENGER));
        WorldRefusal plain = assertThrows(WorldRefusal.class, () -> service.delete(CHALLENGER, rev(CHALLENGER),
                ADMIN));
        assertEquals(Reason.HAS_HAD_CHARACTER, plain.reason());
        assertFalse("nothing written this time", plain.details().containsKey(WorldRefusal.REVISION));
    }

    @Test
    public void aPendingTypeIsDroppedForACharacterTheFlagMissed() throws Exception {
        liveWorld();
        service.edit(LIVE_WORLD, rev(LIVE_WORLD), new Edit(null, WorldType.Reboot, null), ADMIN);
        account(LIVE_WORLD, 1);
        Profile before = stored(db, LIVE_WORLD);

        List<String> report = start();

        assertEquals(WorldType.Normal, read(LIVE_WORLD).type());
        assertNull(read(LIVE_WORLD).pendingType());
        assertTrue(read(LIVE_WORLD).hadCharacter());
        assertEquals(before, stored(db, LIVE_WORLD));
        assertEquals(1, report.size());
        assertTrue(report.get(0), report.get(0).contains("dropped"));
    }

    @Test
    public void anOlderProfileDoesntReplaceTheOneInEffect() throws Exception {
        WorldRecord solis = service.create(WorldId.Euboot, WorldType.Reboot, 2, ADMIN);
        Profile older = stored(db, SOLIS);
        settings.save(SOLIS, older.revision(), Map.of(LIVE, SettingsRouteFixture.otherLiveValue(older)), ADMIN);
        Profile newer = settings.state(SOLIS).profile();
        assertTrue(newer.revision() > older.revision());

        settings.worldChanged(solis.descriptor(), older);

        assertEquals(newer, settings.state(SOLIS).profile());
    }

    @Test
    public void aRenameAwayFromANumberWithAccountsLeavesItDeleted() throws Exception {
        WorldRecord first = service.create(WorldId.Burning, WorldType.Normal, 1, ADMIN);
        service.setOpen(CHALLENGER, first.revision(), true, ADMIN);
        start();
        account(CHALLENGER, 0);
        service.setOpen(CHALLENGER, rev(CHALLENGER), false, ADMIN);
        start();
        service.delete(CHALLENGER, rev(CHALLENGER), ADMIN);
        WorldRecord again = service.create(WorldId.Burning, WorldType.Normal, 1, ADMIN);

        WorldRecord yeti = service.edit(CHALLENGER, again.revision(), new Edit(WorldId.ArcaneKR, null, null), ADMIN);
        start();

        assertEquals(YETI, yeti.worldId());
        assertTrue(read(CHALLENGER).deleted());
        assertNull("the accounts' old world gets no profile again", stored(db, CHALLENGER));
        assertNotNull(stored(db, YETI));
        assertTrue(WorldNames.available(service.records().values()).contains(WorldId.Burning));
    }

    @Test
    public void createOverAnOldProfileStartsFromThePreset() throws Exception {
        try (Connection con = SettingsRouteFixture.transaction(db.open())) {
            WorldFeatureBootstrap.initializeNewWorld(con, new WorldRecord(YETI, "old", WorldType.Reboot, 1, false,
                    null, false, null, false, false, 0).descriptor());
            con.commit();
        }
        assertEquals(Preset.HEROIC, stored(db, YETI).initialPreset());

        service.create(WorldId.ArcaneKR, WorldType.Normal, 1, ADMIN);

        assertEquals(Preset.GMS_LIKE, stored(db, YETI).initialPreset());
        assertEquals(Preset.GMS_LIKE.getValues().get(LIVE), stored(db, YETI).defaults().get(LIVE));
    }

    @Test
    public void staleRevisionWritesNothing() throws Exception {
        List<List<Object>> rowsBefore = registryRows();
        List<List<Object>> kronosSettings = worldRows(db, KRONOS);

        assertRefused(Reason.STALE_REVISION, () -> service.setOpen(KRONOS, rev(KRONOS) - 1, true, ADMIN));
        assertRefused(Reason.STALE_REVISION, () -> service.edit(KRONOS, rev(KRONOS) + 1, new Edit(null, null, 3),
                ADMIN));
        assertRefused(Reason.STALE_REVISION, () -> service.delete(AURORA, rev(AURORA) + 1, ADMIN));

        assertEquals(rowsBefore, registryRows());
        assertEquals(kronosSettings, worldRows(db, KRONOS));
    }

    @Test
    public void hadCharacterIsPermanent() throws Exception {
        WorldRecord yeti = service.create(WorldId.ArcaneKR, WorldType.Normal, 1, ADMIN);
        service.setOpen(YETI, yeti.revision(), true, ADMIN);
        start();
        account(YETI, 1);
        AtomicInteger opened = new AtomicInteger();
        WorldRegistryService counted = new WorldRegistryService(() -> {
            opened.incrementAndGet();
            return db.open();
        }, settings, running::contains);
        counted.characterMade(YETI);
        long flagged = rev(YETI);
        int connections = opened.get();
        counted.characterMade(YETI);
        assertEquals("only the first character writes", connections, opened.get());
        assertEquals(flagged, rev(YETI));
        counted.characterMade(BERA);
        assertEquals("a world that had a character before this start writes nothing", connections, opened.get());

        deleteAllCharacters(YETI);
        start();

        assertTrue(read(YETI).hadCharacter());
        assertRefused(Reason.TYPE_LOCKED, () -> service.edit(YETI, rev(YETI), new Edit(null, WorldType.Reboot, null),
                ADMIN));
    }

    /** Solis created Heroic, a setting saved on it, then renamed to Challenger-Interactive. */
    private WorldRecord renamedChallenger() throws Exception {
        WorldRecord solis = service.create(WorldId.Euboot, WorldType.Reboot, 2, ADMIN);
        settings.save(SOLIS, stored(db, SOLIS).revision(),
                Map.of(LIVE, SettingsRouteFixture.otherLiveValue(stored(db, SOLIS))), ADMIN);
        return service.edit(SOLIS, solis.revision(), new Edit(WorldId.Burning, null, null), ADMIN);
    }

    /** Challenger-Heroic created Interactive, launched and started; nobody made a character there. */
    private void liveWorld() throws Exception {
        WorldRecord live = service.create(WorldId.Challenger, WorldType.Normal, 1, ADMIN);
        service.setOpen(LIVE_WORLD, live.revision(), true, ADMIN);
        start();
        assertEquals(Shown.LIVE, shown(read(LIVE_WORLD), running.contains(LIVE_WORLD)));
    }

    /**
     * A start: the pending type changes applied or dropped, the settings set up and loaded, the open worlds marked
     * opened and running.
     *
     * @return what the pending type changes did
     */
    private List<String> start() throws Exception {
        List<String> notices;
        WorldInventory.Snapshot inventory;
        Map<Integer, Profile> profiles;
        try (Connection con = SettingsRouteFixture.transaction(db.open())) {
            notices = WorldRegistryService.applyPendingTypes(con);
            inventory = WorldInventory.read(con);
            profiles = WorldFeatureBootstrap.initialize(con, inventory, null);
            WorldRegistryStore.markOpened(con, inventory.enabledIds());
            con.commit();
        }
        settings = new WorldFeatureService(db::open);
        settings.load(profiles, inventory);
        running = inventory.enabledIds();
        Set<Integer> runs = running;
        service = new WorldRegistryService(db::open, settings, runs::contains);
        return notices;
    }

    private WorldRecord read(int worldId) throws SQLException {
        try (Connection con = db.open()) {
            return WorldRegistryStore.read(con, worldId);
        }
    }

    private long rev(int worldId) throws SQLException {
        return read(worldId).revision();
    }

    private List<List<Object>> registryRows() throws SQLException {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM " + WorldRegistryStore.TABLE + " ORDER BY world_id");
        }
    }

    private List<List<Object>> rates() throws SQLException {
        try (Connection con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM " + ServerRates.TABLE + " ORDER BY name");
        }
    }

    private void account(int worldId, int characterCount) throws SQLException {
        int account = FIRST_ACCOUNT + accounts++;
        try (Connection con = db.open(); Statement s = con.createStatement()) {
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

    /** Every character the fixture made on the world. */
    private void deleteAllCharacters(int worldId) throws SQLException {
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("DELETE c FROM characters c JOIN accounts a ON a.id = c.accid WHERE a.worldid = " + worldId
                    + " AND c.id >= " + FIRST_CHARACTER + " AND c.id < " + (FIRST_CHARACTER + 100));
            s.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }

    private void removeFixtureRows() throws SQLException {
        try (Connection con = db.open(); Statement s = con.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("DELETE FROM characters WHERE id >= " + FIRST_CHARACTER + " AND id < " + (FIRST_CHARACTER + 100));
            s.execute("DELETE FROM accounts WHERE id >= " + FIRST_ACCOUNT + " AND id < " + (FIRST_ACCOUNT + 100));
            s.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }

    private static void assertRefused(Reason reason, ThrowingRunnable call) {
        assertEquals(reason, assertThrows(WorldRefusal.class, call).reason());
    }
}
