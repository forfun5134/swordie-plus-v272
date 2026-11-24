package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillCooldownStart;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * GMS starts Dark Omen's cooldown on its key-down start (USER_SKILL_PREPARE_START) and then takes the cast that
 * follows it. The cast was refused by that same cooldown, so Dark Omen without Shadow Bat summoned nothing.
 */
public class DarkOmenPreparedCastTest {

    private Char chr;

    @Before
    public void aNightWalkerWithDarkOmen() {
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
        chr.getAvatarData().getCharacterStat().setJob(1412);
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        Skill omen = SkillData.getSkillDeepCopyById(NightWalker.DARK_OMEN);
        omen.setCurrentLevel(30);
        chr.getSkills().add(omen);
        chr.setJobHandler(new NightWalker(chr));
    }

    private boolean cast() {
        return chr.checkAndSetSkillCooltime(NightWalker.DARK_OMEN, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.SkillUseRequest);
    }

    @Test
    public void theCastAfterItsKeyDownStartIsTaken() {
        assertTrue(chr.startCooldownsOn(NightWalker.DARK_OMEN, SkillCooldownStart.Trigger.prepare));
        assertTrue(chr.hasSkillOnCooldown(NightWalker.DARK_OMEN));
        assertTrue(cast());
    }

    @Test
    public void aSecondCastOnTheSameStartIsRefused() {
        chr.startCooldownsOn(NightWalker.DARK_OMEN, SkillCooldownStart.Trigger.prepare);
        assertTrue(cast());
        assertFalse(cast());
    }

    @Test
    public void aStartDuringTheCooldownLetsNoCastThrough() {
        chr.startCooldownsOn(NightWalker.DARK_OMEN, SkillCooldownStart.Trigger.prepare);
        assertTrue(cast());
        chr.startCooldownsOn(NightWalker.DARK_OMEN, SkillCooldownStart.Trigger.prepare);
        assertFalse(cast());
    }
}
