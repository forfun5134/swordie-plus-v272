package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.challenger.ChallengerPassStore.ActivateResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.BuyPointsResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimAllResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PassTrack;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PurchaseResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.State;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.sql.Connection;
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
 * Real MariaDB/MySQL integration tests for {@link ChallengerPassStore} and {@code V385_Challenger_Pass_Runs.sql}.
 */
public class ChallengerPassStoreIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final long RUN_1 = 91_001L;
    private static final long RUN_2 = 91_002L;
    private static final int ACCOUNT_1 = 910_001;
    private static final int ACCOUNT_2 = 910_002;
    private static final int WORLD_1 = 1;
    private static final int WORLD_2 = 45;
    private static final long NOW = 1_795_000_000_000L;

    private ChallengerPassStore store;

    @Before
    public void setUp() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + ChallengerPassStore.TABLE);
        db.migrate(ChallengerPassStore.MIGRATION);
        store = new ChallengerPassStore(db::open);
    }

    @After
    public void tearDown() throws Exception {
        db.sql("DELETE FROM " + ChallengerPassStore.TABLE + " WHERE run_id IN (" + RUN_1 + ", " + RUN_2 + ")");
    }

    @Test
    public void loadEnsureAndUpdatePersistAllFields() throws Exception {
        assertEquals(Optional.empty(), store.load(RUN_1, ACCOUNT_1, WORLD_1));

        State created = store.ensure(RUN_1, ACCOUNT_1, WORLD_1, NOW);
        assertEquals(RUN_1, created.runId());
        assertEquals(ACCOUNT_1, created.accountId());
        assertEquals(WORLD_1, created.worldId());
        assertEquals(0, created.lv());
        assertEquals(NOW, created.updatedAtMs());
        assertEquals(created, store.ensure(RUN_1, ACCOUNT_1, WORLD_1, NOW + 500));

        State updated = store.update(RUN_1, ACCOUNT_1, WORLD_1, s -> s.toBuilder()
                .lv(12)
                .exp(45)
                .thisWeekExp(300)
                .priorEarned(500)
                .totalBought(200)
                .resetDate("26/11/25")
                .lastLoginDate("2026-11-30")
                .da(3)
                .ed(1)
                .mp(7)
                .wb(6)
                .m0(12_345)
                .bp(200)
                .missionsMask(0b101)
                .build(), NOW + 1_000);

        State loaded = store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow();
        assertEquals(updated, loaded);
        assertEquals(12, loaded.lv());
        assertEquals(45, loaded.exp());
        assertEquals(300, loaded.thisWeekExp());
        assertEquals(500, loaded.priorEarned());
        assertEquals(200, loaded.totalBought());
        assertEquals("26/11/25", loaded.resetDate());
        assertEquals("2026-11-30", loaded.lastLoginDate());
        assertEquals(3, loaded.da());
        assertEquals(1, loaded.ed());
        assertEquals(7, loaded.mp());
        assertEquals(6, loaded.wb());
        assertEquals(12_345, loaded.m0());
        assertEquals(200, loaded.bp());
        assertTrue(loaded.isMissionCompleted(0));
        assertFalse(loaded.isMissionCompleted(1));
        assertTrue(loaded.isMissionCompleted(2));
        assertEquals(NOW + 1_000, loaded.updatedAtMs());
    }

    @Test
    public void claimSlotEnforcesTrackLevelAndSingleClaim() throws Exception {
        store.update(RUN_1, ACCOUNT_1, WORLD_1, s -> s.toBuilder().lv(3).build(), NOW);

        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, 0, NOW + 1).claimed());
        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, 4, NOW + 2).claimed());
        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP, 1, NOW + 3).claimed());
        assertFalse(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, 1, NOW + 4).claimed());

        ClaimResult first = store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, 2, NOW + 5);
        assertTrue(first.claimed());
        assertTrue(first.state().isClaimed(PassTrack.NORMAL, 2));

        ClaimResult second = store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, 2, NOW + 6);
        assertFalse(second.claimed());
        assertEquals(first.state(), second.state());
    }

    @Test
    public void concurrentClaimSlotHasOnlyOneWinner() throws Exception {
        store.update(RUN_1, ACCOUNT_1, WORLD_1, s -> s.toBuilder().lv(5).build(), NOW);

        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<ClaimResult>> futures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, 5, NOW + 10);
                }));
            }
            go.countDown();
            int wins = 0;
            for (Future<ClaimResult> f : futures) {
                if (f.get(15, TimeUnit.SECONDS).claimed()) {
                    wins++;
                }
            }
            assertEquals(1, wins);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void claimAllClaimsRemainingEligibleLevelsOnce() throws Exception {
        store.update(RUN_1, ACCOUNT_1, WORLD_1, s -> s.toBuilder().lv(4).build(), NOW);
        assertTrue(store.claimSlot(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, 2, NOW + 1).claimed());

        ClaimAllResult first = store.claimAll(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, NOW + 2);
        assertEquals(List.of(1, 3, 4), first.levels());
        for (int level = 1; level <= 4; level++) {
            assertTrue(first.state().isClaimed(PassTrack.NORMAL, level));
        }

        ClaimAllResult second = store.claimAll(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.NORMAL, NOW + 3);
        assertTrue(second.levels().isEmpty());
        assertTrue(store.claimAll(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP, NOW + 4).levels().isEmpty());
    }

    @Test
    public void purchaseAndActivationEnforceSinglePurchaseAndExpPrerequisite() throws Exception {
        assertFalse(store.activateTrack(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, NOW).activated());
        assertFalse(store.markPurchased(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, true, NOW).purchased());

        PurchaseResult premTicket = store.markPurchased(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, false, NOW + 1);
        assertTrue(premTicket.purchased());
        assertTrue(premTicket.state().premiumPurchased());
        assertFalse(premTicket.state().premiumActive());
        assertFalse(store.markPurchased(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, false, NOW + 2).purchased());
        assertFalse(store.activateTrack(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, NOW + 3).activated());

        PurchaseResult expTicket = store.markPurchased(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP, false, NOW + 4);
        assertTrue(expTicket.purchased());
        assertFalse(store.markPurchased(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP, false, NOW + 5).purchased());

        ActivateResult expActivated = store.activateTrack(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP, NOW + 6);
        assertTrue(expActivated.activated());
        assertTrue(expActivated.state().expActive());
        assertFalse(store.activateTrack(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP, NOW + 7).activated());

        ActivateResult premActivated = store.activateTrack(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, NOW + 8);
        assertTrue(premActivated.activated());
        assertTrue(premActivated.state().premiumActive());
        assertFalse(store.activateTrack(RUN_1, ACCOUNT_1, WORLD_1, PassTrack.PREMIUM, NOW + 9).activated());
    }

    @Test
    public void connectionLevelMarkPurchasedParticipatesInCallerTransaction() throws Exception {
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            Connection tx = HeroicTestDatabase.callerTransaction(con);
            PurchaseResult result = ChallengerPassStore.markPurchased(tx, RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP,
                    false, NOW);
            assertTrue(result.purchased());
            con.rollback();
        }
        assertEquals(Optional.empty(), store.load(RUN_1, ACCOUNT_1, WORLD_1));

        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            Connection tx = HeroicTestDatabase.callerTransaction(con);
            assertTrue(ChallengerPassStore.markPurchased(tx, RUN_1, ACCOUNT_1, WORLD_1, PassTrack.EXP, true, NOW)
                    .purchased());
            con.commit();
        }
        State loaded = store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow();
        assertTrue(loaded.expPurchased());
        assertTrue(loaded.expActive());
    }

    @Test
    public void stateIsIsolatedPerRunAccountAndWorld() throws Exception {
        store.update(RUN_1, ACCOUNT_1, WORLD_1, s -> s.toBuilder().lv(5).da(2).build(), NOW);
        store.update(RUN_1, ACCOUNT_1, WORLD_2, s -> s.toBuilder().lv(9).da(4).build(), NOW);
        store.update(RUN_1, ACCOUNT_2, WORLD_1, s -> s.toBuilder().lv(15).da(1).build(), NOW);
        store.update(RUN_2, ACCOUNT_1, WORLD_1, s -> s.toBuilder().lv(20).da(5).build(), NOW);

        assertEquals(5, store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow().lv());
        assertEquals(9, store.load(RUN_1, ACCOUNT_1, WORLD_2).orElseThrow().lv());
        assertEquals(15, store.load(RUN_1, ACCOUNT_2, WORLD_1).orElseThrow().lv());
        assertEquals(20, store.load(RUN_2, ACCOUNT_1, WORLD_1).orElseThrow().lv());
    }

    @Test
    public void buyPointsEnforcesWeeklyCapAllowanceAndMaxLevel() throws Exception {
        assertFalse(store.buyPoints(RUN_1, ACCOUNT_1, WORLD_1, 0, 1_000, 1_000, NOW).bought());
        assertFalse(store.buyPoints(RUN_1, ACCOUNT_1, WORLD_1, 300, 1_000, 200, NOW).bought());

        BuyPointsResult r1 = store.buyPoints(RUN_1, ACCOUNT_1, WORLD_1, 250, 500, 500, NOW + 1);
        assertTrue(r1.bought());
        assertEquals(2, r1.state().lv());
        assertEquals(50, r1.state().exp());
        assertEquals(250, r1.state().bp());
        assertEquals(250, r1.state().totalBought());
        assertEquals(0, r1.state().thisWeekExp());

        assertFalse(store.buyPoints(RUN_1, ACCOUNT_1, WORLD_1, 300, 500, 500, NOW + 2).bought());

        store.update(RUN_1, ACCOUNT_1, WORLD_1, s -> s.toBuilder().lv(29).exp(60).bp(0).build(), NOW + 3);
        BuyPointsResult capped = store.buyPoints(RUN_1, ACCOUNT_1, WORLD_1, 200, 1_000, 1_000, NOW + 4);
        assertTrue(capped.bought());
        assertEquals(30, capped.state().lv());
        assertEquals(0, capped.state().exp());
        assertFalse(store.buyPoints(RUN_1, ACCOUNT_1, WORLD_1, 100, 1_000, 1_000, NOW + 5).bought());
    }

    @Test
    public void concurrentFreshRowLockOrCreateCompletesWithoutDeadlock() throws Exception {
        assertEquals(Optional.empty(), store.load(RUN_1, ACCOUNT_1, WORLD_1));

        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<State>> updates = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                long ts = NOW + i;
                updates.add(pool.submit(() -> {
                    go.await();
                    return store.update(RUN_1, ACCOUNT_1, WORLD_1, s -> s.toBuilder().da(s.da() + 1).build(), ts);
                }));
            }
            go.countDown();
            for (Future<State> f : updates) {
                assertNotNull(f.get(15, TimeUnit.SECONDS));
            }
            assertEquals(threads, store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow().da());

            CountDownLatch buyGo = new CountDownLatch(1);
            List<Future<BuyPointsResult>> buys = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                buys.add(pool.submit(() -> {
                    buyGo.await();
                    return store.buyPoints(RUN_1, ACCOUNT_1, WORLD_1, 100, 1_000,
                            s -> Math.max(0, 300 - s.totalBought()), NOW + 100);
                }));
            }
            buyGo.countDown();
            int wins = 0;
            for (Future<BuyPointsResult> f : buys) {
                if (f.get(15, TimeUnit.SECONDS).bought()) {
                    wins++;
                }
            }
            assertEquals(3, wins);
        } finally {
            pool.shutdownNow();
        }
        State loaded = store.load(RUN_1, ACCOUNT_1, WORLD_1).orElseThrow();
        assertEquals(300, loaded.totalBought());
        assertEquals(3, loaded.lv());
    }
}
