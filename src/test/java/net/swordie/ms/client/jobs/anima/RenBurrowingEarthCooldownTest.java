package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;

/**
 * Burrowing Earth is three skills. A Ren learns 161110007, which has no cooltime; the 20 seconds are on the hidden
 * 161111008, which nobody learns. Whichever of the two a cast comes in as, it starts that cooldown, and the earth
 * shatter (161111011) that follows it isn't refused by it.
 */
public class RenBurrowingEarthCooldownTest {

    private static final int LEARNED = 161110007;
    private static final int COOLDOWN = 161111008;
    private static final int SHATTER = 161111011;
    private static final int COOLDOWN_MS = 20_000;

    private Char chr;

    @Before
    public void aRenWhoLearnedTheVisibleSkill() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0; // no cooldown reductions from gear, Union or the like
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setJobHandler(new Ren(chr));
        Skill learned = SkillData.getSkillDeepCopyById(LEARNED);
        learned.setCurrentLevel(20);
        chr.getSkills().add(learned);
    }

    private boolean attackWith(int skillId) {
        return chr.checkAndSetSkillCooltime(skillId, new AttackInfo(), new SkillUseInfo(), SkillUseSource.AttackUseRequest);
    }

    private void assertOnFullCooldown() {
        long left = chr.getRemainingCoolTime(COOLDOWN);
        Assert.assertTrue("remaining " + left, left > COOLDOWN_MS - 2_000 && left <= COOLDOWN_MS);
    }

    @Test
    public void aCastAsTheLearnedSkillStartsTheCooldownAndTheNextIsRefused() {
        Assert.assertTrue(attackWith(LEARNED));
        assertOnFullCooldown();
        Assert.assertFalse(attackWith(LEARNED));
    }

    @Test
    public void aCastAsTheHiddenSkillStartsTheCooldownAndTheNextIsRefused() {
        Assert.assertTrue(attackWith(COOLDOWN));
        assertOnFullCooldown();
        Assert.assertFalse(attackWith(COOLDOWN));
    }

    @Test
    public void bothIdsShareOneCooldown() {
        Assert.assertTrue(attackWith(LEARNED));
        Assert.assertFalse(attackWith(COOLDOWN));
    }

    @Test
    public void theEarthShatterStillGoesOffDuringTheCooldown() {
        Assert.assertTrue(attackWith(LEARNED));
        Assert.assertTrue(attackWith(SHATTER));
        Assert.assertEquals(SHATTER, SkillConstants.getCorrectCooltimeSkillID(SHATTER));
    }

    @Test
    public void aRenWhoHasNotLearnedItGetsNoCooldownFromIt() {
        chr.getSkills().clear();
        Assert.assertTrue(attackWith(COOLDOWN));
        Assert.assertEquals(0, chr.getRemainingCoolTime(COOLDOWN));
    }
}
