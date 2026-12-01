package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.orm.connection.HikariCPDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Transactional per-(run_id, account_id, world_id) storage for Shine Pass state, pass activations, online time,
 * and reward claims ({@code V361_Shine_Pass_Runs.sql}). Static {@link Connection} methods run on the caller's
 * transaction and never commit, roll back, or close it.
 */
public class ShinePassStore {

    public static final String MIGRATION = "V361_Shine_Pass_Runs.sql";
    public static final String TABLE = "burning_event_shine_pass";
    public static final int MIN_CHAR_LEVEL = 1;

    private static final String COLUMNS = "run_id, account_id, world_id, started, max_level, premium_active, "
            + "fashion_active, fashion_bought_date, normal_claimed_mask, premium_claimed_mask, "
            + "complete_claimed_mask, fashion_claimed_mask, time_claimed_mask, accumulated_sec, today_date, "
            + "today_sec, updated_at_ms";
    private static final String SELECT_SQL = "SELECT " + COLUMNS + " FROM " + TABLE
            + " WHERE run_id = ? AND account_id = ? AND world_id = ?";
    private static final String SELECT_LOCK_SQL = SELECT_SQL + " FOR UPDATE";
    private static final String LOCK_OR_CREATE_SQL = "INSERT INTO " + TABLE
            + " (run_id, account_id, world_id, updated_at_ms) VALUES (?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE run_id = run_id";
    private static final String UPDATE_SQL = "UPDATE " + TABLE + " SET started = ?, max_level = ?, "
            + "premium_active = ?, fashion_active = ?, fashion_bought_date = ?, normal_claimed_mask = ?, "
            + "premium_claimed_mask = ?, complete_claimed_mask = ?, fashion_claimed_mask = ?, "
            + "time_claimed_mask = ?, accumulated_sec = ?, today_date = ?, today_sec = ?, updated_at_ms = ? "
            + "WHERE run_id = ? AND account_id = ? AND world_id = ?";

    /** The five Shine Pass reward tracks and their inclusive client slot ranges. */
    public enum SlotTrack {
        NORMAL(0, 14),
        PREMIUM(15, 29),
        COMPLETE(30, 38),
        FASHION(39, 52),
        TIME(0, 3);

        private final int minSlot;
        private final int maxSlot;

        SlotTrack(int minSlot, int maxSlot) {
            this.minSlot = minSlot;
            this.maxSlot = maxSlot;
        }

        public int minSlot() {
            return minSlot;
        }

        public int maxSlot() {
            return maxSlot;
        }

        public int count() {
            return maxSlot - minSlot + 1;
        }

        public boolean contains(int slot) {
            return slot >= minSlot && slot <= maxSlot;
        }

        int bitMask(int slot) {
            return 1 << (slot - minSlot);
        }
    }

    /** Immutable snapshot of a row in {@code burning_event_shine_pass}. */
    public record State(
            long runId,
            int accountId,
            int worldId,
            boolean started,
            int maxLevel,
            boolean premiumActive,
            boolean fashionActive,
            String fashionBoughtDate,
            int normalClaimedMask,
            int premiumClaimedMask,
            int completeClaimedMask,
            int fashionClaimedMask,
            int timeClaimedMask,
            long accumulatedSec,
            String todayDate,
            int todaySec,
            long updatedAtMs) {

        public State {
            fashionBoughtDate = fashionBoughtDate == null ? "" : fashionBoughtDate;
            todayDate = todayDate == null ? "" : todayDate;
        }

        public static State empty(long runId, int accountId, int worldId, long nowMs) {
            return new State(runId, accountId, worldId, false, 0, false, false, "", 0, 0, 0, 0, 0, 0L, "", 0, nowMs);
        }

        public boolean isTrackActive(SlotTrack track) {
            Objects.requireNonNull(track, "track");
            return switch (track) {
                case PREMIUM, TIME -> premiumActive;
                case FASHION -> fashionActive;
                case NORMAL, COMPLETE -> true;
            };
        }

        public boolean isClaimed(SlotTrack track, int slot) {
            if (track == null || !track.contains(slot)) {
                return false;
            }
            return (claimedMask(track) & track.bitMask(slot)) != 0;
        }

        public int claimedMask(SlotTrack track) {
            Objects.requireNonNull(track, "track");
            return switch (track) {
                case NORMAL -> normalClaimedMask;
                case PREMIUM -> premiumClaimedMask;
                case COMPLETE -> completeClaimedMask;
                case FASHION -> fashionClaimedMask;
                case TIME -> timeClaimedMask;
            };
        }

        public State withClaimedMask(SlotTrack track, int mask) {
            Objects.requireNonNull(track, "track");
            return switch (track) {
                case NORMAL -> toBuilder().normalClaimedMask(mask).build();
                case PREMIUM -> toBuilder().premiumClaimedMask(mask).build();
                case COMPLETE -> toBuilder().completeClaimedMask(mask).build();
                case FASHION -> toBuilder().fashionClaimedMask(mask).build();
                case TIME -> toBuilder().timeClaimedMask(mask).build();
            };
        }

        public State withClaimed(SlotTrack track, int slot) {
            Objects.requireNonNull(track, "track");
            if (!track.contains(slot)) {
                return this;
            }
            return withClaimedMask(track, claimedMask(track) | track.bitMask(slot));
        }

        public State withUpdatedAtMs(long nowMs) {
            return toBuilder().updatedAtMs(nowMs).build();
        }

        public Builder toBuilder() {
            return new Builder(this);
        }

        /** Mutable builder initialized from an existing {@link State}. */
        public static final class Builder {
            private final long runId;
            private final int accountId;
            private final int worldId;
            private boolean started;
            private int maxLevel;
            private boolean premiumActive;
            private boolean fashionActive;
            private String fashionBoughtDate;
            private int normalClaimedMask;
            private int premiumClaimedMask;
            private int completeClaimedMask;
            private int fashionClaimedMask;
            private int timeClaimedMask;
            private long accumulatedSec;
            private String todayDate;
            private int todaySec;
            private long updatedAtMs;

            private Builder(State s) {
                this.runId = s.runId;
                this.accountId = s.accountId;
                this.worldId = s.worldId;
                this.started = s.started;
                this.maxLevel = s.maxLevel;
                this.premiumActive = s.premiumActive;
                this.fashionActive = s.fashionActive;
                this.fashionBoughtDate = s.fashionBoughtDate;
                this.normalClaimedMask = s.normalClaimedMask;
                this.premiumClaimedMask = s.premiumClaimedMask;
                this.completeClaimedMask = s.completeClaimedMask;
                this.fashionClaimedMask = s.fashionClaimedMask;
                this.timeClaimedMask = s.timeClaimedMask;
                this.accumulatedSec = s.accumulatedSec;
                this.todayDate = s.todayDate;
                this.todaySec = s.todaySec;
                this.updatedAtMs = s.updatedAtMs;
            }

            public Builder started(boolean started) {
                this.started = started;
                return this;
            }

            public Builder maxLevel(int maxLevel) {
                this.maxLevel = maxLevel;
                return this;
            }

            public Builder premiumActive(boolean premiumActive) {
                this.premiumActive = premiumActive;
                return this;
            }

            public Builder fashionActive(boolean fashionActive) {
                this.fashionActive = fashionActive;
                return this;
            }

            public Builder fashionBoughtDate(String fashionBoughtDate) {
                this.fashionBoughtDate = fashionBoughtDate;
                return this;
            }

            public Builder normalClaimedMask(int normalClaimedMask) {
                this.normalClaimedMask = normalClaimedMask;
                return this;
            }

            public Builder premiumClaimedMask(int premiumClaimedMask) {
                this.premiumClaimedMask = premiumClaimedMask;
                return this;
            }

            public Builder completeClaimedMask(int completeClaimedMask) {
                this.completeClaimedMask = completeClaimedMask;
                return this;
            }

            public Builder fashionClaimedMask(int fashionClaimedMask) {
                this.fashionClaimedMask = fashionClaimedMask;
                return this;
            }

            public Builder timeClaimedMask(int timeClaimedMask) {
                this.timeClaimedMask = timeClaimedMask;
                return this;
            }

            public Builder accumulatedSec(long accumulatedSec) {
                this.accumulatedSec = accumulatedSec;
                return this;
            }

            public Builder todayDate(String todayDate) {
                this.todayDate = todayDate;
                return this;
            }

            public Builder todaySec(int todaySec) {
                this.todaySec = todaySec;
                return this;
            }

            public Builder updatedAtMs(long updatedAtMs) {
                this.updatedAtMs = updatedAtMs;
                return this;
            }

            public State build() {
                return new State(runId, accountId, worldId, started, maxLevel, premiumActive, fashionActive,
                        fashionBoughtDate, normalClaimedMask, premiumClaimedMask, completeClaimedMask,
                        fashionClaimedMask, timeClaimedMask, accumulatedSec, todayDate, todaySec, updatedAtMs);
            }
        }
    }

    public record ActivateResult(boolean activated, State state) {
    }

    public record ClaimResult(boolean claimed, State state) {
    }

    public record TimeResult(int addedSec, State state) {
    }

    private final EconomicTransaction.Connections connections;

    public ShinePassStore() {
        this(HikariCPDataSource::getConnection);
    }

    public ShinePassStore(EconomicTransaction.Connections connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    public Optional<State> load(long runId, int accountId, int worldId) throws SQLException {
        try (Connection con = connections.open()) {
            con.setAutoCommit(true);
            return load(con, runId, accountId, worldId);
        }
    }

    public State ensure(long runId, int accountId, int worldId, long nowMs) throws SQLException {
        return inTransaction(con -> ensure(con, runId, accountId, worldId, nowMs));
    }

    public State update(long runId, int accountId, int worldId, UnaryOperator<State> mutator, long nowMs)
            throws SQLException {
        Objects.requireNonNull(mutator, "mutator");
        return inTransaction(con -> update(con, runId, accountId, worldId, mutator, nowMs));
    }

    public State initOrSync(long runId, int accountId, int worldId, int charLevel, String todayUtc, long nowMs)
            throws SQLException {
        return inTransaction(con -> initOrSync(con, runId, accountId, worldId, charLevel, todayUtc, nowMs));
    }

    public State syncLevel(long runId, int accountId, int worldId, int charLevel, String todayUtc, long nowMs)
            throws SQLException {
        return inTransaction(con -> syncLevel(con, runId, accountId, worldId, charLevel, todayUtc, nowMs));
    }

    public ActivateResult activatePremium(long runId, int accountId, int worldId, long nowMs) throws SQLException {
        return inTransaction(con -> activatePremium(con, runId, accountId, worldId, nowMs));
    }

    public ActivateResult activateFashion(long runId, int accountId, int worldId, String todayUtc, long nowMs)
            throws SQLException {
        return inTransaction(con -> activateFashion(con, runId, accountId, worldId, todayUtc, nowMs));
    }

    public ClaimResult claimSlot(long runId, int accountId, int worldId, SlotTrack track, int slot, long nowMs)
            throws SQLException {
        return claimSlot(runId, accountId, worldId, track, slot, s -> true, nowMs);
    }

    public ClaimResult claimSlot(long runId, int accountId, int worldId, SlotTrack track, int slot,
                                 Predicate<State> eligible, long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(eligible, "eligible");
        return inTransaction(con -> claimSlot(con, runId, accountId, worldId, track, slot, eligible, nowMs));
    }

    public TimeResult addOnlineTime(long runId, int accountId, int worldId, String todayUtc, int deltaSec,
                                    int dailyCapSec, long nowMs) throws SQLException {
        return addOnlineTime(runId, accountId, worldId, todayUtc, todayUtc, deltaSec, dailyCapSec, nowMs);
    }

    public TimeResult addOnlineTime(long runId, int accountId, int worldId, String sessionDate, String currentDate,
                                    int deltaSec, int dailyCapSec, long nowMs) throws SQLException {
        return inTransaction(con -> addOnlineTime(con, runId, accountId, worldId, sessionDate, currentDate,
                deltaSec, dailyCapSec, nowMs));
    }

    public static Optional<State> load(Connection con, long runId, int accountId, int worldId) throws SQLException {
        return Optional.ofNullable(select(con, runId, accountId, worldId, false));
    }

    public static State ensure(Connection con, long runId, int accountId, int worldId, long nowMs)
            throws SQLException {
        State existing = select(con, runId, accountId, worldId, false);
        if (existing != null) {
            return existing;
        }
        return lockOrCreate(con, runId, accountId, worldId, nowMs);
    }

    public static State update(Connection con, long runId, int accountId, int worldId, UnaryOperator<State> mutator,
                               long nowMs) throws SQLException {
        Objects.requireNonNull(mutator, "mutator");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        State mutated = mutator.apply(current);
        if (mutated == null) {
            throw new IllegalArgumentException("ShinePassStore mutator returned null");
        }
        if (mutated.equals(current)) {
            return current;
        }
        State next = mutated.toBuilder().updatedAtMs(nowMs).build();
        write(con, next);
        return next;
    }

    public static State initOrSync(Connection con, long runId, int accountId, int worldId, int charLevel,
                                   String todayUtc, long nowMs) throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        State next = computeSync(current, true, charLevel, todayUtc, nowMs);
        if (!next.equals(current)) {
            write(con, next);
        }
        return next;
    }

    public static State syncLevel(Connection con, long runId, int accountId, int worldId, int charLevel,
                                  String todayUtc, long nowMs) throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        State next = computeSync(current, false, charLevel, todayUtc, nowMs);
        if (!next.equals(current)) {
            write(con, next);
        }
        return next;
    }

    public static ActivateResult activatePremium(Connection con, long runId, int accountId, int worldId, long nowMs)
            throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        if (current.premiumActive()) {
            return new ActivateResult(false, current);
        }
        State next = current.toBuilder().premiumActive(true).updatedAtMs(nowMs).build();
        write(con, next);
        return new ActivateResult(true, next);
    }

    public static ActivateResult activateFashion(Connection con, long runId, int accountId, int worldId,
                                                 String todayUtc, long nowMs) throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        if (current.fashionActive()) {
            return new ActivateResult(false, current);
        }
        State next = current.toBuilder()
                .fashionActive(true)
                .fashionBoughtDate(todayUtc == null ? "" : todayUtc)
                .updatedAtMs(nowMs)
                .build();
        write(con, next);
        return new ActivateResult(true, next);
    }

    public static ClaimResult claimSlot(Connection con, long runId, int accountId, int worldId, SlotTrack track,
                                        int slot, long nowMs) throws SQLException {
        return claimSlot(con, runId, accountId, worldId, track, slot, s -> true, nowMs);
    }

    public static ClaimResult claimSlot(Connection con, long runId, int accountId, int worldId, SlotTrack track,
                                        int slot, Predicate<State> eligible, long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(eligible, "eligible");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        if (!track.contains(slot) || !current.isTrackActive(track) || current.isClaimed(track, slot)
                || !eligible.test(current)) {
            return new ClaimResult(false, current);
        }
        State next = current.withClaimed(track, slot).withUpdatedAtMs(nowMs);
        write(con, next);
        return new ClaimResult(true, next);
    }

    public static TimeResult addOnlineTime(Connection con, long runId, int accountId, int worldId, String sessionDate,
                                           String currentDate, int deltaSec, int dailyCapSec, long nowMs)
            throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        TimeResult result = computeAddOnlineTime(current, sessionDate, currentDate, deltaSec, dailyCapSec, nowMs);
        if (!result.state().equals(current)) {
            write(con, result.state());
        }
        return result;
    }

    static State computeSync(State current, boolean markStarted, int charLevel, String todayUtc, long nowMs) {
        int clampedLevel = Math.max(MIN_CHAR_LEVEL, charLevel);
        int nextMax = Math.max(current.maxLevel(), clampedLevel);
        boolean nextStarted = current.started() || markStarted;
        String nextTodayDate = current.todayDate();
        int nextTodaySec = current.todaySec();
        if (todayUtc != null && !todayUtc.isEmpty() && !todayUtc.equals(nextTodayDate)
                && (nextTodayDate.isEmpty() || todayUtc.compareTo(nextTodayDate) > 0)) {
            nextTodayDate = todayUtc;
            nextTodaySec = 0;
        }
        if (nextStarted == current.started() && nextMax == current.maxLevel()
                && nextTodayDate.equals(current.todayDate()) && nextTodaySec == current.todaySec()) {
            return current;
        }
        return current.toBuilder()
                .started(nextStarted)
                .maxLevel(nextMax)
                .todayDate(nextTodayDate)
                .todaySec(nextTodaySec)
                .updatedAtMs(nowMs)
                .build();
    }

    static TimeResult computeAddOnlineTime(State current, String sessionDate, String currentDate, int deltaSec,
                                           int dailyCapSec, long nowMs) {
        if (currentDate == null || currentDate.isEmpty()) {
            return new TimeResult(0, current);
        }
        String nextTodayDate = current.todayDate();
        int nextTodaySec = current.todaySec();
        long nextAccumulatedSec = current.accumulatedSec();
        int addedSec = 0;
        boolean changed = false;

        if (deltaSec > 0 && dailyCapSec > 0 && sessionDate != null && !sessionDate.isEmpty()
                && (nextTodayDate.isEmpty() || sessionDate.compareTo(nextTodayDate) >= 0)) {
            if (!sessionDate.equals(nextTodayDate)) {
                nextTodayDate = sessionDate;
                nextTodaySec = 0;
                changed = true;
            }
            if (nextTodaySec < dailyCapSec) {
                addedSec = (int) Math.min(deltaSec, (long) dailyCapSec - nextTodaySec);
                if (addedSec > 0) {
                    nextTodaySec += addedSec;
                    nextAccumulatedSec += addedSec;
                    changed = true;
                }
            }
        }
        if (!currentDate.equals(nextTodayDate)
                && (nextTodayDate.isEmpty() || currentDate.compareTo(nextTodayDate) >= 0)) {
            nextTodayDate = currentDate;
            nextTodaySec = 0;
            changed = true;
        }
        if (!changed) {
            return new TimeResult(0, current);
        }
        State next = current.toBuilder()
                .accumulatedSec(nextAccumulatedSec)
                .todayDate(nextTodayDate)
                .todaySec(nextTodaySec)
                .updatedAtMs(nowMs)
                .build();
        return new TimeResult(addedSec, next);
    }

    private static State lockOrCreate(Connection con, long runId, int accountId, int worldId, long nowMs)
            throws SQLException {
        // ON DUPLICATE KEY UPDATE acquires X directly (no S->X upgrade deadlock) before SELECT ... FOR UPDATE.
        try (PreparedStatement ps = con.prepareStatement(LOCK_OR_CREATE_SQL)) {
            ps.setLong(1, runId);
            ps.setInt(2, accountId);
            ps.setInt(3, worldId);
            ps.setLong(4, nowMs);
            ps.executeUpdate();
        }
        return selectRequired(con, runId, accountId, worldId, true);
    }

    private static State selectRequired(Connection con, long runId, int accountId, int worldId, boolean lock)
            throws SQLException {
        State s = select(con, runId, accountId, worldId, lock);
        if (s == null) {
            throw new SQLException(String.format("Missing Shine Pass row for run=%d account=%d world=%d",
                    runId, accountId, worldId));
        }
        return s;
    }

    private static State select(Connection con, long runId, int accountId, int worldId, boolean lock)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(lock ? SELECT_LOCK_SQL : SELECT_SQL)) {
            ps.setLong(1, runId);
            ps.setInt(2, accountId);
            ps.setInt(3, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readState(rs) : null;
            }
        }
    }

    private static State readState(ResultSet rs) throws SQLException {
        return new State(
                rs.getLong(1),
                rs.getInt(2),
                rs.getInt(3),
                rs.getBoolean(4),
                rs.getInt(5),
                rs.getBoolean(6),
                rs.getBoolean(7),
                rs.getString(8),
                rs.getInt(9),
                rs.getInt(10),
                rs.getInt(11),
                rs.getInt(12),
                rs.getInt(13),
                rs.getLong(14),
                rs.getString(15),
                rs.getInt(16),
                rs.getLong(17));
    }

    private static void write(Connection con, State s) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_SQL)) {
            ps.setBoolean(1, s.started());
            ps.setInt(2, s.maxLevel());
            ps.setBoolean(3, s.premiumActive());
            ps.setBoolean(4, s.fashionActive());
            ps.setString(5, s.fashionBoughtDate());
            ps.setInt(6, s.normalClaimedMask());
            ps.setInt(7, s.premiumClaimedMask());
            ps.setInt(8, s.completeClaimedMask());
            ps.setInt(9, s.fashionClaimedMask());
            ps.setInt(10, s.timeClaimedMask());
            ps.setLong(11, s.accumulatedSec());
            ps.setString(12, s.todayDate());
            ps.setInt(13, s.todaySec());
            ps.setLong(14, s.updatedAtMs());
            ps.setLong(15, s.runId());
            ps.setInt(16, s.accountId());
            ps.setInt(17, s.worldId());
            if (ps.executeUpdate() != 1) {
                throw new SQLException(String.format("Shine Pass row missing on update: run=%d account=%d world=%d",
                        s.runId(), s.accountId(), s.worldId()));
            }
        }
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection con) throws SQLException;
    }

    private <T> T inTransaction(SqlWork<T> work) throws SQLException {
        try (Connection con = connections.open()) {
            try {
                con.setAutoCommit(false);
                T result = work.run(con);
                con.commit();
                return result;
            } catch (Throwable t) {
                try {
                    con.rollback();
                } catch (Throwable suppressed) {
                    t.addSuppressed(suppressed);
                }
                if (t instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (t instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                if (t instanceof Error err) {
                    throw err;
                }
                throw new SQLException("ShinePassStore transaction failed", t);
            }
        }
    }
}
