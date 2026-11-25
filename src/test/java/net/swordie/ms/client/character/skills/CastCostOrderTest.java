package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.jianghu.Lynn;
import net.swordie.ms.client.jobs.sengoku.Hayato;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/** Tyneran Grit (2026-11-11 2356 Channel 1 24:27:20.088): mp, COOLTIME, stat set; Noto (Hayato 4th job skills 13:26:39.313): mp, stat set, COOLTIME. */
public class CastCostOrderTest {

    private static final int TYNERAN_GRIT = 192121041;

    private final List<Integer> sent = new ArrayList<>();

    private Char character() {
        Char chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add((int) outPacket.getHeader());
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setJobHandler(new Ren(chr));
        chr.getAvatarData().getCharacterStat().setJob(JobConstants.JobEnum.LETHE_4.getJobId()); // Tyneran Grit is Lethe's
        return chr;
    }

    private static Char learn(Char chr, int skillId) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        skill.setCurrentLevel(1);
        chr.getSkills().add(skill);
        chr.setStat(Stat.mhp, 50000);
        chr.setStat(Stat.mmp, 50000);
        chr.setStat(Stat.mp, 50000);
        return chr;
    }

    private static int op(OutHeader header) {
        return header.getValue();
    }

    @Test
    public void aCastSendsItsCostBeforeItsCooldown() {
        GameDataAssume.skills();
        Char chr = learn(character(), TYNERAN_GRIT);
        Assert.assertTrue(chr.payForSkill(TYNERAN_GRIT, 1, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest));
        Assert.assertEquals(List.of(op(OutHeader.STAT_CHANGED), op(OutHeader.COOLTIME_SET_MS)), sent);
    }

    @Test
    public void heldCooldownsGoOutWhenReleased() {
        GameDataAssume.skills();
        Char chr = learn(character(), TYNERAN_GRIT);
        Assert.assertTrue(chr.holdCooltimes());
        Assert.assertFalse(chr.holdCooltimes());
        chr.payForSkill(TYNERAN_GRIT, 1, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
        chr.write(new OutPacket(OutHeader.TEMPORARY_STAT_SET));
        chr.releaseCooltimes();
        Assert.assertEquals(List.of(op(OutHeader.STAT_CHANGED), op(OutHeader.TEMPORARY_STAT_SET),
                op(OutHeader.COOLTIME_SET_MS)), sent);
    }

    @Test
    public void sengokuAndLynnClassSkillsSendTheirCooldownLast() {
        Char chr = character();
        Assert.assertTrue(new Hayato(chr).setsCooltimeAfterSkill(41121001));
        Assert.assertTrue(new Hayato(chr).setsCooltimeAfterSkill(Hayato.SHOGETSU_FORM));
        Assert.assertTrue(new Hayato(chr).setsCooltimeAfterSkill(Hayato.HEXA_SHOGETSU_FORM));
        Assert.assertTrue(new Kanna(chr).setsCooltimeAfterSkill(42121053));
        Assert.assertTrue(new Kanna(chr).setsCooltimeAfterSkill(42001003));
        Assert.assertTrue(new Kanna(chr).setsCooltimeAfterSkill(Job.PRINCESS_SAKUNOS_BLESSING));
        Assert.assertTrue(new Lynn(chr).setsCooltimeAfterSkill(172121042));
        Assert.assertTrue(new Lynn(chr).setsCooltimeAfterSkill(Lynn.BEAK_STRIKE));
    }

    @Test
    public void sharedAndSixthJobSkillsKeepTheCooldownFirst() {
        Char chr = character();
        Assert.assertFalse(new Kanna(chr).setsCooltimeAfterSkill(42141501));
        Assert.assertFalse(new Kanna(chr).setsCooltimeAfterSkill(Job.DECENT_HYPER_BODY_V));
        Assert.assertFalse(new Hayato(chr).setsCooltimeAfterSkill(Job.DECENT_HOLY_SYMBOL));
        Assert.assertFalse(new Ren(chr).setsCooltimeAfterSkill(TYNERAN_GRIT));
    }
}
