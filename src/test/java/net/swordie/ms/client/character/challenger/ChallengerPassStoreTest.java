package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ActivateResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.BuyPointsResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimAllResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PassTrack;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PurchaseResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.State;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

import static org.junit.Assert.*;

/**
 * Unit and JDBC-contract tests for {@link ChallengerPassStore} and {@code V385_Challenger_Pass_Runs.sql}
 * running without an external database.
 */
public class ChallengerPassStoreTest {

    private static final long RUN_1 = 401L;
    private static final long RUN_2 = 402L;
    private static final int ACC_1 = 1_001;
    private static final int ACC_2 = 1_002;
    private static final int WORLD_1 = 1;
    private static final int WORLD_2 = 45;
    private static final long NOW = 1_795_000_000_000L;

    private FakeDatabase db;
    private ChallengerPassStore store;

    @Before
    public void setUp() {
        db = new FakeDatabase();
        store = new ChallengerPassStore(db::open);
    }

    @Test
    public void migrationFileDefinesExpectedTableColumnsAndPrimaryKey() throws Exception {
        Path migration = Path.of("sql", "migration", ChallengerPassStore.MIGRATION);
        assertTrue("Migration file should exist", Files.isRegularFile(migration));
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS " + ChallengerPassStore.TABLE));
        for (String column : List.of(
                "run_id BIGINT NOT NULL",
                "account_id INT NOT NULL",
                "world_id INT NOT NULL",
                "lv INT NOT NULL DEFAULT 0",
                "exp INT NOT NULL DEFAULT 0",
                "this_week_exp INT NOT NULL DEFAULT 0",
                "prior_earned INT NOT NULL DEFAULT 0",
                "total_bought INT NOT NULL DEFAULT 0",
                "reset_date VARCHAR(16) NOT NULL DEFAULT ''",
                "last_login_date VARCHAR(16) NOT NULL DEFAULT ''",
                "da INT NOT NULL DEFAULT 0",
                "ed INT NOT NULL DEFAULT 0",
                "mp INT NOT NULL DEFAULT 0",
                "wb INT NOT NULL DEFAULT 0",
                "m0 INT NOT NULL DEFAULT 0",
                "bp INT NOT NULL DEFAULT 0",
                "missions_mask INT NOT NULL DEFAULT 0",
                "exp_purchased TINYINT(1) NOT NULL DEFAULT 0",
                "exp_active TINYINT(1) NOT NULL DEFAULT 0",
                "premium_purchased TINYINT(1) NOT NULL DEFAULT 0",
                "premium_active TINYINT(1) NOT NULL DEFAULT 0",
                "normal_claimed_mask BIGINT NOT NULL DEFAULT 0",
                "exp_claimed_mask BIGINT NOT NULL DEFAULT 0",
                "premium_claimed_mask BIGINT NOT NULL DEFAULT 0",
                "updated_at_ms BIGINT NOT NULL DEFAULT 0",
                "PRIMARY KEY (run_id, account_id, world_id)",
                "InnoDB",
                "utf8mb4")) {
            assertTrue("Missing DDL column: " + column, sql.contains(column));
        }
    }

    @Test
    public void stateHelpersCheckBoundsAndMasks() {
        State s = State.empty(RUN_1, ACC_1, WORLD_1, NOW)
                .withClaimed(PassTrack.NORMAL, 1)
                .withClaimed(PassTrack.NORMAL, 30)
                .withMissionCompleted(0)
                .withMissionCompleted(10);

        assertTrue(s.isClaimed(PassTrack.NORMAL, 1));
        assertTrue(s.isClaimed(PassTrack.NORMAL, 30));
        assertFalse(s.isClaimed(PassTrack.NORMAL, 2));
        assertFalse(s.isClaimed(PassTrack.NORMAL, 0));
        assertFalse(s.isClaimed(PassTrack.NORMAL, 31));
        assertFalse(s.isClaimed(PassTrack.EXP, 1));
        assertTrue(s.isMissionCompleted(0));
        assertTrue(s.isMissionCompleted(10));
        assertFalse(s.isMissionCompleted(1));
        assertFalse(s.isMissionCompleted(-1));
        assertTrue(s.isTrackActive(PassTrack.NORMAL));
        assertFalse(s.isTrackActive(PassTrack.EXP));
        assertFalse(s.isTrackActive(PassTrack.PREMIUM));
        assertThrows(NullPointerException.class, () -> s.withClaimed(null, 0));
    }

    @Test
    public void claimSlotUsesForUpdateAndAllowsOnlyOneWinnerConcurrently() throws Exception {
        store.update(RUN_1, ACC_1, WORLD_1, s -> s.toBuilder().lv(10).build(), NOW);

        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<ClaimResult>> futures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return store.claimSlot(RUN_1, ACC_1, WORLD_1, PassTrack.NORMAL, 7, NOW + 5);
                }));
            }
            go.countDown();
            int wins = 0;
            for (Future<ClaimResult> f : futures) {
                if (f.get(10, TimeUnit.SECONDS).claimed()) {
                    wins++;
                }
            }
            assertEquals(1, wins);
        } finally {
            pool.shutdownNow();
        }
        assertTrue(db.sawForUpdate);
        assertTrue(store.load(RUN_1, ACC_1, WORLD_1).orElseThrow().isClaimed(PassTrack.NORMAL, 7));
    }

    @Test
    public void claimAllReturnsOnlyNewlyClaimedLevelsInOrder() throws Exception {
        store.update(RUN_1, ACC_1, WORLD_1, s -> s.toBuilder().lv(5).expActive(true).build(), NOW);
        assertTrue(store.claimSlot(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, 1, NOW + 1).claimed());
        assertTrue(store.claimSlot(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, 4, NOW + 2).claimed());

        ClaimAllResult first = store.claimAll(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, NOW + 3);
        assertEquals(List.of(2, 3, 5), first.levels());
        assertTrue(store.claimAll(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, NOW + 4).levels().isEmpty());
        assertTrue(store.claimAll(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, NOW + 5).levels().isEmpty());
    }

    @Test
    public void markPurchasedAndActivateEnforceSinglePurchaseAndExpPrerequisite() throws Exception {
        assertFalse(store.markPurchased(RUN_1, ACC_1, WORLD_1, PassTrack.NORMAL, true, NOW).purchased());
        assertFalse(store.activateTrack(RUN_1, ACC_1, WORLD_1, PassTrack.NORMAL, NOW).activated());
        assertFalse(store.activateTrack(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, NOW).activated());
        assertFalse(store.markPurchased(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, true, NOW).purchased());

        PurchaseResult premBought = store.markPurchased(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, false, NOW + 1);
        assertTrue(premBought.purchased());
        assertTrue(premBought.state().premiumPurchased());
        assertFalse(premBought.state().premiumActive());
        assertFalse(store.markPurchased(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, false, NOW + 2).purchased());
        assertFalse(store.activateTrack(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, NOW + 3).activated());

        PurchaseResult expBought = store.markPurchased(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, false, NOW + 4);
        assertTrue(expBought.purchased());
        assertFalse(store.markPurchased(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, false, NOW + 5).purchased());

        ActivateResult expActive = store.activateTrack(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, NOW + 6);
        assertTrue(expActive.activated());
        assertTrue(expActive.state().expActive());
        assertFalse(store.activateTrack(RUN_1, ACC_1, WORLD_1, PassTrack.EXP, NOW + 7).activated());

        ActivateResult premActive = store.activateTrack(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, NOW + 8);
        assertTrue(premActive.activated());
        assertTrue(premActive.state().premiumActive());
        assertFalse(store.activateTrack(RUN_1, ACC_1, WORLD_1, PassTrack.PREMIUM, NOW + 9).activated());
    }

    @Test
    public void connectionLevelMarkPurchasedNeverCommitsOrClosesAndRollsBackCleanly() throws Exception {
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            Connection tx = callerTransaction(con);
            assertTrue(ChallengerPassStore.markPurchased(tx, RUN_1, ACC_1, WORLD_1, PassTrack.EXP, true, NOW)
                    .purchased());
            con.rollback();
        }
        assertEquals(Optional.empty(), store.load(RUN_1, ACC_1, WORLD_1));

        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            Connection tx = callerTransaction(con);
            assertTrue(ChallengerPassStore.markPurchased(tx, RUN_1, ACC_1, WORLD_1, PassTrack.EXP, false, NOW)
                    .purchased());
            con.commit();
        }
        State loaded = store.load(RUN_1, ACC_1, WORLD_1).orElseThrow();
        assertTrue(loaded.expPurchased());
        assertFalse(loaded.expActive());
    }

    @Test
    public void isolationAcrossRunsAccountsAndWorlds() throws Exception {
        store.update(RUN_1, ACC_1, WORLD_1, s -> s.toBuilder().lv(2).build(), NOW);
        store.update(RUN_1, ACC_1, WORLD_2, s -> s.toBuilder().lv(4).build(), NOW);
        store.update(RUN_1, ACC_2, WORLD_1, s -> s.toBuilder().lv(6).build(), NOW);
        store.update(RUN_2, ACC_1, WORLD_1, s -> s.toBuilder().lv(8).build(), NOW);

        assertEquals(2, store.load(RUN_1, ACC_1, WORLD_1).orElseThrow().lv());
        assertEquals(4, store.load(RUN_1, ACC_1, WORLD_2).orElseThrow().lv());
        assertEquals(6, store.load(RUN_1, ACC_2, WORLD_1).orElseThrow().lv());
        assertEquals(8, store.load(RUN_2, ACC_1, WORLD_1).orElseThrow().lv());
    }

    @Test
    public void buyPointsEnforcesWeeklyCapAllowanceAndLevel30Cap() throws Exception {
        assertFalse(store.buyPoints(RUN_1, ACC_1, WORLD_1, -100, 1_000, 1_000, NOW).bought());
        assertFalse(store.buyPoints(RUN_1, ACC_1, WORLD_1, 300, 1_000, 200, NOW).bought());

        BuyPointsResult ok = store.buyPoints(RUN_1, ACC_1, WORLD_1, 400, 500, 1_000, NOW + 1);
        assertTrue(ok.bought());
        assertEquals(4, ok.state().lv());
        assertEquals(0, ok.state().exp());
        assertEquals(400, ok.state().bp());
        assertEquals(400, ok.state().totalBought());

        assertFalse(store.buyPoints(RUN_1, ACC_1, WORLD_1, 200, 500, 1_000, NOW + 2).bought());

        store.update(RUN_1, ACC_1, WORLD_1, s -> s.toBuilder().lv(29).exp(50).bp(0).build(), NOW + 3);
        BuyPointsResult max = store.buyPoints(RUN_1, ACC_1, WORLD_1, 200, 1_000, 1_000, NOW + 4);
        assertTrue(max.bought());
        assertEquals(30, max.state().lv());
        assertEquals(0, max.state().exp());
        assertFalse(store.buyPoints(RUN_1, ACC_1, WORLD_1, 100, 1_000, 1_000, NOW + 5).bought());
    }

    @Test
    public void lockOrCreateUsesOnDuplicateKeyUpdateAndNotInsertIgnore() throws Exception {
        store.update(RUN_1, ACC_1, WORLD_1, s -> s.toBuilder().lv(1).build(), NOW);
        store.update(RUN_1, ACC_1, WORLD_1, s -> s.toBuilder().lv(2).build(), NOW + 1);

        assertTrue(db.sawOnDuplicateKeyUpdate);
        assertTrue(db.sawForUpdate);
        assertTrue(db.executedSql.stream().anyMatch(s -> s.contains("ON DUPLICATE KEY UPDATE")));
        assertTrue(db.executedSql.stream().noneMatch(s -> s.contains("INSERT IGNORE")));
    }

    @Test
    public void ensureReadsWithoutLockWhenPresentAndLocksWhenAbsent() throws Exception {
        State created = store.ensure(RUN_1, ACC_1, WORLD_1, NOW);
        assertEquals(NOW, created.updatedAtMs());
        assertTrue(db.executedSql.stream().anyMatch(s -> s.contains("ON DUPLICATE KEY UPDATE")));
        assertTrue(db.executedSql.stream().anyMatch(s -> s.endsWith(" FOR UPDATE")));

        db.executedSql.clear();
        State existing = store.ensure(RUN_1, ACC_1, WORLD_1, NOW + 500);
        assertEquals(created, existing);
        assertEquals(1, db.executedSql.size());
        assertTrue(db.executedSql.get(0).startsWith("SELECT "));
        assertFalse(db.executedSql.get(0).endsWith(" FOR UPDATE"));
    }

    @Test
    public void buyPointsOverloadComputesAllowanceFromLockedStateAndPreventsIntOverflow() throws Exception {
        store.update(RUN_1, ACC_1, WORLD_1, s -> s.toBuilder().priorEarned(400).totalBought(100).build(), NOW);

        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<BuyPointsResult>> futures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                futures.add(pool.submit(() -> {
                    go.await();
                    return store.buyPoints(RUN_1, ACC_1, WORLD_1, 300, 1_000,
                            s -> Math.max(0, 1_000 - s.priorEarned() - s.totalBought()), NOW + 1);
                }));
            }
            go.countDown();
            int wins = 0;
            for (Future<BuyPointsResult> f : futures) {
                if (f.get(10, TimeUnit.SECONDS).bought()) {
                    wins++;
                }
            }
            assertEquals(1, wins);
        } finally {
            pool.shutdownNow();
        }
        State afterConcurrent = store.load(RUN_1, ACC_1, WORLD_1).orElseThrow();
        assertEquals(400, afterConcurrent.totalBought());
        assertEquals(3, afterConcurrent.lv());

        store.update(RUN_2, ACC_1, WORLD_1, s -> s.toBuilder().lv(0).exp(Integer.MAX_VALUE - 50).build(), NOW + 2);
        BuyPointsResult highExp = store.buyPoints(RUN_2, ACC_1, WORLD_1, 100, 1_000, 1_000, NOW + 3);
        assertTrue(highExp.bought());
        assertEquals(30, highExp.state().lv());
        assertEquals(0, highExp.state().exp());

        store.update(RUN_2, ACC_2, WORLD_1, s -> s.toBuilder().totalBought(Integer.MAX_VALUE - 50).build(), NOW + 4);
        assertThrows(ArithmeticException.class,
                () -> store.buyPoints(RUN_2, ACC_2, WORLD_1, 100, 1_000, 1_000, NOW + 5));
    }

    @Test
    public void inTransactionRollsBackAndClosesConnectionOnError() {
        AtomicBoolean rolledBack = new AtomicBoolean();
        AtomicBoolean closed = new AtomicBoolean();
        Connection failing = (Connection) Proxy.newProxyInstance(ChallengerPassStoreTest.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "setAutoCommit" -> null;
                    case "prepareStatement" -> throw new AssertionError("boom");
                    case "rollback" -> {
                        rolledBack.set(true);
                        yield null;
                    }
                    case "close" -> {
                        closed.set(true);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        ChallengerPassStore failingStore = new ChallengerPassStore(() -> failing);
        AssertionError err = assertThrows(AssertionError.class,
                () -> failingStore.ensure(RUN_1, ACC_1, WORLD_1, NOW));
        assertEquals("boom", err.getMessage());
        assertTrue(rolledBack.get());
        assertTrue(closed.get());
    }

    private static Connection callerTransaction(Connection con) {
        return (Connection) Proxy.newProxyInstance(ChallengerPassStoreTest.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "commit", "rollback", "setAutoCommit", "close" ->
                                throw new AssertionError("Caller owns transaction: " + method.getName());
                        default -> {
                        }
                    }
                    try {
                        return method.invoke(con, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    private record Key(long runId, int accountId, int worldId) {
    }

    /** Minimal transactional in-memory JDBC fake supporting ON DUPLICATE KEY UPDATE, SELECT ... FOR UPDATE, and UPDATE. */
    private static final class FakeDatabase {
        final Map<Key, State> committed = new ConcurrentHashMap<>();
        final Map<Key, ReentrantLock> rowLocks = new ConcurrentHashMap<>();
        final List<String> executedSql = new CopyOnWriteArrayList<>();
        volatile boolean sawForUpdate;
        volatile boolean sawOnDuplicateKeyUpdate;

        Connection open() {
            Map<Key, State> staged = new HashMap<>();
            Set<Key> heldLocks = new HashSet<>();
            boolean[] autoCommit = {true};

            Runnable releaseLocks = () -> {
                for (Key key : heldLocks) {
                    ReentrantLock lock = rowLocks.get(key);
                    if (lock != null && lock.isHeldByCurrentThread()) {
                        lock.unlock();
                    }
                }
                heldLocks.clear();
                staged.clear();
            };

            return (Connection) Proxy.newProxyInstance(ChallengerPassStoreTest.class.getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit" -> {
                            autoCommit[0] = (Boolean) args[0];
                            yield null;
                        }
                        case "getAutoCommit" -> autoCommit[0];
                        case "commit" -> {
                            committed.putAll(staged);
                            releaseLocks.run();
                            yield null;
                        }
                        case "rollback", "close" -> {
                            releaseLocks.run();
                            yield null;
                        }
                        case "prepareStatement" -> prepare((String) args[0], staged, heldLocks, autoCommit);
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement prepare(String sql, Map<Key, State> staged, Set<Key> heldLocks,
                                          boolean[] autoCommit) {
            Map<Integer, Object> params = new HashMap<>();
            String normalized = sql.trim().toUpperCase(Locale.ROOT);
            return (PreparedStatement) Proxy.newProxyInstance(ChallengerPassStoreTest.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "setInt", "setLong", "setString", "setBoolean" -> {
                            params.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "close" -> null;
                        case "executeUpdate" -> executeUpdate(normalized, params, staged, heldLocks, autoCommit[0]);
                        case "executeQuery" -> executeQuery(normalized, params, staged, heldLocks);
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private int executeUpdate(String sql, Map<Integer, Object> params, Map<Key, State> staged,
                                  Set<Key> heldLocks, boolean autoCommit) throws SQLException {
            executedSql.add(sql);
            if (sql.startsWith("INSERT IGNORE ")) {
                throw new SQLException("INSERT IGNORE must not be used: " + sql);
            }
            if (sql.startsWith("INSERT INTO " + ChallengerPassStore.TABLE.toUpperCase(Locale.ROOT))) {
                if (!sql.contains("ON DUPLICATE KEY UPDATE")) {
                    throw new SQLException("Expected ON DUPLICATE KEY UPDATE: " + sql);
                }
                sawOnDuplicateKeyUpdate = true;
                Key key = new Key(((Number) params.get(1)).longValue(), ((Number) params.get(2)).intValue(),
                        ((Number) params.get(3)).intValue());
                long nowMs = ((Number) params.get(4)).longValue();
                acquireLock(key, heldLocks);
                if (staged.containsKey(key) || committed.containsKey(key)) {
                    if (autoCommit) {
                        releaseOne(key, heldLocks);
                    }
                    return 0;
                }
                State row = State.empty(key.runId(), key.accountId(), key.worldId(), nowMs);
                if (autoCommit) {
                    committed.put(key, row);
                    releaseOne(key, heldLocks);
                } else {
                    staged.put(key, row);
                }
                return 1;
            }
            if (sql.startsWith("UPDATE " + ChallengerPassStore.TABLE.toUpperCase(Locale.ROOT))) {
                int n = params.size();
                Key key = new Key(((Number) params.get(n - 2)).longValue(), ((Number) params.get(n - 1)).intValue(),
                        ((Number) params.get(n)).intValue());
                acquireLock(key, heldLocks);
                State existing = staged.getOrDefault(key, committed.get(key));
                if (existing == null) {
                    return 0;
                }
                State next = new State(
                        key.runId(), key.accountId(), key.worldId(),
                        asInt(params.get(1)), asInt(params.get(2)), asInt(params.get(3)),
                        asInt(params.get(4)), asInt(params.get(5)),
                        (String) params.get(6), (String) params.get(7),
                        asInt(params.get(8)), asInt(params.get(9)), asInt(params.get(10)),
                        asInt(params.get(11)), asInt(params.get(12)), asInt(params.get(13)),
                        asInt(params.get(14)),
                        asBool(params.get(15)), asBool(params.get(16)),
                        asBool(params.get(17)), asBool(params.get(18)),
                        asLong(params.get(19)), asLong(params.get(20)), asLong(params.get(21)),
                        asLong(params.get(22)));
                if (autoCommit) {
                    committed.put(key, next);
                    releaseOne(key, heldLocks);
                } else {
                    staged.put(key, next);
                }
                return 1;
            }
            throw new SQLException("Unsupported SQL: " + sql);
        }

        private ResultSet executeQuery(String sql, Map<Integer, Object> params, Map<Key, State> staged,
                                       Set<Key> heldLocks) throws SQLException {
            executedSql.add(sql);
            if (!sql.startsWith("SELECT ")) {
                throw new SQLException("Unsupported query: " + sql);
            }
            Key key = new Key(((Number) params.get(1)).longValue(), ((Number) params.get(2)).intValue(),
                    ((Number) params.get(3)).intValue());
            if (sql.endsWith(" FOR UPDATE")) {
                sawForUpdate = true;
                acquireLock(key, heldLocks);
            }
            State row = staged.getOrDefault(key, committed.get(key));
            boolean[] moved = {false};
            return (ResultSet) Proxy.newProxyInstance(ChallengerPassStoreTest.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> {
                            if (!moved[0] && row != null) {
                                moved[0] = true;
                                yield true;
                            }
                            yield false;
                        }
                        case "close" -> null;
                        case "getInt" -> columnInt(row, (Integer) args[0]);
                        case "getLong" -> columnLong(row, (Integer) args[0]);
                        case "getString" -> columnString(row, (Integer) args[0]);
                        case "getBoolean" -> columnBool(row, (Integer) args[0]);
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private void acquireLock(Key key, Set<Key> heldLocks) {
            if (heldLocks.add(key)) {
                rowLocks.computeIfAbsent(key, k -> new ReentrantLock()).lock();
            }
        }

        private void releaseOne(Key key, Set<Key> heldLocks) {
            if (heldLocks.remove(key)) {
                ReentrantLock lock = rowLocks.get(key);
                if (lock != null && lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        }

        private static int asInt(Object o) {
            return ((Number) o).intValue();
        }

        private static long asLong(Object o) {
            return ((Number) o).longValue();
        }

        private static boolean asBool(Object o) {
            return (Boolean) o;
        }

        private static int columnInt(State s, int col) {
            return switch (col) {
                case 2 -> s.accountId();
                case 3 -> s.worldId();
                case 4 -> s.lv();
                case 5 -> s.exp();
                case 6 -> s.thisWeekExp();
                case 7 -> s.priorEarned();
                case 8 -> s.totalBought();
                case 11 -> s.da();
                case 12 -> s.ed();
                case 13 -> s.mp();
                case 14 -> s.wb();
                case 15 -> s.m0();
                case 16 -> s.bp();
                case 17 -> s.missionsMask();
                default -> throw new IllegalArgumentException("Unexpected int col " + col);
            };
        }

        private static long columnLong(State s, int col) {
            return switch (col) {
                case 1 -> s.runId();
                case 22 -> s.normalClaimedMask();
                case 23 -> s.expClaimedMask();
                case 24 -> s.premiumClaimedMask();
                case 25 -> s.updatedAtMs();
                default -> throw new IllegalArgumentException("Unexpected long col " + col);
            };
        }

        private static String columnString(State s, int col) {
            return switch (col) {
                case 9 -> s.resetDate();
                case 10 -> s.lastLoginDate();
                default -> throw new IllegalArgumentException("Unexpected string col " + col);
            };
        }

        private static boolean columnBool(State s, int col) {
            return switch (col) {
                case 18 -> s.expPurchased();
                case 19 -> s.expActive();
                case 20 -> s.premiumPurchased();
                case 21 -> s.premiumActive();
                default -> throw new IllegalArgumentException("Unexpected boolean col " + col);
            };
        }
    }
}
