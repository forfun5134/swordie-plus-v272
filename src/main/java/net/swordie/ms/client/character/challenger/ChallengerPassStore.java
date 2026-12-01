package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.orm.connection.HikariCPDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;

/**
 * Transactional per-(run_id, account_id, world_id) storage for Challenger Pass progress, track purchases, and
 * reward claims ({@code V351_Challenger_Pass_Runs.sql}). Static {@link Connection} methods work on the caller's
 * transaction and never commit, roll back, or close it.
 */
public class ChallengerPassStore {

    public static final String MIGRATION = "V351_Challenger_Pass_Runs.sql";
    public static final String TABLE = "burning_event_challenger_pass";
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 30;
    public static final int EXP_PER_LEVEL = 100;

    private static final String COLUMNS = "run_id, account_id, world_id, lv, exp, this_week_exp, prior_earned, "
            + "total_bought, reset_date, last_login_date, da, ed, mp, wb, m0, bp, missions_mask, exp_purchased, "
            + "exp_active, premium_purchased, premium_active, normal_claimed_mask, exp_claimed_mask, "
            + "premium_claimed_mask, updated_at_ms";
    private static final String SELECT_SQL = "SELECT " + COLUMNS + " FROM " + TABLE
            + " WHERE run_id = ? AND account_id = ? AND world_id = ?";
    private static final String SELECT_LOCK_SQL = SELECT_SQL + " FOR UPDATE";
    private static final String LOCK_OR_CREATE_SQL = "INSERT INTO " + TABLE
            + " (run_id, account_id, world_id, updated_at_ms) VALUES (?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE run_id = run_id";
    private static final String UPDATE_SQL = "UPDATE " + TABLE + " SET lv = ?, exp = ?, this_week_exp = ?, "
            + "prior_earned = ?, total_bought = ?, reset_date = ?, last_login_date = ?, da = ?, ed = ?, mp = ?, "
            + "wb = ?, m0 = ?, bp = ?, missions_mask = ?, exp_purchased = ?, exp_active = ?, premium_purchased = ?, "
            + "premium_active = ?, normal_claimed_mask = ?, exp_claimed_mask = ?, premium_claimed_mask = ?, "
            + "updated_at_ms = ? WHERE run_id = ? AND account_id = ? AND world_id = ?";

    /** The three Challenger Pass reward tracks. */
    public enum PassTrack {
        NORMAL,
        EXP,
        PREMIUM
    }

    /** Immutable snapshot of a row in {@code burning_event_challenger_pass}. */
    public record State(
            long runId,
            int accountId,
            int worldId,
            int lv,
            int exp,
            int thisWeekExp,
            int priorEarned,
            int totalBought,
            String resetDate,
            String lastLoginDate,
            int da,
            int ed,
            int mp,
            int wb,
            int m0,
            int bp,
            int missionsMask,
            boolean expPurchased,
            boolean expActive,
            boolean premiumPurchased,
            boolean premiumActive,
            long normalClaimedMask,
            long expClaimedMask,
            long premiumClaimedMask,
            long updatedAtMs) {

        public State {
            resetDate = resetDate == null ? "" : resetDate;
            lastLoginDate = lastLoginDate == null ? "" : lastLoginDate;
        }

        public static State empty(long runId, int accountId, int worldId, long nowMs) {
            return new State(runId, accountId, worldId, 0, 0, 0, 0, 0, "", "", 0, 0, 0, 0, 0, 0, 0,
                    false, false, false, false, 0L, 0L, 0L, nowMs);
        }

        public boolean isClaimed(PassTrack track, int level) {
            if (track == null || level < MIN_LEVEL || level > MAX_LEVEL) {
                return false;
            }
            return (claimedMask(track) & levelBit(level)) != 0L;
        }

        public boolean isMissionCompleted(int bit) {
            if (bit < 0 || bit >= Integer.SIZE) {
                return false;
            }
            return (missionsMask & (1 << bit)) != 0;
        }

        public boolean isTrackActive(PassTrack track) {
            if (track == null) {
                return false;
            }
            return switch (track) {
                case NORMAL -> true;
                case EXP -> expActive;
                case PREMIUM -> premiumActive;
            };
        }

        public boolean isTrackPurchased(PassTrack track) {
            if (track == null) {
                return false;
            }
            return switch (track) {
                case NORMAL -> true;
                case EXP -> expPurchased;
                case PREMIUM -> premiumPurchased;
            };
        }

        public long claimedMask(PassTrack track) {
            Objects.requireNonNull(track, "track");
            return switch (track) {
                case NORMAL -> normalClaimedMask;
                case EXP -> expClaimedMask;
                case PREMIUM -> premiumClaimedMask;
            };
        }

        public State withClaimedMask(PassTrack track, long mask) {
            Objects.requireNonNull(track, "track");
            return switch (track) {
                case NORMAL -> toBuilder().normalClaimedMask(mask).build();
                case EXP -> toBuilder().expClaimedMask(mask).build();
                case PREMIUM -> toBuilder().premiumClaimedMask(mask).build();
            };
        }

        public State withClaimed(PassTrack track, int level) {
            Objects.requireNonNull(track, "track");
            if (level < MIN_LEVEL || level > MAX_LEVEL) {
                return this;
            }
            return withClaimedMask(track, claimedMask(track) | levelBit(level));
        }

        public State withMissionCompleted(int bit) {
            if (bit < 0 || bit >= Integer.SIZE) {
                return this;
            }
            return toBuilder().missionsMask(missionsMask | (1 << bit)).build();
        }

        public State withUpdatedAtMs(long nowMs) {
            return toBuilder().updatedAtMs(nowMs).build();
        }

        public Builder toBuilder() {
            return new Builder(this);
        }

        private static long levelBit(int level) {
            return 1L << (level - 1);
        }

        /** Mutable builder initialized from an existing {@link State}. */
        public static final class Builder {
            private final long runId;
            private final int accountId;
            private final int worldId;
            private int lv;
            private int exp;
            private int thisWeekExp;
            private int priorEarned;
            private int totalBought;
            private String resetDate;
            private String lastLoginDate;
            private int da;
            private int ed;
            private int mp;
            private int wb;
            private int m0;
            private int bp;
            private int missionsMask;
            private boolean expPurchased;
            private boolean expActive;
            private boolean premiumPurchased;
            private boolean premiumActive;
            private long normalClaimedMask;
            private long expClaimedMask;
            private long premiumClaimedMask;
            private long updatedAtMs;

            private Builder(State s) {
                this.runId = s.runId;
                this.accountId = s.accountId;
                this.worldId = s.worldId;
                this.lv = s.lv;
                this.exp = s.exp;
                this.thisWeekExp = s.thisWeekExp;
                this.priorEarned = s.priorEarned;
                this.totalBought = s.totalBought;
                this.resetDate = s.resetDate;
                this.lastLoginDate = s.lastLoginDate;
                this.da = s.da;
                this.ed = s.ed;
                this.mp = s.mp;
                this.wb = s.wb;
                this.m0 = s.m0;
                this.bp = s.bp;
                this.missionsMask = s.missionsMask;
                this.expPurchased = s.expPurchased;
                this.expActive = s.expActive;
                this.premiumPurchased = s.premiumPurchased;
                this.premiumActive = s.premiumActive;
                this.normalClaimedMask = s.normalClaimedMask;
                this.expClaimedMask = s.expClaimedMask;
                this.premiumClaimedMask = s.premiumClaimedMask;
                this.updatedAtMs = s.updatedAtMs;
            }

            public Builder lv(int lv) {
                this.lv = lv;
                return this;
            }

            public Builder exp(int exp) {
                this.exp = exp;
                return this;
            }

            public Builder thisWeekExp(int thisWeekExp) {
                this.thisWeekExp = thisWeekExp;
                return this;
            }

            public Builder priorEarned(int priorEarned) {
                this.priorEarned = priorEarned;
                return this;
            }

            public Builder totalBought(int totalBought) {
                this.totalBought = totalBought;
                return this;
            }

            public Builder resetDate(String resetDate) {
                this.resetDate = resetDate;
                return this;
            }

            public Builder lastLoginDate(String lastLoginDate) {
                this.lastLoginDate = lastLoginDate;
                return this;
            }

            public Builder da(int da) {
                this.da = da;
                return this;
            }

            public Builder ed(int ed) {
                this.ed = ed;
                return this;
            }

            public Builder mp(int mp) {
                this.mp = mp;
                return this;
            }

            public Builder wb(int wb) {
                this.wb = wb;
                return this;
            }

            public Builder m0(int m0) {
                this.m0 = m0;
                return this;
            }

            public Builder bp(int bp) {
                this.bp = bp;
                return this;
            }

            public Builder missionsMask(int missionsMask) {
                this.missionsMask = missionsMask;
                return this;
            }

            public Builder expPurchased(boolean expPurchased) {
                this.expPurchased = expPurchased;
                return this;
            }

            public Builder expActive(boolean expActive) {
                this.expActive = expActive;
                return this;
            }

            public Builder premiumPurchased(boolean premiumPurchased) {
                this.premiumPurchased = premiumPurchased;
                return this;
            }

            public Builder premiumActive(boolean premiumActive) {
                this.premiumActive = premiumActive;
                return this;
            }

            public Builder normalClaimedMask(long normalClaimedMask) {
                this.normalClaimedMask = normalClaimedMask;
                return this;
            }

            public Builder expClaimedMask(long expClaimedMask) {
                this.expClaimedMask = expClaimedMask;
                return this;
            }

            public Builder premiumClaimedMask(long premiumClaimedMask) {
                this.premiumClaimedMask = premiumClaimedMask;
                return this;
            }

            public Builder updatedAtMs(long updatedAtMs) {
                this.updatedAtMs = updatedAtMs;
                return this;
            }

            public State build() {
                return new State(runId, accountId, worldId, lv, exp, thisWeekExp, priorEarned, totalBought,
                        resetDate, lastLoginDate, da, ed, mp, wb, m0, bp, missionsMask, expPurchased, expActive,
                        premiumPurchased, premiumActive, normalClaimedMask, expClaimedMask, premiumClaimedMask,
                        updatedAtMs);
            }
        }
    }

    public record ClaimResult(boolean claimed, State state) {
    }

    public record ClaimAllResult(List<Integer> levels, State state) {
        public ClaimAllResult {
            levels = levels == null ? List.of() : List.copyOf(levels);
        }
    }

    public record PurchaseResult(boolean purchased, State state) {
    }

    public record ActivateResult(boolean activated, State state) {
    }

    public record BuyPointsResult(boolean bought, State state) {
    }

    private final EconomicTransaction.Connections connections;

    public ChallengerPassStore() {
        this(HikariCPDataSource::getConnection);
    }

    public ChallengerPassStore(EconomicTransaction.Connections connections) {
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

    public ClaimResult claimSlot(long runId, int accountId, int worldId, PassTrack track, int level, long nowMs)
            throws SQLException {
        Objects.requireNonNull(track, "track");
        return inTransaction(con -> claimSlot(con, runId, accountId, worldId, track, level, nowMs));
    }

    public ClaimAllResult claimAll(long runId, int accountId, int worldId, PassTrack track, long nowMs)
            throws SQLException {
        Objects.requireNonNull(track, "track");
        return inTransaction(con -> claimAll(con, runId, accountId, worldId, track, nowMs));
    }

    public PurchaseResult markPurchased(long runId, int accountId, int worldId, PassTrack track, boolean alsoActivate,
                                        long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        return inTransaction(con -> markPurchased(con, runId, accountId, worldId, track, alsoActivate, nowMs));
    }

    public ActivateResult activateTrack(long runId, int accountId, int worldId, PassTrack track, long nowMs)
            throws SQLException {
        Objects.requireNonNull(track, "track");
        return inTransaction(con -> activateTrack(con, runId, accountId, worldId, track, nowMs));
    }

    public BuyPointsResult buyPoints(long runId, int accountId, int worldId, int points, int weeklyCap,
                                     int maxAllowance, long nowMs) throws SQLException {
        return buyPoints(runId, accountId, worldId, points, weeklyCap, s -> maxAllowance, nowMs);
    }

    public BuyPointsResult buyPoints(long runId, int accountId, int worldId, int points, int weeklyCap,
                                     ToIntFunction<State> maxAllowanceFn, long nowMs) throws SQLException {
        Objects.requireNonNull(maxAllowanceFn, "maxAllowanceFn");
        return inTransaction(con -> buyPoints(con, runId, accountId, worldId, points, weeklyCap, maxAllowanceFn, nowMs));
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
            throw new IllegalArgumentException("ChallengerPassStore mutator returned null");
        }
        if (mutated.equals(current)) {
            return current;
        }
        State next = new State(runId, accountId, worldId, mutated.lv(), mutated.exp(), mutated.thisWeekExp(),
                mutated.priorEarned(), mutated.totalBought(), mutated.resetDate(), mutated.lastLoginDate(),
                mutated.da(), mutated.ed(), mutated.mp(), mutated.wb(), mutated.m0(), mutated.bp(),
                mutated.missionsMask(), mutated.expPurchased(), mutated.expActive(), mutated.premiumPurchased(),
                mutated.premiumActive(), mutated.normalClaimedMask(), mutated.expClaimedMask(),
                mutated.premiumClaimedMask(), nowMs);
        write(con, next);
        return next;
    }

    public static ClaimResult claimSlot(Connection con, long runId, int accountId, int worldId, PassTrack track,
                                        int level, long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        if (level < MIN_LEVEL || level > MAX_LEVEL || !current.isTrackActive(track)
                || current.lv() < level || current.isClaimed(track, level)) {
            return new ClaimResult(false, current);
        }
        State next = current.withClaimed(track, level).withUpdatedAtMs(nowMs);
        write(con, next);
        return new ClaimResult(true, next);
    }

    public static ClaimAllResult claimAll(Connection con, long runId, int accountId, int worldId, PassTrack track,
                                          long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        if (!current.isTrackActive(track) || current.lv() < MIN_LEVEL) {
            return new ClaimAllResult(List.of(), current);
        }
        int maxReach = Math.min(current.lv(), MAX_LEVEL);
        List<Integer> claimed = new ArrayList<>();
        long mask = current.claimedMask(track);
        for (int level = MIN_LEVEL; level <= maxReach; level++) {
            long bit = State.levelBit(level);
            if ((mask & bit) == 0L) {
                mask |= bit;
                claimed.add(level);
            }
        }
        if (claimed.isEmpty()) {
            return new ClaimAllResult(List.of(), current);
        }
        State next = current.withClaimedMask(track, mask).withUpdatedAtMs(nowMs);
        write(con, next);
        return new ClaimAllResult(claimed, next);
    }

    public static PurchaseResult markPurchased(Connection con, long runId, int accountId, int worldId, PassTrack track,
                                               boolean alsoActivate, long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        if (track == PassTrack.NORMAL) {
            return new PurchaseResult(false, current);
        }
        if (track == PassTrack.EXP) {
            if (current.expPurchased() || current.expActive()) {
                return new PurchaseResult(false, current);
            }
            State next = current.toBuilder()
                    .expPurchased(true)
                    .expActive(alsoActivate)
                    .updatedAtMs(nowMs)
                    .build();
            write(con, next);
            return new PurchaseResult(true, next);
        }
        if (current.premiumPurchased() || current.premiumActive() || (alsoActivate && !current.expActive())) {
            return new PurchaseResult(false, current);
        }
        State next = current.toBuilder()
                .premiumPurchased(true)
                .premiumActive(alsoActivate)
                .updatedAtMs(nowMs)
                .build();
        write(con, next);
        return new PurchaseResult(true, next);
    }

    public static ActivateResult activateTrack(Connection con, long runId, int accountId, int worldId, PassTrack track,
                                               long nowMs) throws SQLException {
        Objects.requireNonNull(track, "track");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        if (track == PassTrack.NORMAL) {
            return new ActivateResult(false, current);
        }
        if (track == PassTrack.EXP) {
            if (current.expActive()) {
                return new ActivateResult(false, current);
            }
            State next = current.toBuilder()
                    .expPurchased(true)
                    .expActive(true)
                    .updatedAtMs(nowMs)
                    .build();
            write(con, next);
            return new ActivateResult(true, next);
        }
        if (!current.expActive() || current.premiumActive()) {
            return new ActivateResult(false, current);
        }
        State next = current.toBuilder()
                .premiumPurchased(true)
                .premiumActive(true)
                .updatedAtMs(nowMs)
                .build();
        write(con, next);
        return new ActivateResult(true, next);
    }

    public static BuyPointsResult buyPoints(Connection con, long runId, int accountId, int worldId, int points,
                                            int weeklyCap, int maxAllowance, long nowMs) throws SQLException {
        return buyPoints(con, runId, accountId, worldId, points, weeklyCap, s -> maxAllowance, nowMs);
    }

    public static BuyPointsResult buyPoints(Connection con, long runId, int accountId, int worldId, int points,
                                            int weeklyCap, ToIntFunction<State> maxAllowanceFn, long nowMs)
            throws SQLException {
        Objects.requireNonNull(maxAllowanceFn, "maxAllowanceFn");
        State current = lockOrCreate(con, runId, accountId, worldId, nowMs);
        int maxAllowance = maxAllowanceFn.applyAsInt(current);
        if (points <= 0 || current.lv() >= MAX_LEVEL || weeklyCap < 0 || maxAllowance < 0
                || (long) current.bp() + points > weeklyCap || points > maxAllowance) {
            return new BuyPointsResult(false, current);
        }
        int lv = current.lv();
        long exp = (long) current.exp() + points;
        while (exp >= EXP_PER_LEVEL && lv < MAX_LEVEL) {
            exp -= EXP_PER_LEVEL;
            lv++;
        }
        if (lv >= MAX_LEVEL) {
            lv = MAX_LEVEL;
            exp = 0;
        }
        State next = current.toBuilder()
                .lv(lv)
                .exp(Math.toIntExact(exp))
                .bp(Math.addExact(current.bp(), points))
                .totalBought(Math.addExact(current.totalBought(), points))
                .updatedAtMs(nowMs)
                .build();
        write(con, next);
        return new BuyPointsResult(true, next);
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
            throw new SQLException(String.format("Missing Challenger Pass row for run=%d account=%d world=%d",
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
                rs.getInt(5),
                rs.getInt(6),
                rs.getInt(7),
                rs.getInt(8),
                rs.getString(9),
                rs.getString(10),
                rs.getInt(11),
                rs.getInt(12),
                rs.getInt(13),
                rs.getInt(14),
                rs.getInt(15),
                rs.getInt(16),
                rs.getInt(17),
                rs.getBoolean(18),
                rs.getBoolean(19),
                rs.getBoolean(20),
                rs.getBoolean(21),
                rs.getLong(22),
                rs.getLong(23),
                rs.getLong(24),
                rs.getLong(25));
    }

    private static void write(Connection con, State s) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_SQL)) {
            ps.setInt(1, s.lv());
            ps.setInt(2, s.exp());
            ps.setInt(3, s.thisWeekExp());
            ps.setInt(4, s.priorEarned());
            ps.setInt(5, s.totalBought());
            ps.setString(6, s.resetDate());
            ps.setString(7, s.lastLoginDate());
            ps.setInt(8, s.da());
            ps.setInt(9, s.ed());
            ps.setInt(10, s.mp());
            ps.setInt(11, s.wb());
            ps.setInt(12, s.m0());
            ps.setInt(13, s.bp());
            ps.setInt(14, s.missionsMask());
            ps.setBoolean(15, s.expPurchased());
            ps.setBoolean(16, s.expActive());
            ps.setBoolean(17, s.premiumPurchased());
            ps.setBoolean(18, s.premiumActive());
            ps.setLong(19, s.normalClaimedMask());
            ps.setLong(20, s.expClaimedMask());
            ps.setLong(21, s.premiumClaimedMask());
            ps.setLong(22, s.updatedAtMs());
            ps.setLong(23, s.runId());
            ps.setInt(24, s.accountId());
            ps.setInt(25, s.worldId());
            if (ps.executeUpdate() != 1) {
                throw new SQLException(String.format("Challenger Pass row missing on update: run=%d account=%d world=%d",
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
