package net.swordie.ms.client.character.items

import net.swordie.ms.enums.FlameStat

/**
 * Contributed by Arixal (from GitLab).
 *
 * Bonus stat (flame) rules that don't depend on game data, from the MapleStory Wiki's Bonus Stats pages. Kept apart from
 * ItemConstants, which reads the database as it loads.
 */
object FlameRules {

    private const val BOSS_DAMAGE_MIN_WEAPON_LEVEL = 90
    private const val ALL_STATS_MIN_ARMOR_LEVEL = 70
    private const val LEVEL_REDUCTION_MIN_LEVEL = 5 // lower would overflow

    private val FLAMEABLE_EXCEPTIONS: Set<Int> = setOf(
        1152155, // Scarlet Shoulder
        1143471, // Immortal Legacy
        1202287, // Ancient Slate Replica
    )

    /**
     * @param weapon     whether the equip is a weapon; anything else counts as armor (accessories too)
     * @param equipLevel the equip's required level
     * @return whether the equip can roll this bonus stat line
     */
    @JvmStatic
    fun canRoll(line: FlameStat, weapon: Boolean, equipLevel: Int): Boolean =
        when (line) {
            FlameStat.Speed, FlameStat.Jump -> !weapon
            FlameStat.Damage -> weapon
            FlameStat.BossDamage -> weapon && equipLevel >= BOSS_DAMAGE_MIN_WEAPON_LEVEL
            FlameStat.AllStats -> weapon || equipLevel >= ALL_STATS_MIN_ARMOR_LEVEL
            FlameStat.LevelReduction -> equipLevel >= LEVEL_REDUCTION_MIN_LEVEL
            else -> true
        }

    /** @return whether this item can have bonus stats although its equipment type can't */
    @JvmStatic
    fun isFlameableException(itemId: Int): Boolean = FLAMEABLE_EXCEPTIONS.contains(itemId)
}
