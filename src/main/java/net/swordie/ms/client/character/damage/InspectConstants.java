package net.swordie.ms.client.character.damage;

import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair;
import net.swordie.ms.client.jobs.adventurer.thief.NightLord;
import net.swordie.ms.client.jobs.anima.Lara;

public class InspectConstants {

    public static boolean isSkipRangeSkill(int skillId) {
        return skillId == BowMaster.ARROW_PLATTER
                || skillId == NightLord.DARK_LORDS_OMEN // hits from the scroll, not the player
                || skillId == Corsair.ALL_ABOARD_SHOT_HIT // hits where the sharpshooter's shot lands, not around the player
                // Sunrise Well's volcanic bombs hit where they fall over the lava pool, not around the player
                || skillId == Lara.ERUPTION_SUNRISE_WELL_ACTIVE_3
                || skillId == Lara.ERUPTION_SUNRISE_WELL_UPGRADE_4_ACTIVE_3
                || skillId == Lara.HEXA_ERUPTION_SUNRISE_WELL_ATOM
                // the eruption spirits' surges hit around the spirit on its vein (client 0x14121FE70 maps them)
                || skillId == Lara.ERUPTION_HEAVING_RIVER_ACTIVE_2
                || skillId == Lara.ERUPTION_WHIRLWIND_ACTIVE_2
                || skillId == Lara.ERUPTION_HEAVING_RIVER_UPGRADE_4_ACTIVE_2
                || skillId == Lara.ERUPTION_WHIRLWIND_UPGRADE_4_ACTIVE_2
                || skillId == Lara.HEXA_ERUPTION_HEAVING_RIVER_SURGE
                || skillId == Lara.HEXA_ERUPTION_WHIRLWIND_SURGE;
    }

}
