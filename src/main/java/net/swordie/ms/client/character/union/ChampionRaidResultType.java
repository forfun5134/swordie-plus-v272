package net.swordie.ms.client.character.union;

/** UNION_CHAMPION_RAID_RESULT types (client 0x1421e6fe0). */
public enum ChampionRaidResultType {
    Open(0),
    Reset(1),
    TagTimer(3),
    Config(4),
    Swap(6),
    SwapDone(7),
    TimeOver(8),
    Pause(9),
    Time(10),
    ;

    private final int val;

    ChampionRaidResultType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
