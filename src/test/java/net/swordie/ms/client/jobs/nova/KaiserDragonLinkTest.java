package net.swordie.ms.client.jobs.nova;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashSet;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Dragon Link (60001225) had a blank tooltip (#bug-reports): v272 keeps it in Skill.wz as invisible with no String.wz
 * text. A Kaiser isn't given it any more, and one that has it loses it.
 */
public class KaiserDragonLinkTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    private static final short KAISER_4TH_JOB = 6112;

    private Char aKaiser() {
        GameDataAssume.skills();
        Char chr = MockUtil.createChar();
        chr.setId(8406); // addSkill skips a character with no id
        chr.setSkills(new HashSet<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setJob(KAISER_4TH_JOB);
        return chr;
    }

    @Test
    public void aKaiserIsNotGivenDragonLink() {
        Char chr = aKaiser();
        new Kaiser(chr);
        assertNull(chr.getSkill(Kaiser.DRAGON_LINK));
        assertNotNull("the other added skills still come", chr.getSkill(Kaiser.REALIGN_ATTACKER_MODE));
    }

    @Test
    public void aKaiserThatHasDragonLinkLosesIt() {
        Char chr = aKaiser();
        Skill dragonLink = SkillData.getSkillDeepCopyById(Kaiser.DRAGON_LINK);
        assertNotNull("Skill.wz still has 60001225", dragonLink);
        dragonLink.setCurrentLevel(1);
        chr.addSkill(dragonLink);
        assertTrue("it was there before", chr.hasSkill(Kaiser.DRAGON_LINK));

        new Kaiser(chr);

        assertNull(chr.getSkill(Kaiser.DRAGON_LINK));
        assertFalse(Kaiser.removeDragonLink(chr)); // nothing left to remove
    }

    @Test
    public void anotherJobKeepsItsSkills() {
        Char chr = aKaiser();
        chr.getAvatarData().getCharacterStat().setJob(100); // not a Kaiser: the handler gives and takes nothing
        Skill dragonLink = SkillData.getSkillDeepCopyById(Kaiser.DRAGON_LINK);
        dragonLink.setCurrentLevel(1);
        chr.addSkill(dragonLink);
        new Kaiser(chr);
        assertTrue(chr.hasSkill(Kaiser.DRAGON_LINK));
    }
}
