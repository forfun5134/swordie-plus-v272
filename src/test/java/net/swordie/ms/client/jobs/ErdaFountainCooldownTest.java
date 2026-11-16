package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;

/**
 * Erda Fountain is the id the client casts for Erda Shower while its toggle is on. A character owns only Erda Shower,
 * so the two have one cooldown, kept under Erda Shower's id, and the handler's cooldown check starts it.
 */
public class ErdaFountainCooldownTest {

    private Char chr;

    @Before
    public void aCharacterWhoOwnsErdaShower() {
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
        Skill shower = SkillData.getSkillDeepCopyById(Job.ERDA_SHOWER);
        shower.setCurrentLevel(1);
        chr.getSkills().add(shower);
    }

    private boolean cast(int skillId) {
        return chr.checkAndSetSkillCooltime(skillId, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
    }

    @Test
    public void theFountainUsesTheShowersCooldownId() {
        Assert.assertEquals(Job.ERDA_SHOWER, SkillConstants.getCorrectCooltimeSkillID(Job.ERDA_FOUNTAIN));
    }

    @Test
    public void castingTheFountainStartsTheCooldownInTheHandlerCheck() {
        Assert.assertTrue(cast(Job.ERDA_FOUNTAIN));
        Assert.assertTrue(chr.getRemainingCoolTime(Job.ERDA_SHOWER) > 0);
    }

    @Test
    public void theFountainThenRefusesTheShowerAndItself() {
        Assert.assertTrue(cast(Job.ERDA_FOUNTAIN));
        Assert.assertFalse(cast(Job.ERDA_SHOWER));
        Assert.assertFalse(cast(Job.ERDA_FOUNTAIN));
    }

    @Test
    public void theShowerThenRefusesTheFountain() {
        Assert.assertTrue(cast(Job.ERDA_SHOWER));
        Assert.assertFalse(cast(Job.ERDA_FOUNTAIN));
    }

    @Test
    public void theFountainsSummonHitsAreNotRefusedByTheCooldown() {
        Assert.assertTrue(cast(Job.ERDA_FOUNTAIN));
        AttackInfo summonHit = new AttackInfo();
        summonHit.attackHeader = OutHeader.SUMMONED_ATTACK; // what handleSummonedAttack sets
        Assert.assertTrue(chr.checkAndSetSkillCooltime(Job.ERDA_FOUNTAIN, summonHit, new SkillUseInfo(),
                SkillUseSource.AttackUseRequest));
    }
}
