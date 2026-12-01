package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.BurningExpressStore.AttendResult;
import net.swordie.ms.client.character.events.BurningExpressStore.BuyPassResult;
import net.swordie.ms.client.character.events.BurningExpressStore.CatchupResult;
import net.swordie.ms.client.character.events.BurningExpressStore.ClaimResult;
import net.swordie.ms.client.character.events.BurningExpressStore.ExpressTrack;
import net.swordie.ms.client.character.events.BurningExpressStore.State;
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
 * Real MariaDB/MySQL integration tests for {@link BurningExpressStore} and {@code V352_Burning_Express_Runs.sql}.
 */
public class BurningExpressStoreIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final long RUN_1 = 92_001L;
    private static final long RUN_2 = 92_002L;
    private static final int ACCOUNT_1 = 920_001;
    private static final int ACCOUNT_2 = 920_002;
    private static final int WORLD_1 = 1;
    private static final int WORLD_2 = 45;
    private static final long NOW = 1_795_000_000_000L;
    private static final String TODAY = "2026-11-30";
    private static final String TOMORROW = "2026-12-01";

    private BurningExpressStore store;

    @Before
    public void setUp() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + BurningExpressStore.TABLE);
        db.migrate(BurningExpressStore.MIGRATION);
        store = new BurningExpressStore(db::open);
    }

    @After
    public void tearDown() throws Exception {
        db.sql("DELETE FROM " + BurningExpressStore.TABLE + " WHERE run_id IN (" + RUN_1 + ", " + RUN_2 + ")");
    }

    @Test
    public void loadEnsureAddKillAttendBuyPassCatchupClaimAndResetPersistAllFields() throws Exception {
        assertEquals(Optional.empty(), store.load(RUN_1, ACCOUNT_1, WORLD_1));

        State created = store.ensure(RUN_1, ACCOUNT_1, WORLD_1, NOW);
        assertEquals(0, created.day());
        assertEquals("", created.completeDate());
        assertEquals("", created.killsDate());
        assertEquals(0, created.kills());
        assertFalse(created.passBought());
        assertEquals(created, store.ensure(RUN_1, ACCOUNT_1, WORLD_1, NOW + 500));

        State killed = store.addKill(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 1000, 1000, 21, NOW + 1_000);
        assertEquals(1000, killed.kills());
        assertEquals(TODAY, killed.killsDate());

        AttendResult attended = store.attend(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 1000, 21, NOW + 2_000);
        assertTrue(attended.attended());
        assertEquals(1, attended.state().day());
        assertEquals(TODAY, attended.state().completeDate());
        assertFalse(store.attend(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 1000, 21, NOW + 3_000).attended());

        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, ExpressTrack.SPECIAL, 1, NOW + 4_000).claimed());
        ClaimResult gen1 = store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, ExpressTrack.GENERAL, 1, NOW + 5_000);
        assertTrue(gen1.claimed());
        assertTrue(gen1.state().isClaimed(ExpressTrack.GENERAL, 1));
        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, ExpressTrack.GENERAL, 1, NOW + 6_000).claimed());

        BuyPassResult bought = store.buyPass(RUN_1, ACCOUNT_1, WORLD_1, NOW + 7_000);
        assertTrue(bought.bought());
        assertTrue(bought.state().passBought());
        assertFalse(store.buyPass(RUN_1, ACCOUNT_1, WORLD_1, NOW + 8_000).bought());

        assertTrue(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, ExpressTrack.SPECIAL, 1, NOW + 9_000).claimed());

        CatchupResult caughtUp = store.catchupPass(RUN_1, ACCOUNT_1, WORLD_1, 3, 21, NOW + 10_000);
        assertTrue(caughtUp.caughtUp());
        assertEquals(2, caughtUp.state().day());

        State loaded = store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow();
        assertEquals(2, loaded.day());
        assertTrue(loaded.passBought());
        assertTrue(loaded.isClaimed(ExpressTrack.GENERAL, 1));
        assertTrue(loaded.isClaimed(ExpressTrack.SPECIAL, 1));

        State reset = store.resetDay(RUN_1, ACCOUNT_1, WORLD_1, NOW + 11_000);
        assertEquals("", reset.completeDate());
        assertEquals("", reset.killsDate());
        assertEquals(0, reset.kills());
        assertEquals(2, reset.day());

        State tomorrowKills = store.addKill(RUN_1, ACCOUNT_1, WORLD_1, TOMORROW, 12, 1000, 21, NOW + 12_000);
        assertEquals(12, tomorrowKills.kills());
        assertEquals(TOMORROW, tomorrowKills.killsDate());
    }

    @Test
    public void stateIsIsolatedPerRunAccountAndWorld() throws Exception {
        store.addKill(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 100, 1000, 21, NOW);
        store.addKill(RUN_1, ACCOUNT_1, WORLD_2, TODAY, 200, 1000, 21, NOW);
        store.addKill(RUN_1, ACCOUNT_2, WORLD_1, TODAY, 300, 1000, 21, NOW);
        store.addKill(RUN_2, ACCOUNT_1, WORLD_1, TODAY, 400, 1000, 21, NOW);

        assertEquals(100, store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow().kills());
        assertEquals(200, store.load(RUN_1, ACCOUNT_1, WORLD_2).orElseThrow().kills());
        assertEquals(300, store.load(RUN_1, ACCOUNT_2, WORLD_1).orElseThrow().kills());
        assertEquals(400, store.load(RUN_2, ACCOUNT_1, WORLD_1).orElseThrow().kills());
    }

    @Test
    public void concurrentFreshRowLockOrCreateCompletesWithoutDeadlock() throws Exception {
        assertEquals(Optional.empty(), store.load(RUN_1, ACCOUNT_1, WORLD_1));

        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<State>> kills = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                long ts = NOW + i;
                kills.add(pool.submit(() -> {
                    go.await();
                    return store.addKill(RUN_1, ACCOUNT_1, WORLD_1, TODAY, 10, 1000, 21, ts);
                }));
            }
            go.countDown();
            for (Future<State> f : kills) {
                assertNotNull(f.get(15, TimeUnit.SECONDS));
            }
            assertEquals(threads * 10, store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow().kills());

            CountDownLatch buyGo = new CountDownLatch(1);
            List<Future<BuyPassResult>> buys = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                buys.add(pool.submit(() -> {
                    buyGo.await();
                    return store.buyPass(RUN_1, ACCOUNT_1, WORLD_1, NOW + 100);
                }));
            }
            buyGo.countDown();
            int wins = 0;
            for (Future<BuyPassResult> f : buys) {
                if (f.get(15, TimeUnit.SECONDS).bought()) {
                    wins++;
                }
            }
            assertEquals(1, wins);
        } finally {
            pool.shutdownNow();
        }
    }
}
