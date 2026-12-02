package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.BurningExpressStore.AttendResult;
import net.swordie.ms.client.character.events.BurningExpressStore.BuyPassResult;
import net.swordie.ms.client.character.events.BurningExpressStore.CatchupResult;
import net.swordie.ms.client.character.events.BurningExpressStore.ClaimResult;
import net.swordie.ms.client.character.events.BurningExpressStore.ExpressTrack;
import net.swordie.ms.client.character.events.BurningExpressStore.State;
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
 * Unit and JDBC-contract tests for {@link BurningExpressStore} and {@code V386_Burning_Express_Runs.sql}
 * running without an external database.
 */
public class BurningExpressStoreTest {

    private static final long RUN_1 = 501L;
    private static final long RUN_2 = 502L;
    private static final int ACC_1 = 2_001;
    private static final int ACC_2 = 2_002;
    private static final int WORLD_1 = 1;
    private static final int WORLD_2 = 45;
    private static final long NOW = 1_795_000_000_000L;
    private static final String TODAY = "2026-11-30";
    private static final String YESTERDAY = "2026-11-29";
    private static final String TOMORROW = "2026-12-01";

    private FakeDatabase db;
    private BurningExpressStore store;

    @Before
    public void setUp() {
        db = new FakeDatabase();
        store = new BurningExpressStore(db::open);
    }

    @Test
    public void migrationFileDefinesExpectedTableColumnsAndPrimaryKey() throws Exception {
        Path migration = Path.of("sql", "migration", BurningExpressStore.MIGRATION);
        assertTrue("Migration file should exist", Files.isRegularFile(migration));
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS " + BurningExpressStore.TABLE));
        for (String column : List.of(
                "run_id BIGINT NOT NULL",
                "account_id INT NOT NULL",
                "world_id INT NOT NULL",
                "day INT NOT NULL DEFAULT 0",
                "complete_date VARCHAR(16) NOT NULL DEFAULT ''",
                "kills_date VARCHAR(16) NOT NULL DEFAULT ''",
                "kills INT NOT NULL DEFAULT 0",
                "pass_bought TINYINT(1) NOT NULL DEFAULT 0",
                "general_claimed_mask INT NOT NULL DEFAULT 0",
                "special_claimed_mask INT NOT NULL DEFAULT 0",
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
                .withClaimed(ExpressTrack.GENERAL, 1)
                .withClaimed(ExpressTrack.GENERAL, 21)
                .withClaimed(ExpressTrack.SPECIAL, 5);

        assertTrue(s.isClaimed(ExpressTrack.GENERAL, 1));
        assertTrue(s.isClaimed(ExpressTrack.GENERAL, 21));
        assertFalse(s.isClaimed(ExpressTrack.GENERAL, 2));
        assertFalse(s.isClaimed(ExpressTrack.GENERAL, 0));
        assertFalse(s.isClaimed(ExpressTrack.GENERAL, 22));
        assertTrue(s.isClaimed(ExpressTrack.SPECIAL, 5));
        assertFalse(s.isClaimed(ExpressTrack.SPECIAL, 1));
        assertThrows(NullPointerException.class, () -> s.withClaimed(null, 1));
    }

    @Test
    public void lockOrCreateUsesOnDuplicateKeyUpdateAndNotInsertIgnore() throws Exception {
        store.addKill(RUN_1, ACC_1, WORLD_1, TODAY, 10, 1000, 21, NOW);
        store.addKill(RUN_1, ACC_1, WORLD_1, TODAY, 15, 1000, 21, NOW + 1);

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
    public void addKillCapsResetsOnNewDayAndIgnoresCompletedOrMaxDay() throws Exception {
        State s1 = store.addKill(RUN_1, ACC_1, WORLD_1, TODAY, 600, 1000, 21, NOW);
        assertEquals(TODAY, s1.killsDate());
        assertEquals(600, s1.kills());

        State s2 = store.addKill(RUN_1, ACC_1, WORLD_1, TODAY, 700, 1000, 21, NOW + 1);
        assertEquals(1000, s2.kills());

        // Stale kill from yesterday ignored
        State stale = store.addKill(RUN_1, ACC_1, WORLD_1, YESTERDAY, TODAY, 50, 1000, 21, NOW + 2);
        assertEquals(1000, stale.kills());
        assertEquals(TODAY, stale.killsDate());

        // New day resets kills before adding
        State nextDay = store.addKill(RUN_1, ACC_1, WORLD_1, TOMORROW, 25, 1000, 21, NOW + 3);
        assertEquals(TOMORROW, nextDay.killsDate());
        assertEquals(25, nextDay.kills());

        // Reset day clears daily state
        State reset = store.resetDay(RUN_1, ACC_1, WORLD_1, NOW + 4);
        assertEquals("", reset.completeDate());
        assertEquals("", reset.killsDate());
        assertEquals(0, reset.kills());
    }

    @Test
    public void concurrentAttendBuyPassCatchupAndClaimSlotAllowOnlyValidWinners() throws Exception {
        store.addKill(RUN_1, ACC_1, WORLD_1, TODAY, 1000, 1000, 21, NOW);

        CountDownLatch attendGo = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<AttendResult>> attendFutures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                attendFutures.add(pool.submit(() -> {
                    attendGo.await();
                    return store.attend(RUN_1, ACC_1, WORLD_1, TODAY, 1000, 21, NOW + 5);
                }));
            }
            attendGo.countDown();
            int attendWins = 0;
            for (Future<AttendResult> f : attendFutures) {
                if (f.get(10, TimeUnit.SECONDS).attended()) {
                    attendWins++;
                }
            }
            assertEquals(1, attendWins);

            CountDownLatch buyGo = new CountDownLatch(1);
            List<Future<BuyPassResult>> buyFutures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                buyFutures.add(pool.submit(() -> {
                    buyGo.await();
                    return store.buyPass(RUN_1, ACC_1, WORLD_1, NOW + 10);
                }));
            }
            buyGo.countDown();
            int buyWins = 0;
            for (Future<BuyPassResult> f : buyFutures) {
                if (f.get(10, TimeUnit.SECONDS).bought()) {
                    buyWins++;
                }
            }
            assertEquals(1, buyWins);

            // Catchup allowed up to day 3 (maxAllowedDay=3, current day=1 -> 2 catchups succeed)
            CountDownLatch catchupGo = new CountDownLatch(1);
            List<Future<CatchupResult>> catchupFutures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                catchupFutures.add(pool.submit(() -> {
                    catchupGo.await();
                    return store.catchupPass(RUN_1, ACC_1, WORLD_1, 3, 21, NOW + 15);
                }));
            }
            catchupGo.countDown();
            int catchupWins = 0;
            for (Future<CatchupResult> f : catchupFutures) {
                if (f.get(10, TimeUnit.SECONDS).caughtUp()) {
                    catchupWins++;
                }
            }
            assertEquals(2, catchupWins);
            assertEquals(3, store.load(RUN_1, ACC_1, WORLD_1).orElseThrow().day());

            CountDownLatch claimGo = new CountDownLatch(1);
            List<Future<ClaimResult>> claimFutures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                claimFutures.add(pool.submit(() -> {
                    claimGo.await();
                    return store.claimSlot(RUN_1, ACC_1, WORLD_1, ExpressTrack.SPECIAL, 3, NOW + 20);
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
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void isolationAcrossRunsAccountsAndWorlds() throws Exception {
        store.addKill(RUN_1, ACC_1, WORLD_1, TODAY, 10, 1000, 21, NOW);
        store.addKill(RUN_1, ACC_1, WORLD_2, TODAY, 20, 1000, 21, NOW);
        store.addKill(RUN_1, ACC_2, WORLD_1, TODAY, 30, 1000, 21, NOW);
        store.addKill(RUN_2, ACC_1, WORLD_1, TODAY, 40, 1000, 21, NOW);

        assertEquals(10, store.load(RUN_1, ACC_1, WORLD_1).orElseThrow().kills());
        assertEquals(20, store.load(RUN_1, ACC_1, WORLD_2).orElseThrow().kills());
        assertEquals(30, store.load(RUN_1, ACC_2, WORLD_1).orElseThrow().kills());
        assertEquals(40, store.load(RUN_2, ACC_1, WORLD_1).orElseThrow().kills());
    }

    @Test
    public void inTransactionRollsBackAndClosesConnectionOnError() {
        AtomicBoolean rolledBack = new AtomicBoolean();
        AtomicBoolean closed = new AtomicBoolean();
        Connection failing = (Connection) Proxy.newProxyInstance(BurningExpressStoreTest.class.getClassLoader(),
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
        BurningExpressStore failingStore = new BurningExpressStore(() -> failing);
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

            return (Connection) Proxy.newProxyInstance(BurningExpressStoreTest.class.getClassLoader(),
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
            return (PreparedStatement) Proxy.newProxyInstance(BurningExpressStoreTest.class.getClassLoader(),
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
            if (sql.startsWith("INSERT INTO " + BurningExpressStore.TABLE.toUpperCase(Locale.ROOT))) {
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
            if (sql.startsWith("UPDATE " + BurningExpressStore.TABLE.toUpperCase(Locale.ROOT))) {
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
                        asInt(params.get(1)),
                        (String) params.get(2),
                        (String) params.get(3),
                        asInt(params.get(4)),
                        asBool(params.get(5)),
                        asInt(params.get(6)),
                        asInt(params.get(7)),
                        asLong(params.get(8)));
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
            return (ResultSet) Proxy.newProxyInstance(BurningExpressStoreTest.class.getClassLoader(),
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
                case 4 -> s.day();
                case 7 -> s.kills();
                case 9 -> s.generalClaimedMask();
                case 10 -> s.specialClaimedMask();
                default -> throw new IllegalArgumentException("Unexpected int col " + col);
            };
        }

        private static long columnLong(State s, int col) {
            return switch (col) {
                case 1 -> s.runId();
                case 11 -> s.updatedAtMs();
                default -> throw new IllegalArgumentException("Unexpected long col " + col);
            };
        }

        private static String columnString(State s, int col) {
            return switch (col) {
                case 5 -> s.completeDate();
                case 6 -> s.killsDate();
                default -> throw new IllegalArgumentException("Unexpected string col " + col);
            };
        }

        private static boolean columnBool(State s, int col) {
            return switch (col) {
                case 8 -> s.passBought();
                default -> throw new IllegalArgumentException("Unexpected boolean col " + col);
            };
        }
    }
}
