package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.ShinePassStore.ActivateResult;
import net.swordie.ms.client.character.events.ShinePassStore.SlotTrack;
import net.swordie.ms.client.character.events.ShinePassStore.State;
import net.swordie.ms.client.character.events.ShinePassStore.TimeResult;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/**
 * Real MariaDB/MySQL integration tests for {@link ShinePassStore} and {@code V387_Shine_Pass_Runs.sql}.
 */
public class ShinePassStoreIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final long RUN_1 = 93_001L;
    private static final long RUN_2 = 93_002L;
    private static final int ACCOUNT_1 = 930_001;
    private static final int ACCOUNT_2 = 930_002;
    private static final int WORLD_1 = 1;
    private static final int WORLD_2 = 45;
    private static final long NOW = 1_796_000_000_000L;
    private static final String TODAY = "2026-12-01";
    private static final String TOMORROW = "2026-12-02";
    private static final int DAILY_CAP_SEC = 18_000;

    private ShinePassStore store;

    @Before
    public void setUp() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + ShinePassStore.TABLE);
        db.migrate(ShinePassStore.MIGRATION);
        store = new ShinePassStore(db::open);
    }

    @After
    public void tearDown() throws Exception {
        db.sql("DELETE FROM " + ShinePassStore.TABLE + " WHERE run_id IN (" + RUN_1 + ", " + RUN_2 + ")");
    }

    @Test
    public void loadEnsureInitActivateOnlineTimeAndClaimsPersistAllFields() throws Exception {
        assertEquals(Optional.empty(), store.load(RUN_1, ACCOUNT_1, WORLD_1));

        State created = store.ensure(RUN_1, ACCOUNT_1, WORLD_1, NOW);
        assertFalse(created.started());
        assertEquals(0, created.maxLevel());
        assertFalse(created.premiumActive());
        assertFalse(created.fashionActive());
        assertEquals("", created.fashionBoughtDate());
        assertEquals(0L, created.accumulatedSec());
        assertEquals("", created.todayDate());
        assertEquals(0, created.todaySec());
        assertEquals(created, store.ensure(RUN_1, ACCOUNT_1, WORLD_1, NOW + 500));

        State synced = store.initOrSync(RUN_1, ACCOUNT_1, WORLD_1, 200, TODAY, NOW + 1_000);
        assertTrue(synced.started());
        assertEquals(200, synced.maxLevel());
        assertEquals(TODAY, synced.todayDate());

        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.PREMIUM, 15, NOW + 2_000).claimed());
        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.FASHION, 39, NOW + 2_000).claimed());
        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.TIME, 0, NOW + 2_000).claimed());
        assertTrue(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.NORMAL, 0, NOW + 2_000).claimed());
        assertTrue(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.COMPLETE, 30, NOW + 3_000).claimed());

        ActivateResult prem = store.activatePremium(RUN_1, ACCOUNT_1, WORLD_1, NOW + 4_000);
        assertTrue(prem.activated());
        assertTrue(prem.state().premiumActive());
        assertFalse(store.activatePremium(RUN_1, ACCOUNT_1, WORLD_1, NOW + 4_500).activated());

        ActivateResult fash = store.activateFashion(RUN_1, ACCOUNT_1, WORLD_1, TODAY, NOW + 5_000);
        assertTrue(fash.activated());
        assertTrue(fash.state().fashionActive());
        assertEquals(TODAY, fash.state().fashionBoughtDate());

        assertTrue(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.PREMIUM, 15, NOW + 6_000).claimed());
        assertTrue(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.FASHION, 52, NOW + 6_500).claimed());
        assertTrue(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, SlotTrack.TIME, 3, NOW + 7_000).claimed());

        TimeResult day1 = store.addOnlineTime(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 10_000, DAILY_CAP_SEC, NOW + 8_000);
        assertEquals(10_000, day1.addedSec());
        TimeResult day2 = store.addOnlineTime(RUN_1, ACCOUNT_1, WORLD_1, TOMORROW, 1_500, DAILY_CAP_SEC, NOW + 9_000);
        assertEquals(1_500, day2.addedSec());

        State loaded = store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow();
        assertTrue(loaded.started());
        assertEquals(200, loaded.maxLevel());
        assertTrue(loaded.premiumActive());
        assertTrue(loaded.fashionActive());
        assertEquals(TODAY, loaded.fashionBoughtDate());
        assertTrue(loaded.isClaimed(SlotTrack.NORMAL, 0));
        assertTrue(loaded.isClaimed(SlotTrack.PREMIUM, 15));
        assertTrue(loaded.isClaimed(SlotTrack.COMPLETE, 30));
        assertTrue(loaded.isClaimed(SlotTrack.FASHION, 52));
        assertTrue(loaded.isClaimed(SlotTrack.TIME, 3));
        assertEquals(11_500L, loaded.accumulatedSec());
        assertEquals(TOMORROW, loaded.todayDate());
        assertEquals(1_500, loaded.todaySec());
    }

    @Test
    public void stateIsIsolatedPerRunAccountAndWorld() throws Exception {
        store.addOnlineTime(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 100, DAILY_CAP_SEC, NOW);
        store.addOnlineTime(RUN_1, ACCOUNT_1, WORLD_2, TODAY, 200, DAILY_CAP_SEC, NOW);
        store.addOnlineTime(RUN_1, ACCOUNT_2, WORLD_1, TODAY, 300, DAILY_CAP_SEC, NOW);
        store.addOnlineTime(RUN_2, ACCOUNT_1, WORLD_1, TODAY, 400, DAILY_CAP_SEC, NOW);

        assertEquals(100L, store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow().accumulatedSec());
        assertEquals(200L, store.load(RUN_1, ACCOUNT_1, WORLD_2).orElseThrow().accumulatedSec());
        assertEquals(300L, store.load(RUN_1, ACCOUNT_2, WORLD_1).orElseThrow().accumulatedSec());
        assertEquals(400L, store.load(RUN_2, ACCOUNT_1, WORLD_1).orElseThrow().accumulatedSec());
    }

    @Test
    public void concurrentFreshRowLockOrCreateCompletesWithoutDeadlock() throws Exception {
        assertEquals(Optional.empty(), store.load(RUN_1, ACCOUNT_1, WORLD_1));

        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<TimeResult>> ticks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                long ts = NOW + i;
                ticks.add(pool.submit(() -> {
                    go.await();
                    return store.addOnlineTime(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 10, DAILY_CAP_SEC, ts);
                }));
            }
            go.countDown();
            for (Future<TimeResult> f : ticks) {
                assertNotNull(f.get(15, TimeUnit.SECONDS));
            }
            assertEquals(threads * 10L, store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow().accumulatedSec());

            CountDownLatch buyGo = new CountDownLatch(1);
            List<Future<ActivateResult>> buys = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                buys.add(pool.submit(() -> {
                    buyGo.await();
                    return store.activatePremium(RUN_1, ACCOUNT_1, WORLD_1, NOW + 100);
                }));
            }
            buyGo.countDown();
            int wins = 0;
            for (Future<ActivateResult> f : buys) {
                if (f.get(15, TimeUnit.SECONDS).activated()) {
                    wins++;
                }
            }
            assertEquals(1, wins);
        } finally {
            pool.shutdownNow();
        }
    }
}
