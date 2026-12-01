package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.orm.connection.HikariCPDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Transactional per-(run_id, account_id, world_id) storage for Burning Express progress, pass purchase, and reward
 * claims ({@code V352_Burning_Express_Runs.sql}). Static {@link Connection} methods work on the caller's transaction
 * and never commit, roll back, or close it.
 */
public class BurningExpressStore {

    public static final String MIGRATION = "V352_Burning_Express_Runs.sql";
    public static final String TABLE = "burning_event_burning_express";
    public static final int MIN_DAY = 1;
    public static final int MAX_DAYS = 21;

    private static final String COLUMNS = "run_id, account_id, world_id, day, complete_date, kills_date, kills, "
            + "pass_bought, general_claimed_mask, special_claimed_mask, updated_at_ms";
    private static final String SELECT_SQL = "SELECT " + COLUMNS + " FROM " + TABLE
            + " WHERE run_id = ? AND account_id = ? AND world_id = ?";
    private static final String SELECT_LOCK_SQL = SELECT_SQL + " FOR UPDATE";
    private static final String LOCK_OR_CREATE_SQL = "INSERT INTO " + TABLE
            + " (run_id, account_id, world_id, updated_at_ms) VALUES (?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE run_id = run_id";
    private static final String UPDATE_SQL = "UPDATE " + TABLE + " SET day = ?, complete_date = ?, kills_date = ?, "
            + "kills = ?, pass_bought = ?, general_claimed_mask = ?, special_claimed_mask = ?, updated_at_ms = ? "
            + "WHERE run_id = ? AND account_id = ? AND world_id = ?";

    /** The two Burning Express reward tracks. */
    public enum ExpressTrack {
        GENERAL,
        SPECIAL
    }

    /** Immutable snapshot of a row in {@code burning_event_burning_express}. */
    public record State(
            long runId,
            int accountId,
            int worldId,
            int day,
            String completeDate,
            String killsDate,
            int kills,
            boolean passBought,
            int generalClaimedMask,
            int specialClaimedMask,
            long updatedAtMs) {

        public State {
            completeDate = completeDate == null ? "" : completeDate;
            killsDate = killsDate == null ? "" : killsDate;
        }

        public static State empty(long runId, int accountId, int worldId, long nowMs) {
            return new State(runId, accountId, worldId, 0, "", "", 0, false, 0, 0, nowMs);
        }

        public boolean isClaimed(ExpressTrack track, int slotDay) {
            if (track == null || slotDay < MIN_DAY || slotDay > MAX_DAYS) {
                return false;
            }
            return (claimedMask(track) & dayBit(slotDay)) != 0;
        }

        public int claimedMask(ExpressTrack track) {
            Objects.requireNonNull(track, "track");
            return track == ExpressTrack.SPECIAL ? specialClaimedMask : generalClaimedMask;
        }

        public State withClaimedMask(ExpressTrack track, int mask) {
            Objects.requireNonNull(track, "track");
            return track == ExpressTrack.SPECIAL
                    ? toBuilder().specialClaimedMask(mask).build()
                    : toBuilder().generalClaimedMask(mask).build();
        }

        public State withClaimed(ExpressTrack track, int slotDay) {
            Objects.requireNonNull(track, "track");
            if (slotDay < MIN_DAY || slotDay > MAX_DAYS) {
                return this;
            }
            return withClaimedMask(track, claimedMask(track) | dayBit(slotDay));
        }

        public State withUpdatedAtMs(long nowMs) {
            return toBuilder().updatedAtMs(nowMs).build();
        }

        public Builder toBuilder() {
            return new Builder(this);
        }

        private static int dayBit(int slotDay) {
            return 1 << (slotDay - 1);
        }

        /** Mutable builder initialized from an existing {@link State}. */
        public static final class Builder {
            private final long runId;
            private final int accountId;
            private final int worldId;
            private int day;
            private String completeDate;
            private String killsDate;
            private int kills;
            private boolean passBought;
            private int generalClaimedMask;
            private int specialClaimedMask;
            private long updatedAtMs;

            private Builder(State s) {
                this.runId = s.runId;
                this.accountId = s.accountId;
                this.worldId = s.worldId;
                this.day = s.day;
                this.completeDate = s.completeDate;
                this.killsDate = s.killsDate;
                this.kills = s.kills;
                this.passBought = s.passBought;
                this.generalClaimedMask = s.generalClaimedMask;
                this.specialClaimedMask = s.specialClaimedMask;
                this.updatedAtMs = s.updatedAtMs;
            }

            public Builder day(int day) {
                this.day = day;
                return this;
            }

            public Builder completeDate(String completeDate) {
                this.completeDate = completeDate;
                return this;
            }

            public Builder killsDate(String killsDate) {
                this.killsDate = killsDate;
                return this;
            }

            public Builder kills(int kills) {
                this.kills = kills;
                return this;
            }

            public Builder passBought(boolean passBought) {
                this.passBought = passBought;
                return this;
            }

            public Builder generalClaimedMask(int generalClaimedMask) {
                this.generalClaimedMask = generalClaimedMask;
                return this;
            }

            public Builder specialClaimedMask(int specialClaimedMask) {
                this.specialClaimedMask = specialClaimedMask;
                return this;
            }

            public Builder updatedAtMs(long updatedAtMs) {
                this.updatedAtMs = updatedAtMs;
                return this;
            }

            public State build() {
                return new State(runId, accountId, worldId, day, completeDate, killsDate, kills, passBought,
                        generalClaimedMask, specialClaimedMask, updatedAtMs);
            }
        }
    }

    public record AttendResult(boolean attended, State state) {
    }

    public record BuyPassResult(boolean bought, State state) {
    }

    public record CatchupResult(boolean caughtUp, State state) {
    }

    public record ClaimResult(boolean claimed, State state) {
    }

    private final EconomicTransaction.Connections connections;

    public BurningExpressStore() {
        this(HikariCPDataSource::getConnection);
    }

    public BurningExpressStore(EconomicTransaction.Connections connections) {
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

    public State addKill(long runId, int accountId, int worldId, String todayUtc, int delta, int killsPerDay,
                         int maxDays, long nowMs) throws SQLException {
        return addKill(runId, accountId, worldId, todayUtc, todayUtc, delta, killsPerDay, maxDays, nowMs);
    }

    public State addKill(long runId, int accountId, int worldId, String killDate, String currentDate, int delta,
                         int killsPerDay, int maxDays, long nowMs) throws SQLException {
        return inTransaction(con -> addKill(con, runId, accountId, worldId, killDate, currentDate, delta,
                killsPerDay, maxDays, nowMs));
    }

    public AttendResult attend(long runId, int accountId, int worldId, String todayUtc, int killsPerDay, int maxDays,
                               long nowMs) throws SQLException {
        return inTransaction(con -> attend(con, runId, accountId, worldId, todayUtc, killsPerDay, maxDays, nowMs));
    }

    public BuyPassResult buyPass(long runId, int accountId, int worldId, long nowMs) throws SQLException {
        return inTransaction(con -> buyPass(con, runId, accountId, worldId, nowMs));
    }

    public CatchupResult catchupPass(long runId, int accountId, int worldId, int maxAllowedDay, int maxDays,
                                     long nowMs) throws SQLException {
        return inTransaction(con -> catchupPass(con, runId, accountId, worldId, maxAllowedDay, maxDays, nowMs));
    }

    public ClaimResult claimSlot(long runId, int accountId, int worldId, ExpressTrack track, int day, long nowMs)
            throws SQLException {
        Objects.requireNonNull(track, "track");
        return inTransaction(con -> claimSlot(con, runId, accountId, worldId, track, day, nowMs));
    }

    public State resetDay(long runId, int accountId, int worldId, long nowMs) throws SQLException {
        return inTransaction(con -> resetDay(con, runId, accountId, worldId, nowMs));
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

    public static State addKill(Connection con, long runId, int accountId, int worldId, String killDate,
                                String currentDate, int delta, int killsPerDay, int maxDays, long nowMs)
            throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        State next = computeAddKill(current, killDate, currentDate, delta, killsPerDay, maxDays, nowMs);
        if (!next.equals(current)) {
            write(con, next);
        }
        return next;
    }

    public static AttendResult attend(Connection con, long runId, int accountId, int worldId, String todayUtc,
                                      int killsPerDay, int maxDays, long nowMs) throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        AttendResult result = computeAttend(current, todayUtc, killsPerDay, maxDays, nowMs);
        if (!result.state().equals(current)) {
            write(con, result.state());
        }
        return result;
    }

    public static BuyPassResult buyPass(Connection con, long runId, int accountId, int worldId, long nowMs)
            throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        BuyPassResult result = computeBuyPass(current, nowMs);
        if (!result.state().equals(current)) {
            write(con, result.state());
        }
        return result;
    }

    public static CatchupResult catchupPass(Connection con, long runId, int accountId, int worldId, int maxAllowedDay,
                                            int maxDays, long nowMs) throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        CatchupResult result = computeCatchup(current, maxAllowedDay, maxDays, nowMs);
        if (!result.state().equals(current)) {
            write(con, result.state());
        }
        return result;
    }

    public static ClaimResult claimSlot(Connection con, long runId, int accountId, int worldId, ExpressTrack track,
                                        int day, long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        ClaimResult result = computeClaim(current, track, day, nowMs);
        if (!result.state().equals(current)) {
            write(con, result.state());
        }
        return result;
    }

    public static State resetDay(Connection con, long runId, int accountId, int worldId, long nowMs)
            throws SQLException {
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        State next = computeResetDay(current, nowMs);
        if (!next.equals(current)) {
            write(con, next);
        }
        return next;
    }

    static State computeAddKill(State current, String killDate, String currentDate, int delta, int killsPerDay,
                                int maxDays, long nowMs) {
        if (currentDate == null || currentDate.isEmpty()) {
            return current;
        }
        int effectiveMax = Math.clamp(maxDays, MIN_DAY, MAX_DAYS);
        String nextKillsDate = current.killsDate();
        int nextKills = current.kills();
        boolean changed = false;

        if (delta > 0 && killDate != null && !killDate.isEmpty()
                && (current.killsDate().isEmpty() || killDate.compareTo(current.killsDate()) >= 0)) {
            if (!killDate.equals(nextKillsDate)) {
                nextKillsDate = killDate;
                nextKills = 0;
                changed = true;
            }
            if (!killDate.equals(current.completeDate()) && current.day() < effectiveMax && nextKills < killsPerDay) {
                int updatedKills = (int) Math.min(killsPerDay, (long) nextKills + delta);
                if (updatedKills != nextKills) {
                    nextKills = updatedKills;
                    changed = true;
                }
            }
        }
        if (!currentDate.equals(nextKillsDate)) {
            nextKillsDate = currentDate;
            nextKills = 0;
            changed = true;
        }
        return !changed ? current : current.toBuilder()
                .killsDate(nextKillsDate)
                .kills(nextKills)
                .updatedAtMs(nowMs)
                .build();
    }

    static AttendResult computeAttend(State current, String todayUtc, int killsPerDay, int maxDays, long nowMs) {
        if (todayUtc == null || todayUtc.isEmpty()) {
            return new AttendResult(false, current);
        }
        int effectiveMax = Math.clamp(maxDays, MIN_DAY, MAX_DAYS);
        int killsToday = todayUtc.equals(current.killsDate()) ? current.kills() : 0;
        if (todayUtc.equals(current.completeDate()) || current.day() >= effectiveMax || killsToday < killsPerDay) {
            return new AttendResult(false, current);
        }
        State next = current.toBuilder()
                .day(current.day() + 1)
                .completeDate(todayUtc)
                .killsDate(todayUtc)
                .kills(killsToday)
                .updatedAtMs(nowMs)
                .build();
        return new AttendResult(true, next);
    }

    static BuyPassResult computeBuyPass(State current, long nowMs) {
        if (current.passBought()) {
            return new BuyPassResult(false, current);
        }
        return new BuyPassResult(true, current.toBuilder()
                .passBought(true)
                .updatedAtMs(nowMs)
                .build());
    }

    static CatchupResult computeCatchup(State current, int maxAllowedDay, int maxDays, long nowMs) {
        int cap = Math.min(Math.clamp(maxDays, MIN_DAY, MAX_DAYS), Math.max(0, maxAllowedDay));
        if (current.day() >= cap) {
            return new CatchupResult(false, current);
        }
        return new CatchupResult(true, current.toBuilder()
                .day(current.day() + 1)
                .updatedAtMs(nowMs)
                .build());
    }

    static ClaimResult computeClaim(State current, ExpressTrack track, int slotDay, long nowMs) {
        if (track == null || slotDay < MIN_DAY || slotDay > MAX_DAYS || current.day() < slotDay
                || (track == ExpressTrack.SPECIAL && !current.passBought()) || current.isClaimed(track, slotDay)) {
            return new ClaimResult(false, current);
        }
        return new ClaimResult(true, current.withClaimed(track, slotDay).withUpdatedAtMs(nowMs));
    }

    static State computeResetDay(State current, long nowMs) {
        if (current.completeDate().isEmpty() && current.killsDate().isEmpty() && current.kills() == 0) {
            return current;
        }
        return current.toBuilder()
                .completeDate("")
                .killsDate("")
                .kills(0)
                .updatedAtMs(nowMs)
                .build();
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
            throw new SQLException(String.format("Missing Burning Express row for run=%d account=%d world=%d",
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
                rs.getInt(4),
                rs.getString(5),
                rs.getString(6),
                rs.getInt(7),
                rs.getBoolean(8),
                rs.getInt(9),
                rs.getInt(10),
                rs.getLong(11));
    }

    private static void write(Connection con, State s) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_SQL)) {
            ps.setInt(1, s.day());
            ps.setString(2, s.completeDate());
            ps.setString(3, s.killsDate());
            ps.setInt(4, s.kills());
            ps.setBoolean(5, s.passBought());
            ps.setInt(6, s.generalClaimedMask());
            ps.setInt(7, s.specialClaimedMask());
            ps.setLong(8, s.updatedAtMs());
            ps.setLong(9, s.runId());
            ps.setInt(10, s.accountId());
            ps.setInt(11, s.worldId());
            if (ps.executeUpdate() != 1) {
                throw new SQLException(String.format("Burning Express row missing on update: run=%d account=%d world=%d",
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
                } catch (Throwable rollback) {
                    t.addSuppressed(rollback);
                }
                throw t;
            }
        }
    }
}
