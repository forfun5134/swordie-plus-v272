package net.swordie.ms.life.drop;

import net.swordie.ms.client.character.skills.Option;

/** Item drop and meso rates one kill rolls with, in percent: 100 rolls every row at its table chance. */
public record KillRates(int drop, int meso) {
    public static final int BASE = 100;
    /** The most a killer's drop-rate stat and drop coupon add together, in percent (GMS: +500%). */
    public static final int DROP_BONUS_CAP = 500;

    public static KillRates of(int killerDropR, int killerMesoR, int dropCoupon, int serverDrop, int serverMeso,
                               double deathDropFactor, Option treasure, double runeCurseRate) {
        int killerDrop = BASE + Math.min(DROP_BONUS_CAP, killerDropR - BASE + (dropCoupon - 1) * BASE);
        killerDrop *= serverDrop;
        killerDrop = (int) (killerDrop * deathDropFactor);
        int killerMeso = killerMesoR * serverMeso;
        int mobDrop = treasure != null ? treasure.yOption : 0;
        int mobMeso = treasure != null ? treasure.zOption : 0;
        return new KillRates((int) ((mobDrop + killerDrop) * runeCurseRate / BASE),
                (int) ((mobMeso + killerMeso) * runeCurseRate / BASE));
    }
}
