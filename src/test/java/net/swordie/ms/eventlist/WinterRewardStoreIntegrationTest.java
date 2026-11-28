package net.swordie.ms.eventlist;

import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.RunRewards.Problem;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.Connection;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** Winter Countdown's rewards per world, on the disposable database. */
public class WinterRewardStoreIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int BERA = 1, KRONOS = 45;
    private static final int FIRST_SLOT = 1, LAST_SLOT = 33;
    private static final int UNSHOWN_SLOT = 5;
    private static final int POTION = 2000005;
    private static final int OTHER_POTION = 2000006;
    private static final int POTION_COUNT = 3;
    private static final int ACTUALLY_SOL_ERDA = 0;
    private static final int FIRST_SAVE = 1;
    private static final String ACTOR = "admin";
    private static final long NOW = 1_800_000_000_000L;
    private static final int CLIENT_SLOT_ONE_ITEM = 2450163;
    private static final int CLIENT_SLOT_ONE_COUNT = 5;

    @Before
    public void tables() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + WinterRewardStore.TABLE, "DROP TABLE IF EXISTS "
                + WinterRewardStore.REVISION_TABLE);
        db.migrate(WinterRewardStore.MIGRATION);
    }

    private int save(int world, int revision, Map<Integer, Optional<RewardValue>> changes) throws Exception {
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            int saved = WinterRewardStore.save(con, world, revision, changes, ACTOR, NOW);
            con.commit();
            return saved;
        }
    }

    private Map<Integer, RewardValue> effective(int world) throws Exception {
        try (Connection con = db.open()) {
            return WinterRewardStore.effective(con, world);
        }
    }

    @Test
    public void migrationTwiceIsHarmless() throws Exception {
        save(BERA, 0, Map.of(FIRST_SLOT, Optional.of(new RewardValue(POTION, POTION_COUNT, 0))));
        db.migrate(WinterRewardStore.MIGRATION);
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));
        assertEquals(FIRST_SAVE, db.scalar("SELECT revision FROM " + WinterRewardStore.REVISION_TABLE));
    }

    @Test
    public void defaultsAreTheClientsSlots() throws Exception {
        Map<Integer, RewardValue> rewards = effective(BERA);
        assertEquals(LAST_SLOT, rewards.size());
        for (int slot = FIRST_SLOT; slot <= LAST_SLOT; slot++) {
            assertNotNull("slot " + slot, rewards.get(slot));
            assertTrue(rewards.get(slot).item() > 0);
        }
        assertEquals(new RewardValue(CLIENT_SLOT_ONE_ITEM, CLIENT_SLOT_ONE_COUNT, 0), rewards.get(FIRST_SLOT));
        assertEquals("a slot the window draws no count for gives one", 1, rewards.get(UNSHOWN_SLOT).count());
        assertEquals(WinterRewardStore.defaults(), rewards);
    }

    @Test
    public void worldsDiffer() throws Exception {
        RewardValue edited = new RewardValue(POTION, POTION_COUNT, 0);
        save(BERA, 0, Map.of(FIRST_SLOT, Optional.of(edited)));
        assertEquals(edited, effective(BERA).get(FIRST_SLOT));
        assertEquals(new RewardValue(CLIENT_SLOT_ONE_ITEM, CLIENT_SLOT_ONE_COUNT, 0), effective(KRONOS).get(FIRST_SLOT));
        try (Connection con = db.open()) {
            assertEquals(FIRST_SAVE, WinterRewardStore.revision(con, BERA));
            assertEquals(0, WinterRewardStore.revision(con, KRONOS));
        }
    }

    @Test
    public void aValueEqualToTheClientsLeavesNoRowAndAResetRemovesOne() throws Exception {
        save(BERA, 0, Map.of(FIRST_SLOT, Optional.of(new RewardValue(POTION, POTION_COUNT, 0))));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));
        save(BERA, 1, Map.of(FIRST_SLOT, Optional.of(new RewardValue(CLIENT_SLOT_ONE_ITEM, CLIENT_SLOT_ONE_COUNT, 0))));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));
        save(BERA, 2, Map.of(FIRST_SLOT, Optional.of(new RewardValue(OTHER_POTION, 1, 0))));
        save(BERA, 3, Map.of(FIRST_SLOT, Optional.empty()));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM " + WinterRewardStore.TABLE));
    }

    @Test
    public void staleRevisionRefused() throws Exception {
        save(BERA, 0, Map.of(FIRST_SLOT, Optional.of(new RewardValue(POTION, POTION_COUNT, 0))));
        WinterRewardStore.StaleRevisionException stale = assertThrows(WinterRewardStore.StaleRevisionException.class,
                () -> save(BERA, 0, Map.of(2, Optional.of(new RewardValue(OTHER_POTION, 1, 0)))));
        assertEquals(FIRST_SAVE, stale.current());
        assertEquals("nothing of the stale save is written", 1, db.scalar("SELECT COUNT(*) FROM "
                + WinterRewardStore.TABLE));
        assertEquals(FIRST_SAVE, db.scalar("SELECT revision FROM " + WinterRewardStore.REVISION_TABLE));
    }

    @Test
    public void checksUseTheSharedRefusals() {
        assertNull(WinterRewardStore.check(FIRST_SLOT, new RewardValue(POTION, POTION_COUNT, 0)));
        assertEquals(Problem.SLOT_UNKNOWN, WinterRewardStore.check(LAST_SLOT + 1, new RewardValue(POTION, 1, 0)).code());
        assertEquals(Problem.ITEM_UNKNOWN, WinterRewardStore.check(FIRST_SLOT,
                new RewardValue(ACTUALLY_SOL_ERDA, 1, 0)).code());
        assertEquals(Problem.ITEM_UNKNOWN, WinterRewardStore.check(FIRST_SLOT,
                new RewardValue(2_100_000_000, 1, 0)).code());
        assertEquals(Problem.COUNT_RANGE, WinterRewardStore.check(FIRST_SLOT, new RewardValue(POTION, 0, 0)).code());
        assertEquals(Problem.SYMBOL_LEVEL_RANGE, WinterRewardStore.check(FIRST_SLOT,
                new RewardValue(POTION, 1, 3)).code());
    }

    @Test
    public void countOnSlotWithoutCountRefused() {
        assertEquals(Problem.COUNT_RANGE, WinterRewardStore.check(UNSHOWN_SLOT, new RewardValue(POTION, 4, 0)).code());
        assertNull(WinterRewardStore.check(UNSHOWN_SLOT, new RewardValue(POTION, 1, 0)));
        assertEquals(1, WinterRewardStore.maxCount(UNSHOWN_SLOT, POTION));
    }
}
