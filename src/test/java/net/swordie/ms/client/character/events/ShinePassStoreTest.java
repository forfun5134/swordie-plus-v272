package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.ShinePassStore.ActivateResult;
import net.swordie.ms.client.character.events.ShinePassStore.ClaimResult;
import net.swordie.ms.client.character.events.ShinePassStore.SlotTrack;
import net.swordie.ms.client.character.events.ShinePassStore.State;
import net.swordie.ms.client.character.events.ShinePassStore.TimeResult;
import org.junit.Before;
import org.junit.Test;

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
 * Unit and JDBC-contract tests for {@link ShinePassStore} and {@code V387_Shine_Pass_Runs.sql}
 * running without an external database.
 */
public class ShinePassStoreTest {

    private static final long RUN_1 = 601L;
    private static final long RUN_2 = 602L;
    private static final int ACC_1 = 3_001;
    private static final int ACC_2 = 3_002;
    private static final int WORLD_1 = 1;
    private static final int WORLD_2 = 45;
    private static final int LEVEL_100 = 100;
    private static final int LEVEL_200 = 200;
    private static final int LEVEL_150 = 150;
    private static final int DAILY_CAP_SEC = 18_000;
    private static final int CHUNK_10K = 10_000;
    private static final int CHUNK_12K = 12_000;
    private static final int EXPECTED_REMAINING_8K = 8_000;
    private static final int CHUNK_500 = 500;
    private static final long NOW = 1_796_000_000_000L;
    private static final String TODAY = "2026-12-01";
    private static final String YESTERDAY = "2026-11-30";
    private static final String TOMORROW = "2026-12-02";

    private FakeDatabase db;
    private ShinePassStore store;

    @Before
    public void setUp() {
        db = new FakeDatabase();
        store = new ShinePassStore(db::open);
    }

    @Test
    public void migrationFileDefinesExpectedTableColumnsAndPrimaryKey() throws Exception {
        Path migration = Path.of("sql", "migration", ShinePassStore.MIGRATION);
        assertTrue("Migration file should exist", Files.isRegularFile(migration));
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS " + ShinePassStore.TABLE));
        for (String column : List.of(
                "run_id BIGINT NOT NULL",
                "account_id INT NOT NULL",
                "world_id INT NOT NULL",
                "started TINYINT(1) NOT NULL DEFAULT 0",
                "max_level INT NOT NULL DEFAULT 0",
                "premium_active TINYINT(1) NOT NULL DEFAULT 0",
                "fashion_active TINYINT(1) NOT NULL DEFAULT 0",
                "fashion_bought_date VARCHAR(16) NOT NULL DEFAULT ''",
                "normal_claimed_mask INT NOT NULL DEFAULT 0",
                "premium_claimed_mask INT NOT NULL DEFAULT 0",
                "complete_claimed_mask INT NOT NULL DEFAULT 0",
                "fashion_claimed_mask INT NOT NULL DEFAULT 0",
                "time_claimed_mask INT NOT NULL DEFAULT 0",
                "accumulated_sec BIGINT NOT NULL DEFAULT 0",
                "today_date VARCHAR(16) NOT NULL DEFAULT ''",
                "today_sec INT NOT NULL DEFAULT 0",
                "updated_at_ms BIGINT NOT NULL DEFAULT 0",
                "PRIMARY KEY (run_id, account_id, world_id)",
                "InnoDB",
                "utf8mb4")) {
            assertTrue("Missing DDL column: " + column, sql.contains(column));
        }
    }

    @Test
    public void stateHelpersCheckBoundsAndMasksAcrossAllFiveTracks() {
        State s = State.empty(RUN_1, ACC_1, WORLD_1, NOW)
                .withClaimed(SlotTrack.NORMAL, 0)
                .withClaimed(SlotTrack.NORMAL, 14)
                .withClaimed(SlotTrack.PREMIUM, 15)
                .withClaimed(SlotTrack.PREMIUM, 29)
                .withClaimed(SlotTrack.COMPLETE, 30)
                .withClaimed(SlotTrack.COMPLETE, 38)
                .withClaimed(SlotTrack.FASHION, 39)
                .withClaimed(SlotTrack.FASHION, 52)
                .withClaimed(SlotTrack.TIME, 0)
                .withClaimed(SlotTrack.TIME, 3);

        assertTrue(s.isClaimed(SlotTrack.NORMAL, 0));
        assertTrue(s.isClaimed(SlotTrack.NORMAL, 14));
        assertFalse(s.isClaimed(SlotTrack.NORMAL, 1));
        assertFalse(s.isClaimed(SlotTrack.NORMAL, 15));

        assertTrue(s.isClaimed(SlotTrack.PREMIUM, 15));
        assertTrue(s.isClaimed(SlotTrack.PREMIUM, 29));
        assertFalse(s.isClaimed(SlotTrack.PREMIUM, 14));
        assertFalse(s.isClaimed(SlotTrack.PREMIUM, 30));

        assertTrue(s.isClaimed(SlotTrack.COMPLETE, 30));
        assertTrue(s.isClaimed(SlotTrack.COMPLETE, 38));
        assertFalse(s.isClaimed(SlotTrack.COMPLETE, 29));
        assertFalse(s.isClaimed(SlotTrack.COMPLETE, 39));

        assertTrue(s.isClaimed(SlotTrack.FASHION, 39));
        assertTrue(s.isClaimed(SlotTrack.FASHION, 52));
        assertFalse(s.isClaimed(SlotTrack.FASHION, 38));
        assertFalse(s.isClaimed(SlotTrack.FASHION, 53));

        assertTrue(s.isClaimed(SlotTrack.TIME, 0));
        assertTrue(s.isClaimed(SlotTrack.TIME, 3));
        assertFalse(s.isClaimed(SlotTrack.TIME, 4));
        assertFalse(s.isClaimed(SlotTrack.TIME, -1));
        assertThrows(NullPointerException.class, () -> s.withClaimed(null, 0));
    }

    @Test
    public void lockOrCreateUsesOnDuplicateKeyUpdateAndNotInsertIgnore() throws Exception {
        store.initOrSync(RUN_1, ACC_1, WORLD_1, LEVEL_100, TODAY, NOW);
        store.addOnlineTime(RUN_1, ACC_1, WORLD_1, TODAY, CHUNK_500, DAILY_CAP_SEC, NOW + 1);

        assertTrue(db.sawOnDuplicateKeyUpdate);
        assertTrue(db.sawForUpdate);
        assertTrue(db.executedSql.stream().anyMatch(s -> s.contains("ON DUPLICATE KEY UPDATE")));
        assertTrue(db.executedSql.stream().noneMatch(s -> s.contains("INSERT IGNORE")));
    }

    @Test
    public void ensureReadsWithoutLockWhenPresentAndLocksWhenAbsent() throws Exception {
        State created = store.ensure(RUN_1, ACC_1, WORLD_1, NOW);
        assertEquals(NOW, created.updatedAtMs());
        assertFalse(created.started());
        assertTrue(db.executedSql.stream().anyMatch(s -> s.contains("ON DUPLICATE KEY UPDATE")));
        assertTrue(db.executedSql.stream().anyMatch(s -> s.endsWith(" FOR UPDATE")));

        db.executedSql.clear();
        State existing = store.ensure(RUN_1, ACC_1, WORLD_1, NOW + CHUNK_500);
        assertEquals(created, existing);
        assertEquals(1, db.executedSql.size());
        assertTrue(db.executedSql.get(0).startsWith("SELECT "));
        assertFalse(db.executedSql.get(0).endsWith(" FOR UPDATE"));
    }

    @Test
    public void initOrSyncRaisesMaxLevelAndNeverRegressesOrUnstarts() throws Exception {
        State s1 = store.initOrSync(RUN_1, ACC_1, WORLD_1, LEVEL_200, TODAY, NOW);
        assertTrue(s1.started());
        assertEquals(LEVEL_200, s1.maxLevel());
        assertEquals(TODAY, s1.todayDate());

        State s2 = store.initOrSync(RUN_1, ACC_1, WORLD_1, LEVEL_150, TODAY, NOW + 1);
        assertEquals(s1, s2);
        assertEquals(LEVEL_200, s2.maxLevel());

        State rolled = store.initOrSync(RUN_1, ACC_1, WORLD_1, LEVEL_200 + 10, TOMORROW, NOW + 2);
        assertEquals(LEVEL_200 + 10, rolled.maxLevel());
        assertEquals(TOMORROW, rolled.todayDate());
        assertEquals(0, rolled.todaySec());
    }

    @Test
    public void addOnlineTimeClampsDailyCapRollsOverNewDayAndIgnoresStaleDate() throws Exception {
        TimeResult r1 = store.addOnlineTime(RUN_1, ACC_1, WORLD_1, TODAY, CHUNK_10K, DAILY_CAP_SEC, NOW);
        assertEquals(CHUNK_10K, r1.addedSec());
        assertEquals(CHUNK_10K, r1.state().todaySec());
        assertEquals(CHUNK_10K, r1.state().accumulatedSec());
        assertEquals(TODAY, r1.state().todayDate());

        TimeResult r2 = store.addOnlineTime(RUN_1, ACC_1, WORLD_1, TODAY, CHUNK_12K, DAILY_CAP_SEC, NOW + 1);
        assertEquals(EXPECTED_REMAINING_8K, r2.addedSec());
        assertEquals(DAILY_CAP_SEC, r2.state().todaySec());
        assertEquals(DAILY_CAP_SEC, r2.state().accumulatedSec());

        TimeResult stale = store.addOnlineTime(RUN_1, ACC_1, WORLD_1, YESTERDAY, TODAY, CHUNK_500, DAILY_CAP_SEC,
                NOW + 2);
        assertEquals(0, stale.addedSec());
        assertEquals(DAILY_CAP_SEC, stale.state().accumulatedSec());
        assertEquals(TODAY, stale.state().todayDate());

        TimeResult nextDay = store.addOnlineTime(RUN_1, ACC_1, WORLD_1, TOMORROW, CHUNK_500, DAILY_CAP_SEC, NOW + 3);
        assertEquals(CHUNK_500, nextDay.addedSec());
        assertEquals(CHUNK_500, nextDay.state().todaySec());
        assertEquals(DAILY_CAP_SEC + CHUNK_500, nextDay.state().accumulatedSec());
        assertEquals(TOMORROW, nextDay.state().todayDate());

        TimeResult carryOver = store.addOnlineTime(RUN_1, ACC_1, WORLD_1, TOMORROW, "2026-12-03", CHUNK_500,
                DAILY_CAP_SEC, NOW + 4);
        assertEquals(CHUNK_500, carryOver.addedSec());
        assertEquals("2026-12-03", carryOver.state().todayDate());
        assertEquals(0, carryOver.state().todaySec());
        assertEquals(DAILY_CAP_SEC + CHUNK_500 + CHUNK_500, carryOver.state().accumulatedSec());
    }

    @Test
    public void activatePassesClaimGatesAndConcurrentSingleWinnerWorkAtomically() throws Exception {
        store.initOrSync(RUN_1, ACC_1, WORLD_1, LEVEL_200, TODAY, NOW);

        assertFalse(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.PREMIUM, 15, NOW + 1).claimed());
        assertFalse(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.FASHION, 39, NOW + 1).claimed());
        assertFalse(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.TIME, 0, NOW + 1).claimed());
        assertFalse(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.NORMAL, 99, NOW + 1).claimed());
        assertTrue(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.NORMAL, 0, NOW + 1).claimed());
        assertTrue(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.COMPLETE, 30, NOW + 2).claimed());

        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch premGo = new CountDownLatch(1);
            List<Future<ActivateResult>> premFutures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                premFutures.add(pool.submit(() -> {
                    premGo.await();
                    return store.activatePremium(RUN_1, ACC_1, WORLD_1, NOW + 5);
                }));
            }
            premGo.countDown();
            int premWins = 0;
            for (Future<ActivateResult> f : premFutures) {
                if (f.get(10, TimeUnit.SECONDS).activated()) {
                    premWins++;
                }
            }
            assertEquals(1, premWins);
            assertTrue(store.load(RUN_1, ACC_1, WORLD_1).orElseThrow().premiumActive());

            CountDownLatch fashGo = new CountDownLatch(1);
            List<Future<ActivateResult>> fashFutures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                fashFutures.add(pool.submit(() -> {
                    fashGo.await();
                    return store.activateFashion(RUN_1, ACC_1, WORLD_1, TODAY, NOW + 6);
                }));
            }
            fashGo.countDown();
            int fashWins = 0;
            for (Future<ActivateResult> f : fashFutures) {
                if (f.get(10, TimeUnit.SECONDS).activated()) {
                    fashWins++;
                }
            }
            assertEquals(1, fashWins);
            State afterFash = store.load(RUN_1, ACC_1, WORLD_1).orElseThrow();
            assertTrue(afterFash.fashionActive());
            assertEquals(TODAY, afterFash.fashionBoughtDate());

            CountDownLatch claimGo = new CountDownLatch(1);
            List<Future<ClaimResult>> claimFutures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                claimFutures.add(pool.submit(() -> {
                    claimGo.await();
                    return store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.FASHION, 39, NOW + 10);
                }));
            }
            claimGo.countDown();
            int claimWins = 0;
            for (Future<ClaimResult> f : claimFutures) {
                if (f.get(10, TimeUnit.SECONDS).claimed()) {
                    claimWins++;
                }
            }
            assertEquals(1, claimWins);
            assertTrue(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.PREMIUM, 15, NOW + 11).claimed());
            assertTrue(store.claimSlot(RUN_1, ACC_1, WORLD_1, SlotTrack.TIME, 2, NOW + 12).claimed());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void isolationAcrossRunsAccountsAndWorlds() throws Exception {
        store.addOnlineTime(RUN_1, ACC_1, WORLD_1, TODAY, 100, DAILY_CAP_SEC, NOW);
        store.addOnlineTime(RUN_1, ACC_1, WORLD_2, TODAY, 200, DAILY_CAP_SEC, NOW);
        store.addOnlineTime(RUN_1, ACC_2, WORLD_1, TODAY, 300, DAILY_CAP_SEC, NOW);
        store.addOnlineTime(RUN_2, ACC_1, WORLD_1, TODAY, 400, DAILY_CAP_SEC, NOW);

        assertEquals(100, store.load(RUN_1, ACC_1, WORLD_1).orElseThrow().accumulatedSec());
        assertEquals(200, store.load(RUN_1, ACC_1, WORLD_2).orElseThrow().accumulatedSec());
        assertEquals(300, store.load(RUN_1, ACC_2, WORLD_1).orElseThrow().accumulatedSec());
        assertEquals(400, store.load(RUN_2, ACC_1, WORLD_1).orElseThrow().accumulatedSec());
    }

    @Test
    public void inTransactionRollsBackAndClosesConnectionOnError() {
        AtomicBoolean rolledBack = new AtomicBoolean();
        AtomicBoolean closed = new AtomicBoolean();
        Connection failing = (Connection) Proxy.newProxyInstance(ShinePassStoreTest.class.getClassLoader(),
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
        ShinePassStore failingStore = new ShinePassStore(() -> failing);
        AssertionError err = assertThrows(AssertionError.class,
                () -> failingStore.ensure(RUN_1, ACC_1, WORLD_1, NOW));
        assertEquals("boom", err.getMessage());
        assertTrue(rolledBack.get());
        assertTrue(closed.get());
    }

    private record Key(long runId, int accountId, int worldId) {
    }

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

            return (Connection) Proxy.newProxyInstance(ShinePassStoreTest.class.getClassLoader(),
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
            return (PreparedStatement) Proxy.newProxyInstance(ShinePassStoreTest.class.getClassLoader(),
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
            if (sql.startsWith("INSERT INTO " + ShinePassStore.TABLE.toUpperCase(Locale.ROOT))) {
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
            if (sql.startsWith("UPDATE " + ShinePassStore.TABLE.toUpperCase(Locale.ROOT))) {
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
                        asBool(params.get(1)),
                        asInt(params.get(2)),
                        asBool(params.get(3)),
                        asBool(params.get(4)),
                        (String) params.get(5),
                        asInt(params.get(6)),
                        asInt(params.get(7)),
                        asInt(params.get(8)),
                        asInt(params.get(9)),
                        asInt(params.get(10)),
                        asLong(params.get(11)),
                        (String) params.get(12),
                        asInt(params.get(13)),
                        asLong(params.get(14)));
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
            return (ResultSet) Proxy.newProxyInstance(ShinePassStoreTest.class.getClassLoader(),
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
                case 5 -> s.maxLevel();
                case 9 -> s.normalClaimedMask();
                case 10 -> s.premiumClaimedMask();
                case 11 -> s.completeClaimedMask();
                case 12 -> s.fashionClaimedMask();
                case 13 -> s.timeClaimedMask();
                case 16 -> s.todaySec();
                default -> throw new IllegalArgumentException("Unexpected int col " + col);
            };
        }

        private static long columnLong(State s, int col) {
            return switch (col) {
                case 1 -> s.runId();
                case 14 -> s.accumulatedSec();
                case 17 -> s.updatedAtMs();
                default -> throw new IllegalArgumentException("Unexpected long col " + col);
            };
        }

        private static String columnString(State s, int col) {
            return switch (col) {
                case 8 -> s.fashionBoughtDate();
                case 15 -> s.todayDate();
                default -> throw new IllegalArgumentException("Unexpected string col " + col);
            };
        }

        private static boolean columnBool(State s, int col) {
            return switch (col) {
                case 4 -> s.started();
                case 6 -> s.premiumActive();
                case 7 -> s.fashionActive();
                default -> throw new IllegalArgumentException("Unexpected boolean col " + col);
            };
        }
    }
}
