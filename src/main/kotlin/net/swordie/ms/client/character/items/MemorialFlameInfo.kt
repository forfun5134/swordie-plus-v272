package net.swordie.ms.client.character.items

/**
 * A Black Rebirth Flame result waiting for the player's pick: the equip it was used on and copies holding the new
 * bonus stats (one per reset; a meso reset can roll 3 at once).
 */
class MemorialFlameInfo(
    @JvmField val equip: Equip?,
    results: List<Equip>,
    @JvmField val flameId: Int,
) {

    @JvmField
    val results: List<Equip> = java.util.List.copyOf(results)

    constructor(equip: Equip?, result: Equip, flameId: Int) : this(equip, listOf(result), flameId)

    val result: Equip?
        get() = results[0]

    /** @return the result at the window's pick index, or null */
    fun getResult(pick: Int): Equip? = if (pick >= 0 && pick < results.size) results[pick] else null
}
