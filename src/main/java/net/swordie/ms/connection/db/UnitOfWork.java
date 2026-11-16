package net.swordie.ms.connection.db;

import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * One connection and one transaction for a group of writes on the calling thread: everything {@link DatabaseManager}
 * runs meanwhile uses that connection, and it all commits at the end or none of it does. What a write marks as saved
 * (hashes, removed items) waits for {@link #afterCommit}; what it changed in memory (new ids) is put back by
 * {@link #onRollback}, so a second attempt starts clean.
 */
public final class UnitOfWork {

    private static final Logger log = LogManager.getLogger();
    private static final ThreadLocal<UnitOfWork> CURRENT = new ThreadLocal<>();

    interface ConnectionSource {
        Connection open() throws SQLException;
    }

    private final Connection shared;
    private final List<Runnable> afterCommit = new ArrayList<>();
    private final List<Runnable> onRollback = new ArrayList<>();

    private UnitOfWork(Connection con) {
        this.shared = notClosing(con);
    }

    public static void run(Runnable body) {
        run(HikariCPDataSource::getConnection, body);
    }

    static void run(ConnectionSource source, Runnable body) {
        if (CURRENT.get() != null) {
            body.run();
            return;
        }
        Connection con = open(source);
        var unit = new UnitOfWork(con);
        CURRENT.set(unit);
        boolean committed = false;
        try {
            body.run();
            con.commit();
            committed = true;
        } catch (SQLException e) {
            throw new DatabaseException("commit failed: " + e.getMessage(), e);
        } finally {
            CURRENT.remove();
            if (!committed) {
                rollback(con);
                runAll(unit.onRollback);
            }
            close(con);
        }
        runAll(unit.afterCommit);
    }

    private static Connection open(ConnectionSource source) {
        Connection con = null;
        try {
            con = source.open();
            con.setAutoCommit(false);
            return con;
        } catch (SQLException e) {
            if (con != null) {
                close(con);
            }
            throw new DatabaseException("could not open a connection: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            if (con != null) {
                close(con);
            }
            throw e;
        }
    }

    public static boolean active() {
        return CURRENT.get() != null;
    }

    /** The connection for one statement: the running unit's (close, commit and rollback do nothing) or a pooled one the caller closes. */
    public static Connection connection() throws SQLException {
        var unit = CURRENT.get();
        return unit != null ? unit.shared : HikariCPDataSource.getConnection();
    }

    /** Runs the action once the unit has committed; at once when no unit is running. */
    public static void afterCommit(Runnable action) {
        var unit = CURRENT.get();
        if (unit == null) {
            action.run();
        } else {
            unit.afterCommit.add(action);
        }
    }

    /** Runs the action if the unit is rolled back; never runs when no unit is running. */
    public static void onRollback(Runnable action) {
        var unit = CURRENT.get();
        if (unit != null) {
            unit.onRollback.add(action);
        }
    }

    private static void runAll(List<Runnable> actions) {
        for (var action : actions) {
            try {
                action.run();
            } catch (RuntimeException e) {
                log.error("A step after a save's commit or rollback failed", e);
            }
        }
    }

    /** Rolls the connection back; a rollback that fails too is kept on the failure that caused it. */
    public static void rollback(Connection con, Exception failure) {
        try {
            con.rollback();
        } catch (SQLException e) {
            failure.addSuppressed(e);
        }
    }

    private static void rollback(Connection con) {
        try {
            con.rollback();
        } catch (SQLException e) {
            log.error("Rollback failed", e);
        }
    }

    private static void close(Connection con) {
        try {
            con.close();
        } catch (SQLException e) {
            log.error("Could not close the save's connection", e);
        }
    }

    private static Connection notClosing(Connection con) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "close", "commit", "rollback", "setAutoCommit" -> {
                            return null;
                        }
                        default -> {
                            try {
                                return method.invoke(con, args);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                        }
                    }
                });
    }
}
