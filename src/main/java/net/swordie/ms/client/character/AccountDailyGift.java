package net.swordie.ms.client.character;

import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Daily Gift is one calendar per account (its client record is the account's NX record 15): the month, the gifts
 * claimed in it and the last day one was claimed, whichever character claimed it. One row per account; the table is
 * created on first use, so it takes no migration number.
 */
public final class AccountDailyGift {

    private static final Logger log = LogManager.getLogger(AccountDailyGift.class);
    private static final String TABLE = "account_daily_gift";
    private static volatile boolean ready;
    private static final Map<Integer, Optional<State>> CACHE = new ConcurrentHashMap<>();

    /** month yyyymm, gifts claimed that month, last day claimed yyyymmdd ("0" for none) */
    public record State(String month, int day, String last) {
    }

    private AccountDailyGift() {
    }

    private static void ensureTable(Connection con) throws Exception {
        if (ready) {
            return;
        }
        try (Statement s = con.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                    + "account_id INT NOT NULL PRIMARY KEY, "
                    + "month VARCHAR(6) NOT NULL, "
                    + "day INT NOT NULL DEFAULT 0, "
                    + "last VARCHAR(8) NOT NULL DEFAULT '0')");
        }
        ready = true;
    }

    /** @return the account's calendar, or null without an account or a claim on it yet */
    public static State get(Char chr) {
        if (chr.getAccount() == null) {
            return null;
        }
        return CACHE.computeIfAbsent(chr.getAccount().getId(), AccountDailyGift::load).orElse(null);
    }

    private static Optional<State> load(int accountId) {
        try (Connection con = HikariCPDataSource.getConnection()) {
            ensureTable(con);
            try (PreparedStatement ps = con.prepareStatement("SELECT month, day, last FROM " + TABLE
                    + " WHERE account_id = ?")) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(new State(rs.getString(1), rs.getInt(2), rs.getString(3)))
                            : Optional.empty();
                }
            }
        } catch (Exception e) {
            log.error("Could not read the account's Daily Gift", e);
            return Optional.empty();
        }
    }

    /** Saves a claim: the account's month now has this many gifts claimed, the last one on this day. */
    public static void record(Char chr, String month, int day, String last) {
        if (chr.getAccount() == null) {
            return;
        }
        int accountId = chr.getAccount().getId();
        CACHE.put(accountId, Optional.of(new State(month, day, last)));
        try (Connection con = HikariCPDataSource.getConnection()) {
            ensureTable(con);
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TABLE
                    + " (account_id, month, day, last) VALUES (?, ?, ?, ?)"
                    + " ON DUPLICATE KEY UPDATE month = VALUES(month), day = VALUES(day), last = VALUES(last)")) {
                ps.setInt(1, accountId);
                ps.setString(2, month);
                ps.setInt(3, day);
                ps.setString(4, last);
                ps.executeUpdate();
                con.commit();
            }
        } catch (Exception e) {
            log.error("Could not save the account's Daily Gift", e);
        }
    }

    /** Probes: the account's calendar as the character's, in memory only (the next claim saves it). */
    public static void setForProbe(Char chr, String month, int day, String last) {
        if (chr.getAccount() != null) {
            CACHE.put(chr.getAccount().getId(), Optional.of(new State(month, day, last)));
        }
    }
}
