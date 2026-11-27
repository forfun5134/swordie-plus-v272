package net.swordie.ms.client.character.union;

import net.swordie.ms.connection.OutPacket;

import java.util.List;

/** The Champion raid field's stage, missions and score (CHAMPION_RAID_FIELD). */
public class ChampionRaidField {

    private final ChampionRaidFieldType type;
    private int arg1, arg2, arg3, arg4;
    private List<String> names = List.of();

    private ChampionRaidField(ChampionRaidFieldType type) {
        this.type = type;
    }

    /**
     * @param element 0 acid, 1 frozen, 2 flame
     * @param stage   0-5
     */
    public static ChampionRaidField stage(int element, int stage, int startScore, int endScore) {
        ChampionRaidField f = new ChampionRaidField(ChampionRaidFieldType.Stage);
        f.arg1 = element;
        f.arg2 = stage;
        f.arg3 = startScore;
        f.arg4 = endScore;
        return f;
    }

    public static ChampionRaidField mission(ChampionRaidStage.Kind kind, int mission, int goal) {
        ChampionRaidField f = new ChampionRaidField(ChampionRaidFieldType.Mission);
        f.arg1 = kind.getVal();
        f.arg2 = mission;
        f.arg3 = goal;
        return f;
    }

    public static ChampionRaidField score(int score) {
        ChampionRaidField f = new ChampionRaidField(ChampionRaidFieldType.Score);
        f.arg1 = score;
        return f;
    }

    public static ChampionRaidField huntStart() {
        return new ChampionRaidField(ChampionRaidFieldType.HuntStart);
    }

    public static ChampionRaidField bossStart() {
        return new ChampionRaidField(ChampionRaidFieldType.BossStart);
    }

    public static ChampionRaidField spawnPoints(List<String> names) {
        ChampionRaidField f = new ChampionRaidField(ChampionRaidFieldType.SpawnPoints);
        f.names = List.copyOf(names);
        return f;
    }

    public static ChampionRaidField missionClear() {
        return new ChampionRaidField(ChampionRaidFieldType.MissionClear);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        switch (type) {
            case Stage:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(arg3);
                outPacket.encodeInt(arg4);
                break;
            case Mission:
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(arg3);
                break;
            case Score:
                outPacket.encodeInt(arg1);
                break;
            case SpawnPoints:
                outPacket.encodeInt(names.size());
                for (String name : names) {
                    outPacket.encodeString(name);
                }
                break;
            case HuntStart:
            case BossStart:
            case MissionClear:
                break;
        }
    }
}
