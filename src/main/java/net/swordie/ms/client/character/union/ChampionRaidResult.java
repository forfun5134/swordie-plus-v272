package net.swordie.ms.client.character.union;

import net.swordie.ms.connection.OutPacket;

/** The Champion raid's squad window and clocks (UNION_CHAMPION_RAID_RESULT). */
public class ChampionRaidResult {

    private final ChampionRaidResultType type;
    private int arg1, arg2, arg3, arg4;

    private ChampionRaidResult(ChampionRaidResultType type) {
        this.type = type;
    }

    /** The squad window (members from UNION_CHAMPION_INFO). */
    public static ChampionRaidResult open() {
        return new ChampionRaidResult(ChampionRaidResultType.Open);
    }

    /** An int kept by the raid manager; GMS sends 0 before a squad's UNION_CHAMPION_INFO parts. */
    public static ChampionRaidResult reset() {
        return new ChampionRaidResult(ChampionRaidResultType.Reset);
    }

    /** Shows the tag timer from the last config (GMS sends it after each config). */
    public static ChampionRaidResult tagTimer() {
        return new ChampionRaidResult(ChampionRaidResultType.TagTimer);
    }

    /** Client 0x140f52570: frozen non-zero freezes every clock; the tag cooldown in ms. */
    public static ChampionRaidResult config(int playMs, int frozen, int tagCooldownMs, int last) {
        ChampionRaidResult r = new ChampionRaidResult(ChampionRaidResultType.Config);
        r.arg1 = playMs;
        r.arg2 = frozen;
        r.arg3 = tagCooldownMs;
        r.arg4 = last;
        return r;
    }

    /** Swaps the local user to the slot's member (-1: back to the original character, raid over). */
    public static ChampionRaidResult swap(int slot, int swaps) {
        ChampionRaidResult r = new ChampionRaidResult(ChampionRaidResultType.Swap);
        r.arg1 = slot;
        r.arg2 = swaps;
        return r;
    }

    /** The swap is done; the tag cooldown starts. */
    public static ChampionRaidResult swapDone() {
        return new ChampionRaidResult(ChampionRaidResultType.SwapDone);
    }

    /** This slot has no time left. */
    public static ChampionRaidResult timeOver(int slot) {
        ChampionRaidResult r = new ChampionRaidResult(ChampionRaidResultType.TimeOver);
        r.arg1 = slot;
        return r;
    }

    /** The clocks stand still for this long (0 runs them again). */
    public static ChampionRaidResult pause(int ms) {
        ChampionRaidResult r = new ChampionRaidResult(ChampionRaidResultType.Pause);
        r.arg1 = ms;
        return r;
    }

    /** Client 0x1421ed3e0: the member with this character id loses ms of play time (negative adds). */
    public static ChampionRaidResult time(int charId, int ms) {
        ChampionRaidResult r = new ChampionRaidResult(ChampionRaidResultType.Time);
        r.arg1 = charId;
        r.arg2 = ms;
        return r;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        switch (type) {
            case Reset:
                outPacket.encodeInt(0); // GMS sends 0
                break;
            case Config:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(arg3);
                outPacket.encodeInt(arg4);
                break;
            case Swap:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(0); // GMS sends 0
                break;
            case TimeOver:
            case Pause:
                outPacket.encodeInt(arg1);
                break;
            case Time:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                break;
            case Open:
            case TagTimer:
            case SwapDone:
                break;
        }
    }
}
