package net.swordie.ms.eventlist;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * The Winter Countdown account rows (V329). Every method works on the caller's connection and transaction; none
 * commits or rolls back.
 */
public final class WinterCountdownStore {

    public static final String MIGRATION = "V329_Winter_Countdown_Accounts.sql";
    public static final String TABLE = "winter_countdown_accounts";

    private static final String COLUMNS = "account_id, joined_at_ms, schedule_stamp, countdown_days, last_check_in, countdown_gifts, "
            + "winter_gifts, mission_week, week_kills, week_fills, total_fills, coupons_3x, coupons_4x, special_gifts";

    private WinterCountdownStore() {
    }

    /** @return the account's row, locked until the caller's transaction ends with lock; null when it has none */
    public static WinterProgress read(Connection con, int accountId, boolean lock) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNS + " FROM " + TABLE
                + " WHERE account_id = ?" + (lock ? " FOR UPDATE" : ""))) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? progress(rs) : null;
            }
        }
    }

    /** Adds the account's row unless it has one. @return whether it was added */
    public static boolean join(Connection con, int accountId, long stamp, long nowMs) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT IGNORE INTO " + TABLE
                + " (account_id, joined_at_ms, schedule_stamp, updated_at_ms) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, accountId);
            ps.setLong(2, nowMs);
            ps.setLong(3, stamp);
            ps.setLong(4, nowMs);
            return ps.executeUpdate() == 1;
        }
    }

    public static void write(Connection con, WinterProgress p, long nowMs) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET joined_at_ms = ?, "
                + "schedule_stamp = ?, countdown_days = ?, last_check_in = ?, countdown_gifts = ?, winter_gifts = ?, mission_week = ?, "
                + "week_kills = ?, week_fills = ?, total_fills = ?, coupons_3x = ?, coupons_4x = ?, special_gifts = ?, "
                + "updated_at_ms = ? WHERE account_id = ?")) {
            ps.setLong(1, p.joinedAtMs);
            ps.setLong(2, p.scheduleStamp);
            ps.setInt(3, p.countdownDays);
            ps.setInt(4, p.lastCheckIn);
            ps.setString(5, WinterProgress.digits(p.countdownGifts));
            ps.setString(6, WinterProgress.digits(p.winterGifts));
            ps.setInt(7, p.missionWeek);
            ps.setInt(8, p.weekKills);
            ps.setInt(9, p.weekFills);
            ps.setInt(10, p.totalFills);
            ps.setInt(11, p.coupons3x);
            ps.setInt(12, p.coupons4x);
            ps.setInt(13, p.specialGifts);
            ps.setLong(14, nowMs);
            ps.setInt(15, p.accountId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Account " + p.accountId + " has no Winter Countdown row");
            }
        }
    }

    /** @return whether the account had a row */
    public static boolean delete(Connection con, int accountId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE account_id = ?")) {
            ps.setInt(1, accountId);
            return ps.executeUpdate() == 1;
        }
    }

    private static WinterProgress progress(ResultSet rs) throws SQLException {
        WinterProgress p = new WinterProgress(rs.getInt(1), rs.getLong(2));
        p.scheduleStamp = rs.getLong(3);
        p.countdownDays = rs.getInt(4);
        p.lastCheckIn = rs.getInt(5);
        WinterProgress.readDigits(rs.getString(6), p.countdownGifts);
        WinterProgress.readDigits(rs.getString(7), p.winterGifts);
        p.missionWeek = rs.getInt(8);
        p.weekKills = rs.getInt(9);
        p.weekFills = rs.getInt(10);
        p.totalFills = rs.getInt(11);
        p.coupons3x = rs.getInt(12);
        p.coupons4x = rs.getInt(13);
        p.specialGifts = rs.getInt(14);
        return p;
    }
}
