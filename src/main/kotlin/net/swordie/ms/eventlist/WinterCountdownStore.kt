package net.swordie.ms.eventlist

import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException

/**
 * The Winter Countdown account rows (V329). Every method works on the caller's connection and transaction; none
 * commits or rolls back.
 */
object WinterCountdownStore {

    const val MIGRATION: String = "V329_Winter_Countdown_Accounts.sql"
    const val TABLE: String = "winter_countdown_accounts"

    private const val COLUMNS = "account_id, joined_at_ms, schedule_stamp, countdown_days, last_check_in, countdown_gifts, " +
        "winter_gifts, mission_week, week_kills, week_fills, total_fills, coupons_3x, coupons_4x, special_gifts"

    /** @return the account's row, locked until the caller's transaction ends with lock; null when it has none */
    @JvmStatic
    @Throws(SQLException::class)
    fun read(con: Connection, accountId: Int, lock: Boolean): WinterProgress? =
        con.prepareStatement(
            "SELECT " + COLUMNS + " FROM " + TABLE + " WHERE account_id = ?" + (if (lock) " FOR UPDATE" else "")
        ).use { ps ->
            ps.setInt(1, accountId)
            ps.executeQuery().use { rs -> if (rs.next()) progress(rs) else null }
        }

    /** Adds the account's row unless it has one. @return whether it was added */
    @JvmStatic
    @Throws(SQLException::class)
    fun join(con: Connection, accountId: Int, stamp: Long, nowMs: Long): Boolean =
        con.prepareStatement(
            "INSERT IGNORE INTO " + TABLE + " (account_id, joined_at_ms, schedule_stamp, updated_at_ms) VALUES (?, ?, ?, ?)"
        ).use { ps ->
            ps.setInt(1, accountId)
            ps.setLong(2, nowMs)
            ps.setLong(3, stamp)
            ps.setLong(4, nowMs)
            ps.executeUpdate() == 1
        }

    @JvmStatic
    @Throws(SQLException::class)
    fun write(con: Connection, p: WinterProgress, nowMs: Long) {
        con.prepareStatement(
            "UPDATE " + TABLE + " SET joined_at_ms = ?, " +
                "schedule_stamp = ?, countdown_days = ?, last_check_in = ?, countdown_gifts = ?, winter_gifts = ?, " +
                "mission_week = ?, week_kills = ?, week_fills = ?, total_fills = ?, coupons_3x = ?, coupons_4x = ?, " +
                "special_gifts = ?, updated_at_ms = ? WHERE account_id = ?"
        ).use { ps ->
            ps.setLong(1, p.joinedAtMs)
            ps.setLong(2, p.scheduleStamp)
            ps.setInt(3, p.daysCounted)
            ps.setInt(4, p.lastCheckIn)
            ps.setString(5, WinterProgress.digits(p.countdownGifts))
            ps.setString(6, WinterProgress.digits(p.winterGifts))
            ps.setInt(7, p.missionWeek)
            ps.setInt(8, p.killsThisWeek)
            ps.setInt(9, p.fillsThisWeek)
            ps.setInt(10, p.fillsTotal)
            ps.setInt(11, p.coupon3Count)
            ps.setInt(12, p.coupon4Count)
            ps.setInt(13, p.specialGiftCount)
            ps.setLong(14, nowMs)
            ps.setInt(15, p.ownerId)
            if (ps.executeUpdate() != 1) {
                throw SQLException("Account " + p.ownerId + " has no Winter Countdown row")
            }
        }
    }

    /** @return whether the account had a row */
    @JvmStatic
    @Throws(SQLException::class)
    fun delete(con: Connection, accountId: Int): Boolean =
        con.prepareStatement("DELETE FROM " + TABLE + " WHERE account_id = ?").use { ps ->
            ps.setInt(1, accountId)
            ps.executeUpdate() == 1
        }

    @Throws(SQLException::class)
    private fun progress(rs: ResultSet): WinterProgress {
        val p = WinterProgress(rs.getInt(1), rs.getLong(2))
        p.scheduleStamp = rs.getLong(3)
        p.daysCounted = rs.getInt(4)
        p.lastCheckIn = rs.getInt(5)
        WinterProgress.readDigits(rs.getString(6), p.countdownGifts)
        WinterProgress.readDigits(rs.getString(7), p.winterGifts)
        p.missionWeek = rs.getInt(8)
        p.killsThisWeek = rs.getInt(9)
        p.fillsThisWeek = rs.getInt(10)
        p.fillsTotal = rs.getInt(11)
        p.coupon3Count = rs.getInt(12)
        p.coupon4Count = rs.getInt(13)
        p.specialGiftCount = rs.getInt(14)
        return p
    }
}
