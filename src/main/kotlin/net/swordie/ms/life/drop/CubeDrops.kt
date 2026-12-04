package net.swordie.ms.life.drop

import net.swordie.ms.constants.FeatureValues
import net.swordie.ms.constants.MobConstants
import net.swordie.ms.constants.ServerFeatures.Feature

/**
 * Cubes and Rebirth Flames from monsters, by monster level. Chances are out of 10000 before the drop rate, which
 * multiplies them like any other drop. Ordinary monsters: 1 in 5,000 kills each. Boss clears take their cubes from
 * their drop rows (mob_drops), not from here.
 */
object CubeDrops {
    const val MYSTICAL_CUBE: Int = 2710033
    const val HARD_CUBE: Int = 2710029
    const val SOLID_CUBE: Int = 2710030
    const val POWERFUL_FLAME: Int = 2048716
    const val ETERNAL_FLAME: Int = 2048717

    const val MOB_CHANCE: Int = 2 // hardcode-ok; 0.02%

    /** Mystical below 120, Hard to 199, Solid from 200; 0 below level 30. */
    @JvmStatic
    fun cubeFor(level: Int): Int {
        if (level < 30) {
            return 0
        }
        return if (level < 120) MYSTICAL_CUBE else if (level < 200) HARD_CUBE else SOLID_CUBE
    }

    /** Powerful from 60, Eternal from 160; 0 below 60. */
    @JvmStatic
    fun flameFor(level: Int): Int {
        if (level < 60) {
            return 0
        }
        return if (level < 160) POWERFUL_FLAME else ETERNAL_FLAME
    }

    /** Only ordinary monsters roll cubes and flames; bosses, clears and fight adds use their drop rows. */
    @JvmStatic
    fun rolls(templateId: Int, boss: Boolean, bossFightAdd: Boolean): Boolean =
        !boss && !bossFightAdd && !MobConstants.isBossClearNxMob(templateId)

    /**
     * Adds this kill's cube and flame chances for ordinary monsters; a chance of 0 turns them off.
     *
     * @param settings the settings of the world the kill is in
     */
    @JvmStatic
    fun add(
        drops: MutableSet<DropInfo>,
        templateId: Int,
        level: Int,
        boss: Boolean,
        bossFightAdd: Boolean,
        settings: FeatureValues
    ) {
        val mobChance = settings.getInt(Feature.MOB_CUBE_FLAME_CHANCE)
        if (mobChance <= 0 || !rolls(templateId, boss, bossFightAdd)) {
            return
        }
        val cube = cubeFor(level)
        if (cube != 0) {
            drops.add(DropInfo(cube, mobChance, 1, 1))
        }
        val flame = flameFor(level)
        if (flame != 0) {
            drops.add(DropInfo(flame, mobChance, 1, 1))
        }
    }
}
