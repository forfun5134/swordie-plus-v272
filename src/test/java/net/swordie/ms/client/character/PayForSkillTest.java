package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;

/** A cast pays MP and cooldown together: a cast refused for MP starts no cooldown. */
public class PayForSkillTest {

    /** Skill.wz 1121054 level 1: mpCon 300 */
    private static final int CRY_VALHALLA_MP = 300;
    private static final int PLENTY_OF_MP = 1000;

    private Char chr;

    @Before
    public void aHeroWithCryValhalla() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public void setStatAndSendPacket(Stat charStat, int value) {
                setStat(charStat, value);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setJobHandler(new Hero(chr));
        chr.getAvatarData().getCharacterStat().setJob(JobConstants.JobEnum.HERO.getJobId());
        Skill skill = SkillData.getSkillDeepCopyById(Hero.CRY_VALHALLA);
        skill.setCurrentLevel(1);
        chr.getSkills().add(skill);
    }

    private boolean cast() {
        return chr.payForSkill(Hero.CRY_VALHALLA, 1, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
    }

    @Test
    public void aCastWithoutTheMpStartsNoCooldown() {
        chr.setStat(Stat.mp, CRY_VALHALLA_MP - 1);
        Assert.assertFalse(cast());
        Assert.assertEquals(0, chr.getRemainingCoolTime(Hero.CRY_VALHALLA));
        Assert.assertEquals(CRY_VALHALLA_MP - 1, chr.getStat(Stat.mp));
    }

    @Test
    public void aCastWithTheMpPaysBoth() {
        chr.setStat(Stat.mp, PLENTY_OF_MP);
        Assert.assertTrue(cast());
        Assert.assertTrue(chr.getRemainingCoolTime(Hero.CRY_VALHALLA) > 0);
        Assert.assertEquals(PLENTY_OF_MP - CRY_VALHALLA_MP, chr.getStat(Stat.mp));
    }

    @Test
    public void aCastOnCooldownCostsNoMp() {
        chr.setStat(Stat.mp, PLENTY_OF_MP);
        Assert.assertTrue(cast());
        Assert.assertFalse(cast());
        Assert.assertEquals(PLENTY_OF_MP - CRY_VALHALLA_MP, chr.getStat(Stat.mp));
    }
}
