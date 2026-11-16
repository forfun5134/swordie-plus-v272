package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.flora.Ark;
import net.swordie.ms.client.jobs.resistance.WildHunter;
import org.junit.Assert;
import org.junit.Test;

/** keydown-skills.tsv behind SkillConstants.isKeyDownSkill */
public class KeyDownSkillsTest {

    @Test
    public void heldSkillsAreKeyDown() {
        Assert.assertTrue(SkillConstants.isKeyDownSkill(BowMaster.HURRICANE));
        Assert.assertTrue(SkillConstants.isKeyDownSkill(Ark.ENDLESS_AGONY));
        Assert.assertTrue(SkillConstants.isKeyDownSkill(WildHunter.WILD_ARROW_BLAST_OVERDRIVE));
    }

    @Test
    public void otherSkillsAreNot() {
        Assert.assertFalse(SkillConstants.isKeyDownSkill(0));
        Assert.assertFalse(SkillConstants.isKeyDownSkill(Ark.BASIC_CHARGE_DRIVE_ATTACK));
        // v265 key-down ids that lost their key-down data in v271
        Assert.assertFalse(SkillConstants.isKeyDownSkill(1311011));
        Assert.assertFalse(SkillConstants.isKeyDownSkill(400051024));
    }
}
