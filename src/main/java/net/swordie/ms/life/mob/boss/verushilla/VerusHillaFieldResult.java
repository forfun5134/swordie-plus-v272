package net.swordie.ms.life.mob.boss.verushilla;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.skill.MobSkillID;

import java.util.List;
import java.util.Map;

/** Verus Hilla's field objects: candles, Spirit Stones, the Soul Split hourglass and the Soul Altar. */
public class VerusHillaFieldResult {

    /** Soul Split's level in the hourglass. */
    private static final int SOUL_SPLIT_LEVEL = 1;

    private final VerusHillaFieldType type;
    private int arg1, arg2, arg3;
    private boolean flag;
    private List<Boolean> stones;
    private Map<Integer, Integer> counts;

    private VerusHillaFieldResult(VerusHillaFieldType type) {
        this.type = type;
    }

    /** How many candles there are. */
    public static VerusHillaFieldResult candles(int total) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.Candles);
        r.arg1 = total;
        return r;
    }

    /** How many candles are lit. */
    public static VerusHillaFieldResult litCandles(int lit) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.LitCandles);
        r.arg1 = lit;
        return r;
    }

    /** This player's Spirit Stones: true = green (usable), false = red (taken by a Red Thread), null = gone. */
    public static VerusHillaFieldResult spiritStones(List<Boolean> stones) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.SpiritStones);
        r.stones = stones;
        return r;
    }

    /** The Soul Split hourglass: time until it fills. */
    public static VerusHillaFieldResult hourglass(int millis) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.Hourglass);
        r.arg1 = millis;
        return r;
    }

    /** The Soul Altar appears, needing this many presses of the Interact key. */
    public static VerusHillaFieldResult altarCreate(int x, int y, int taps) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.AltarCreate);
        r.arg1 = x;
        r.arg2 = y;
        r.arg3 = taps;
        return r;
    }

    /** Presses still needed on the Soul Altar. */
    public static VerusHillaFieldResult altarTapsLeft(int taps) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.AltarTapsLeft);
        r.arg1 = taps;
        return r;
    }

    /** The Soul Altar goes (destroyed: the players broke it). */
    public static VerusHillaFieldResult altarRemove(boolean destroyed) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.AltarRemove);
        r.flag = destroyed;
        return r;
    }

    /** Every player's remaining Spirit Stones (character id, count). */
    public static VerusHillaFieldResult deathCounts(Map<Integer, Integer> counts) {
        VerusHillaFieldResult r = new VerusHillaFieldResult(VerusHillaFieldType.DeathCounts);
        r.counts = counts;
        return r;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        switch (type) {
            case Candles:
                outPacket.encodeInt(arg1);
                outPacket.encodeByte(false);
                break;
            case LitCandles:
            case AltarTapsLeft:
                outPacket.encodeInt(arg1);
                break;
            case SpiritStones:
                outPacket.encodeInt(stones.size());
                for (Boolean green : stones) {
                    outPacket.encodeInt(0); // GMS sends 0
                    SkullDeathCountType state = green == null ? SkullDeathCountType.Gone
                            : green ? SkullDeathCountType.Green : SkullDeathCountType.Red;
                    outPacket.encodeByte(state.getVal());
                }
                break;
            case Hourglass:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(MobSkillID.TrueHillaScreenSwipe.getVal()); // Soul Split
                outPacket.encodeInt(SOUL_SPLIT_LEVEL);
                break;
            case AltarCreate:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(arg3);
                break;
            case AltarRemove:
                outPacket.encodeByte(flag);
                break;
            case DeathCounts:
                outPacket.encodeInt(counts.size());
                counts.forEach((chrId, count) -> {
                    outPacket.encodeInt(chrId);
                    outPacket.encodeInt(count);
                });
                break;
        }
    }
}
