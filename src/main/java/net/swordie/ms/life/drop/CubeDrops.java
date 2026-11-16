package net.swordie.ms.life.drop;

import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;

import java.util.Set;

/**
 * Cubes and Rebirth Flames from monsters, by monster level. Chances are out of 10000 before the drop rate, which
 * multiplies them like any other drop. Ordinary monsters: 1 in 5,000 kills each. Boss clears take their cubes from
 * their drop rows (mob_drops), not from here.
 */
public final class CubeDrops {
    public static final int MYSTICAL_CUBE = 2710033;
    public static final int HARD_CUBE = 2710029;
    public static final int SOLID_CUBE = 2710030;
    public static final int POWERFUL_FLAME = 2048716;
    public static final int ETERNAL_FLAME = 2048717;

    public static final int MOB_CHANCE = 2; // hardcode-ok; 0.02%

    private CubeDrops() {
    }

    /** Mystical below 120, Hard to 199, Solid from 200; 0 below level 30. */
    public static int cubeFor(int level) {
        if (level < 30) {
            return 0;
        }
        return level < 120 ? MYSTICAL_CUBE : level < 200 ? HARD_CUBE : SOLID_CUBE;
    }

    /** Powerful from 60, Eternal from 160; 0 below 60. */
    public static int flameFor(int level) {
        if (level < 60) {
            return 0;
        }
        return level < 160 ? POWERFUL_FLAME : ETERNAL_FLAME;
    }

    /** Only ordinary monsters roll cubes and flames; bosses, clears and fight adds use their drop rows. */
    public static boolean rolls(int templateId, boolean boss, boolean bossFightAdd) {
        return !boss && !bossFightAdd && !MobConstants.isBossClearNxMob(templateId);
    }

    /**
     * Adds this kill's cube and flame chances for ordinary monsters.
     *
     * @param settings the settings of the world the kill is in
     */
    public static void add(Set<DropInfo> drops, int templateId, int level, boolean boss, boolean bossFightAdd,
                           FeatureValues settings) {
        if (!rolls(templateId, boss, bossFightAdd) || !settings.on(Feature.CUBE_FLAME_DROPS)) {
            return;
        }
        int mobChance = settings.getInt(Feature.MOB_CUBE_FLAME_CHANCE);
        if (mobChance <= 0) {
            return;
        }
        int cube = cubeFor(level);
        if (cube != 0) {
            drops.add(new DropInfo(cube, mobChance, 1, 1));
        }
        int flame = flameFor(level);
        if (flame != 0) {
            drops.add(new DropInfo(flame, mobChance, 1, 1));
        }
    }
}
