package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.skills.info.SkillInfo;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** Cry Valhalla's sword strikes come from its Skill.wz skillList only, not from common or 5th job skills. */
public class CryValhallaStrikeSkillsTest {

    @Test
    public void onlyTheListedSwordsmanshipSkillsLeaveStrikes() {
        SkillInfo si = new SkillInfo();
        // Skill.wz 114.img 1141006 skillList (first entries)
        si.putSkillList(1, List.of(1121008, 1120017, 1121015, 1101011, 1111010, 1141000));

        Assert.assertTrue(Hero.leavesCryValhallaStrikes(si, 1121008)); // Raging Blow
        Assert.assertFalse(Hero.leavesCryValhallaStrikes(si, 400011125)); // Sword Illusion (5th job)
        Assert.assertFalse(Hero.leavesCryValhallaStrikes(si, 500001002)); // Sol Janus (common)
        Assert.assertFalse(Hero.leavesCryValhallaStrikes(si, Hero.HEXA_CRY_VALHALLA_SPIRIT));
    }
}
