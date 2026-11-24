package net.swordie.ms.eventlist;

import java.util.Arrays;

/** One account's Winter Countdown progress, as its row holds it (WinterCountdownStore). */
public final class WinterProgress {
    public static final int GIFTS = 15;
    public static final int LOCKED = 0, CAN_CLAIM = 1, CLAIMED = 2;

    final int accountId;
    long joinedAtMs;
    /** the schedule this progress belongs to ({@link WinterSchedule#stamp}) */
    long scheduleStamp;
    int countdownDays;
    /** yyyyMMdd of the last check-in without the Winter Pass, 0 for none */
    int lastCheckIn;
    final int[] countdownGifts = new int[GIFTS];
    final int[] winterGifts = new int[GIFTS];
    /** yyyyMMdd of the Thursday the mission's week started */
    int missionWeek;
    int weekKills;
    int weekFills;
    int totalFills;
    int coupons3x;
    int coupons4x;
    int specialGifts;

    WinterProgress(int accountId, long joinedAtMs) {
        this.accountId = accountId;
        this.joinedAtMs = joinedAtMs;
    }

    /**
     * A row made for another run of the event (the world's start or D-day moved) starts over: every count and gift
     * state is cleared, the join time kept. @return whether it was cleared
     */
    boolean startOverFor(long stamp) {
        if (scheduleStamp == stamp) {
            return false;
        }
        scheduleStamp = stamp;
        countdownDays = 0;
        lastCheckIn = 0;
        Arrays.fill(countdownGifts, LOCKED);
        Arrays.fill(winterGifts, LOCKED);
        missionWeek = 0;
        weekKills = 0;
        weekFills = 0;
        totalFills = 0;
        coupons3x = 0;
        coupons4x = 0;
        specialGifts = 0;
        return true;
    }

    WinterProgress copy() {
        WinterProgress p = new WinterProgress(accountId, joinedAtMs);
        p.scheduleStamp = scheduleStamp;
        p.countdownDays = countdownDays;
        p.lastCheckIn = lastCheckIn;
        System.arraycopy(countdownGifts, 0, p.countdownGifts, 0, GIFTS);
        System.arraycopy(winterGifts, 0, p.winterGifts, 0, GIFTS);
        p.missionWeek = missionWeek;
        p.weekKills = weekKills;
        p.weekFills = weekFills;
        p.totalFills = totalFills;
        p.coupons3x = coupons3x;
        p.coupons4x = coupons4x;
        p.specialGifts = specialGifts;
        return p;
    }

    /** @param gift 1-15 */
    public int gift(boolean countdown, int gift) {
        return (countdown ? countdownGifts : winterGifts)[gift - 1];
    }

    void setGift(boolean countdown, int gift, int state) {
        (countdown ? countdownGifts : winterGifts)[gift - 1] = state;
    }

    /** @return how many Winter Gifts are unlocked or claimed */
    int unlockedWinterGifts() {
        return (int) Arrays.stream(winterGifts).filter(s -> s >= CAN_CLAIM).count();
    }

    public int accountId() {
        return accountId;
    }

    public int countdownDays() {
        return countdownDays;
    }

    public int weekKills() {
        return weekKills;
    }

    public int weekFills() {
        return weekFills;
    }

    public int totalFills() {
        return totalFills;
    }

    public int coupons3x() {
        return coupons3x;
    }

    public int coupons4x() {
        return coupons4x;
    }

    public int specialGifts() {
        return specialGifts;
    }

    static String digits(int[] states) {
        StringBuilder sb = new StringBuilder(GIFTS);
        for (int s : states) {
            sb.append((char) ('0' + s));
        }
        return sb.toString();
    }

    static void readDigits(String text, int[] into) {
        for (int i = 0; i < GIFTS; i++) {
            char c = text != null && i < text.length() ? text.charAt(i) : '0';
            into[i] = c >= '0' && c <= '0' + CLAIMED ? c - '0' : LOCKED;
        }
    }
}
