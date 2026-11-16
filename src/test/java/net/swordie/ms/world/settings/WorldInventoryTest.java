package net.swordie.ms.world.settings;

import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryStore;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** A start's worlds are the registry's, never the world files': the files are read by the one-time import only. */
public class WorldInventoryTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int BERA = WorldId.Bera.getVal();
    private static final int AURORA = WorldId.Aurora.getVal();
    private static final int ELYSIUM = WorldId.Elysium.getVal();
    private static final int KRADIA = WorldId.Kradia.getVal();
    private static final int FIRST_ACCOUNT = 2_000_000_700;
    private static final String ACTOR = "inventory test";

    private int accounts;

    @Before
    public void emptyRegistry() throws Exception {
        SettingsRouteFixture.clearWorldRegistry(db);
    }

    @After
    public void leaveItEmpty() throws Exception {
        SettingsRouteFixture.clearWorldRegistry(db);
    }

    @Test
    public void inventoryIsTheRegistry() throws Exception {
        try (Connection con = transaction()) {
            WorldRegistryStore.insert(con, record(BERA, "Bera", WorldType.Normal, 2, true, false), ACTOR);
            WorldRegistryStore.insert(con, record(AURORA, "Aurora", WorldType.Reboot, 4, false, false), ACTOR);

            WorldInventory.Snapshot snapshot = WorldInventory.read(con);

            assertEquals(Set.of(1, 17), snapshot.configured().keySet());
            assertEquals(Set.of(1), snapshot.enabledIds());
            assertEquals(Map.of(BERA, new WorldConfig.Descriptor(BERA, "Bera", WorldType.Normal, true, 2),
                    AURORA, new WorldConfig.Descriptor(AURORA, "Aurora", WorldType.Reboot, false, 4)),
                    snapshot.configured());
            assertEquals(Set.of(), snapshot.accountWorldIds());
            con.rollback();
        }
    }

    @Test
    public void deletedWorldIsNotInTheInventoryEvenWithAccounts() throws Exception {
        try (Connection con = transaction()) {
            WorldRegistryStore.insert(con, record(BERA, "Bera", WorldType.Normal, 2, true, false), ACTOR);
            WorldRegistryStore.insert(con, record(ELYSIUM, "Elysium", WorldType.Normal, 1, false, true), ACTOR);
            account(con, ELYSIUM);
            account(con, BERA);

            WorldInventory.Snapshot snapshot = WorldInventory.read(con);

            assertFalse(snapshot.worldIds().contains(18));
            assertFalse(snapshot.configured().containsKey(ELYSIUM));
            assertEquals(Set.of(BERA), snapshot.accountWorldIds());
            con.rollback();
        }
    }

    @Test
    public void anAccountsWorldWithoutARecordIsKeptForItsSettings() throws Exception {
        try (Connection con = transaction()) {
            WorldRegistryStore.insert(con, record(BERA, "Bera", WorldType.Normal, 2, true, false), ACTOR);
            account(con, KRADIA);

            WorldInventory.Snapshot snapshot = WorldInventory.read(con);

            assertFalse(snapshot.configured().containsKey(KRADIA));
            assertEquals(List.of(BERA, KRADIA), List.copyOf(snapshot.worldIds()));
            assertEquals(Set.of(BERA), snapshot.enabledIds());
            con.rollback();
        }
    }

    @Test
    public void anAccountOnlyWorldIsRetainedNotConfigured() throws Exception {
        try (Connection con = transaction()) {
            WorldRegistryStore.insert(con, record(BERA, "Bera", WorldType.Normal, 2, true, false), ACTOR);
            WorldRegistryStore.insert(con, accountOnly(KRADIA), ACTOR);
            account(con, KRADIA);

            WorldInventory.Snapshot snapshot = WorldInventory.read(con);

            assertFalse(snapshot.configured().containsKey(KRADIA));
            assertTrue("its settings are kept", snapshot.worldIds().contains(KRADIA));
            assertEquals(Set.of(BERA), snapshot.configured().keySet());
            assertEquals(Set.of(BERA), snapshot.enabledIds());
            con.rollback();
        }
    }

    @Test
    public void anAccountOnlyWorldIsConfiguredOnceReopenedAndOpened() throws Exception {
        try (Connection con = transaction()) {
            WorldRegistryStore.insert(con, accountOnly(KRADIA), ACTOR);
            account(con, KRADIA);
            WorldRecord guessed = WorldRegistryStore.read(con, KRADIA);
            WorldRecord reopened = WorldRegistryStore.update(con, withOpen(guessed, true), guessed.revision(), ACTOR);

            assertEquals("a reopened world is built by the next start", Set.of(KRADIA),
                    WorldInventory.read(con).enabledIds());

            WorldRegistryStore.markOpened(con, List.of(KRADIA));
            WorldRecord opened = WorldRegistryStore.read(con, KRADIA);
            assertFalse(opened.typeUnverified());
            WorldRegistryStore.update(con, withOpen(opened, false), opened.revision(), ACTOR);

            WorldInventory.Snapshot closedAgain = WorldInventory.read(con);
            assertEquals("closed again, it stays a configured world",
                    new WorldConfig.Descriptor(KRADIA, reopened.name(), WorldType.Normal, false, 1),
                    closedAgain.configured().get(KRADIA));
            assertEquals(Set.of(), closedAgain.enabledIds());
            con.rollback();
        }
    }

    @Test
    public void anEmptyRegistryRunsNoWorld() throws Exception {
        try (Connection con = transaction()) {
            WorldInventory.Snapshot snapshot = WorldInventory.read(con);

            assertEquals(Map.of(), snapshot.configured());
            assertEquals(Set.of(), snapshot.enabledIds());
            con.rollback();
        }
    }

    /** What the import writes for a world only accounts are in: closed, its type a guess, opened before. */
    private static WorldRecord accountOnly(int worldId) {
        return new WorldRecord(worldId, WorldId.fromVal(worldId).name(), WorldType.Normal, 1, false, Instant.now(),
                false, null, true, false, 0);
    }

    private static WorldRecord withOpen(WorldRecord record, boolean open) {
        return new WorldRecord(record.worldId(), record.name(), record.type(), record.channels(), open,
                record.firstOpenedAt(), record.hadCharacter(), record.pendingType(), record.typeUnverified(),
                record.deleted(), record.revision());
    }

    private static WorldRecord record(int worldId, String name, WorldType type, int channels, boolean open,
                                      boolean deleted) {
        return new WorldRecord(worldId, name, type, channels, open, open ? Instant.now() : null, false, null, false,
                deleted, 0);
    }

    /** A transaction on a database with no accounts or characters but the ones a test adds; always rolled back. */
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

    private void account(Connection con, int worldId) throws SQLException {
        try (Statement s = con.createStatement()) {
            s.execute("INSERT INTO accounts (id, worldid) VALUES (" + (FIRST_ACCOUNT + accounts++) + ", " + worldId
                    + ")");
        }
    }
}
