package net.swordie.ms.eventlist

import java.util.Arrays

/**
 * One account's Winter Countdown progress, as its row holds it (`WinterCountdownStore`).
 *
 * Package-private in the Java; public here, because `WinterCountdownStore` and the tests reach into it. The getters the
 * window, the tests and the launcher read keep their names, as do the gift states.
 */
class WinterProgress constructor(val ownerId: Int, var joinedAtMs: Long) {

    /** the schedule this progress belongs to ([WinterSchedule.stamp]) */
    var scheduleStamp: Long = 0

    var daysCounted: Int = 0

    /** yyyyMMdd of the last check-in without the Winter Pass, 0 for none */
    var lastCheckIn: Int = 0

    val countdownGifts: IntArray = IntArray(GIFTS)
    val winterGifts: IntArray = IntArray(GIFTS)

    /** yyyyMMdd of the Thursday the mission's week started */
    var missionWeek: Int = 0

    var killsThisWeek: Int = 0
    var fillsThisWeek: Int = 0
    var fillsTotal: Int = 0
    var coupon3Count: Int = 0
    var coupon4Count: Int = 0
    var specialGiftCount: Int = 0

    /**
     * A row made for another run of the event (the world's start or D-day moved) starts over: every count and gift
     * state is cleared, the join time kept. @return whether it was cleared
     */
    fun startOverFor(stamp: Long): Boolean {
        if (scheduleStamp == stamp) {
            return false
        }
        scheduleStamp = stamp
        daysCounted = 0
        lastCheckIn = 0
        Arrays.fill(countdownGifts, LOCKED)
        Arrays.fill(winterGifts, LOCKED)
        missionWeek = 0
        killsThisWeek = 0
        fillsThisWeek = 0
        fillsTotal = 0
        coupon3Count = 0
        coupon4Count = 0
        specialGiftCount = 0
        return true
    }

    fun copy(): WinterProgress {
        val p = WinterProgress(ownerId, joinedAtMs)
        p.scheduleStamp = scheduleStamp
        p.daysCounted = daysCounted
        p.lastCheckIn = lastCheckIn
        System.arraycopy(countdownGifts, 0, p.countdownGifts, 0, GIFTS)
        System.arraycopy(winterGifts, 0, p.winterGifts, 0, GIFTS)
        p.missionWeek = missionWeek
        p.killsThisWeek = killsThisWeek
        p.fillsThisWeek = fillsThisWeek
        p.fillsTotal = fillsTotal
        p.coupon3Count = coupon3Count
        p.coupon4Count = coupon4Count
        p.specialGiftCount = specialGiftCount
        return p
    }

    /** @param gift 1-15 */
    fun gift(countdown: Boolean, gift: Int): Int = (if (countdown) countdownGifts else winterGifts)[gift - 1]

    fun setGift(countdown: Boolean, gift: Int, state: Int) {
        (if (countdown) countdownGifts else winterGifts)[gift - 1] = state
    }

    /** @return how many Winter Gifts are unlocked or claimed */
    fun unlockedWinterGifts(): Int = winterGifts.count { it >= CAN_CLAIM }

    fun accountId(): Int = ownerId

    fun countdownDays(): Int = daysCounted

    fun weekKills(): Int = killsThisWeek

    fun weekFills(): Int = fillsThisWeek

    fun totalFills(): Int = fillsTotal

    fun coupons3x(): Int = coupon3Count

    fun coupons4x(): Int = coupon4Count

    fun specialGifts(): Int = specialGiftCount

    companion object {
        const val GIFTS: Int = 15

        const val LOCKED: Int = 0
        const val CAN_CLAIM: Int = 1
        const val CLAIMED: Int = 2

        fun digits(states: IntArray): String {
            val sb = StringBuilder(GIFTS)
            for (s in states) {
                sb.append(('0' + s))
            }
            return sb.toString()
        }

        fun readDigits(text: String?, into: IntArray) {
            for (i in 0 until GIFTS) {
                val c = if (text != null && i < text.length) text[i] else '0'
                into[i] = if (c in '0'..('0' + CLAIMED)) c - '0' else LOCKED
            }
        }
    }
}
