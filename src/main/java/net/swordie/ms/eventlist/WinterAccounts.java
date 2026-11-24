package net.swordie.ms.eventlist;

import net.swordie.ms.world.events.RunRewards.RewardValue;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.function.Function;

/**
 * Winter Countdown's account rows, each change in its own transaction with the row locked: what a change decides is
 * written before anything is given, so two characters or two packets of one account never both get a gift.
 */
final class WinterAccounts {
    private static final Logger log = LogManager.getLogger(WinterAccounts.class);

    interface Connections {
        Connection open() throws SQLException;
    }

    /** @param write whether the changed copy is written; result what the caller does after the commit */
    record Decision<T>(boolean write, T result) {
        static <T> Decision<T> keep(T result) {
            return new Decision<>(false, result);
        }

        static <T> Decision<T> write(T result) {
            return new Decision<>(true, result);
        }
    }

    /**
     * @param progress the row as committed (or as it was when nothing was written)
     * @param written  whether the change's own decision was committed, not only things it carried along
     */
    record Done<T>(WinterProgress progress, boolean written, T result) {
    }

    /** What a written change adds to its own transaction, with the change's result. */
    interface AlsoWrite<T> {
        void write(Connection con, T result) throws SQLException;
    }

    private final Connections connections;

    WinterAccounts(Connections connections) {
        this.connections = connections;
    }

    /** @return the account's row, or null when it doesn't take part */
    WinterProgress load(int accountId) throws SQLException {
        try (Connection con = connections.open()) {
            con.setAutoCommit(true);
            return WinterCountdownStore.read(con, accountId, false);
        }
    }

    /** @return the reward of every slot in the world: the client's, each changed slot with the world's value */
    Map<Integer, RewardValue> rewards(int worldId) throws SQLException {
        try (Connection con = connections.open()) {
            con.setAutoCommit(true);
            return WinterRewardStore.effective(con, worldId);
        }
    }

    /** @return the account's row, added now unless it had one */
    WinterProgress join(int accountId, long stamp, long nowMs) throws SQLException {
        return inTransaction(con -> {
            WinterCountdownStore.join(con, accountId, stamp, nowMs);
            return WinterCountdownStore.read(con, accountId, false);
        });
    }

    /** @return whether the account had a row */
    boolean delete(int accountId) throws SQLException {
        return inTransaction(con -> WinterCountdownStore.delete(con, accountId));
    }

    /**
     * Runs the change on a copy of the locked row and writes the copy when it says so.
     *
     * @return null when the account doesn't take part; nothing was written
     */
    <T> Done<T> change(int accountId, long nowMs, Function<WinterProgress, Decision<T>> change) throws SQLException {
        return change(accountId, nowMs, change, (con, result) -> {
        });
    }

    /** @param also written after the row, in its transaction, when the change writes */
    <T> Done<T> change(int accountId, long nowMs, Function<WinterProgress, Decision<T>> change, AlsoWrite<T> also)
            throws SQLException {
        return inTransaction(con -> {
            WinterProgress locked = WinterCountdownStore.read(con, accountId, true);
            if (locked == null) {
                return null;
            }
            WinterProgress next = locked.copy();
            Decision<T> decision = change.apply(next);
            if (!decision.write()) {
                return new Done<>(locked, false, decision.result());
            }
            WinterCountdownStore.write(con, next, nowMs);
            also.write(con, decision.result());
            return new Done<>(next, true, decision.result());
        });
    }

    private interface Work<T> {
        T run(Connection con) throws SQLException;
    }

    /** The commit decides: a connection that fails to close after it is logged, not reported as unsaved. */
    private <T> T inTransaction(Work<T> work) throws SQLException {
        Connection con = connections.open();
        T result;
        try {
            con.setAutoCommit(false);
            result = work.run(con);
            con.commit();
        } catch (SQLException | RuntimeException e) {
            try {
                con.rollback();
            } catch (SQLException rollback) {
                e.addSuppressed(rollback);
            }
            try {
                con.close();
            } catch (SQLException close) {
                e.addSuppressed(close);
            }
            throw e;
        }
        try {
            con.close();
        } catch (SQLException e) {
            log.warn("[Winter Countdown] a connection didn't close after its commit: " + e);
        }
        return result;
    }
}
