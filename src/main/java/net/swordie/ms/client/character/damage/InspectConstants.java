package net.swordie.ms.client.character.damage;

import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair;
import net.swordie.ms.client.jobs.adventurer.thief.NightLord;

public class InspectConstants {

    public static boolean isSkipRangeSkill(int skillId) {
        return skillId == BowMaster.ARROW_PLATTER
                || skillId == NightLord.DARK_LORDS_OMEN // hits from the scroll, not the player
                || skillId == Corsair.ALL_ABOARD_SHOT_HIT; // hits where the sharpshooter's shot lands, not around the player
    }

}
