package net.swordie.ms.client.character.union

/**
 * UNION_CHAMPION_RAID_RESULT types (client 0x1421e6fe0).
 */
enum class ChampionRaidResultType(val `val`: Int) {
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

    fun getVal(): Int = `val`
}
