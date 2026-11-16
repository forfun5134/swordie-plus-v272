package net.swordie.ms.client.character.union;

/** CHAMPION_RAID_FIELD types (raid field OnPacket 0x141caab90 -> 0x141caad50). */
public enum ChampionRaidFieldType {
    /** Element, stage and two ints the field stores; makes the stage and squad windows. */
    Stage(0),
    /** Stage, score and mission, stored by the field. */
    Progress(1),
    ;

    private final int val;

    ChampionRaidFieldType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
