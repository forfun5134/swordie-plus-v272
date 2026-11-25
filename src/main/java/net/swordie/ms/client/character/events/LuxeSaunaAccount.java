package net.swordie.ms.client.character.events;

import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The Luxe Sauna's account-wide part (table luxe_sauna_account, migration V335): the total charge time in ticks, the
 * total charge time rewards claimed ("30,100,") and the time (600190's bonusCoupon, bonusUsed, weekCnt and week), per
 * account and event season. Each change is one statement, so two characters of an account can't claim a reward twice.
 */
final class LuxeSaunaAccount {

    private static final Logger log = LogManager.getLogger(LuxeSaunaAccount.class);

    /** The event period this table's rows belong to (GMS 600190 ss). */
    static final int SEASON = 202611;

    /** An account's total charged ticks, claimed reward keys and time; saved is false while it has no row. */
    record State(int total, Set<String> claimed, boolean saved, int coupon, int used, int weekCnt, String week) {
        static State of(int total, String claimed) {
            return of(total, claimed, false, 0, 0, 0, "");
        }

        static State of(int total, String claimed, boolean saved, int coupon, int used, int weekCnt, String week) {
            return new State(total, Arrays.stream(claimed == null ? new String[0] : claimed.split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet()), saved,
                    coupon, used, weekCnt, week == null ? "" : week);
        }
    }

    private LuxeSaunaAccount() {
    }

    /** @return the account's state (empty when it never charged), or null when it couldn't be read */
    static State load(int accountId) {
        if (accountId <= 0) {
            return null;
        }
        try (Connection con = HikariCPDataSource.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("SELECT bonustotal, claimed, bonuscoupon, bonusused, "
                    + "weekcnt, week FROM luxe_sauna_account WHERE accountid = ? AND season = ?")) {
                ps.setInt(1, accountId);
                ps.setInt(2, SEASON);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? State.of(rs.getInt(1), rs.getString(2), true, rs.getInt(3), rs.getInt(4),
                            rs.getInt(5), rs.getString(6)) : State.of(0, "");
                } finally {
                    con.commit();
                }
            }
        } catch (Exception e) {
            log.error("Could not read the Luxe Sauna account " + accountId, e);
            return null;
        }
    }

    /** Adds charged ticks to the account's total. @return the new state, or null when it wasn't saved */
    static State add(int accountId, int ticks) {
        if (accountId <= 0) {
            return null;
        }
        try (Connection con = HikariCPDataSource.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO luxe_sauna_account (accountid, season, "
                    + "bonustotal) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE bonustotal = bonustotal + VALUES(bonustotal)")) {
                ps.setInt(1, accountId);
                ps.setInt(2, SEASON);
                ps.setInt(3, ticks);
                ps.executeUpdate();
                con.commit();
            }
        } catch (Exception e) {
            log.error("Could not add " + ticks + " Luxe Sauna ticks to account " + accountId, e);
            return null;
        }
        return load(accountId);
    }

    /** Saves the account's time as its character online has it. */
    static void saveTime(int accountId, int coupon, int used, int weekCnt, String week) {
        if (accountId <= 0) {
            return;
        }
        try (Connection con = HikariCPDataSource.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO luxe_sauna_account (accountid, season, "
                    + "bonuscoupon, bonusused, weekcnt, week) VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                    + "bonuscoupon = VALUES(bonuscoupon), bonusused = VALUES(bonusused), weekcnt = VALUES(weekcnt), "
                    + "week = VALUES(week)")) {
                ps.setInt(1, accountId);
                ps.setInt(2, SEASON);
                ps.setInt(3, coupon);
                ps.setInt(4, used);
                ps.setInt(5, weekCnt);
                ps.setString(6, week);
                ps.executeUpdate();
                con.commit();
            }
        } catch (Exception e) {
            log.error("Could not save the Luxe Sauna time of account " + accountId, e);
        }
    }

    /** Marks a reward claimed when the total reaches its ticks and it wasn't yet. @return whether this call claimed it */
    static boolean claim(int accountId, String key, int ticks) {
        if (accountId <= 0) {
            return false;
        }
        try (Connection con = HikariCPDataSource.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("UPDATE luxe_sauna_account SET claimed = CONCAT(claimed, ?, "
                    + "',') WHERE accountid = ? AND season = ? AND bonustotal >= ? AND FIND_IN_SET(?, claimed) = 0")) {
                ps.setString(1, key);
                ps.setInt(2, accountId);
                ps.setInt(3, SEASON);
                ps.setInt(4, ticks);
                ps.setString(5, key);
                boolean claimed = ps.executeUpdate() == 1;
                con.commit();
                return claimed;
            }
        } catch (Exception e) {
            log.error("Could not claim the Luxe Sauna " + key + " hours reward of account " + accountId, e);
            return false;
        }
    }
}
