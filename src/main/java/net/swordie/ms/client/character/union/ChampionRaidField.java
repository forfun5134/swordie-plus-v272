package net.swordie.ms.client.character.union;

import net.swordie.ms.connection.OutPacket;

/** The Champion raid field's stage and score (CHAMPION_RAID_FIELD). */
public class ChampionRaidField {

    private final ChampionRaidFieldType type;
    private int arg1, arg2, arg3;

    private ChampionRaidField(ChampionRaidFieldType type) {
        this.type = type;
    }

    /** @param element 0 acid, 1 frozen, 2 flame */
    public static ChampionRaidField stage(int element, int stage) {
        ChampionRaidField f = new ChampionRaidField(ChampionRaidFieldType.Stage);
        f.arg1 = element;
        f.arg2 = stage;
        return f;
    }

    public static ChampionRaidField progress(int stage, int score, int mission) {
        ChampionRaidField f = new ChampionRaidField(ChampionRaidFieldType.Progress);
        f.arg1 = stage;
        f.arg2 = score;
        f.arg3 = mission;
        return f;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        switch (type) {
            case Stage:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(0); // GMS sends 0
                break;
            case Progress:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(arg3);
                break;
        }
    }
}
