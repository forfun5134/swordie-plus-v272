package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/**
 * An Ascent skill whose cooldown starts on its cast (skill-cooldown-start.tsv) is asked about twice per cast: the
 * cooldown check and the cooldown start. Each cast of the boss run takes one use, so all 6thCount casts are free and
 * the next one pays the cooldown, as on GMS.
 */
public class AscentRunUsesCooldownTest {

    private static final int FINAL_REST = 42141501;
    private static final int USES = 3; // Skill.wz 42141501 common/6thCount

    private Char chr;

    @Before
    public void aKannaInABossRun() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setJobHandler(new Kanna(chr));
        Skill ascent = SkillData.getSkillDeepCopyById(FINAL_REST);
        Assert.assertNotNull(ascent);
        ascent.setCurrentLevel(30);
        chr.getSkills().add(ascent);
        chr.getSixthJobState().startRun(chr.getInstance(), Map.of(FINAL_REST, USES));
    }

    private boolean cast() {
        return chr.checkAndSetSkillCooltime(FINAL_REST, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.SkillUseRequest);
    }

    @Test
    public void everyUseOfTheRunIsFreeThenTheCooldownStarts() {
        for (int i = 0; i < USES; i++) {
            Assert.assertTrue("cast " + (i + 1), cast());
            Assert.assertFalse("cast " + (i + 1) + " started the cooldown", chr.hasSkillOnCooldown(FINAL_REST));
        }
        Assert.assertTrue(cast());
        Assert.assertTrue(chr.hasSkillOnCooldown(FINAL_REST));
        Assert.assertFalse(cast());
    }
}
