package net.swordie.ms.client.character.union

/**
 * CHAMPION_RAID_FIELD types (raid field OnPacket 0x141caab90 -> 0x141caad50).
 */
enum class ChampionRaidFieldType(val `val`: Int) {
    /** Element, stage and the stage's start and end score; makes the stage and squad windows. */
    Stage(0),
    /** The mission now on: kind, index in the stage and the score that completes it. */
    Mission(1),
    /** The raid score. */
    Score(2),
    /** A hunt mission's monsters are about to come in. */
    HuntStart(8),
    /** A boss mission's boss came in. */
    BossStart(9),
    /** The spawn points the mission's monsters come in at, in the order they are filled. */
    SpawnPoints(10),
    /** The mission is complete. */
    MissionClear(11),

    ;

    fun getVal(): Int = `val`
}
