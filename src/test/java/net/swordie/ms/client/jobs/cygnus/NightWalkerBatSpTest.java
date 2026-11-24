package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Night Walker's Shadow Bat attacks (14000028, 14000029: Skill.wz info/invisible, in Shadow Bat's psdSkill) take no SP
 * and have Shadow Bat's level. Auto-Assign spent 20 SP on each before, so a story-skipped Night Walker came out of the
 * 1st job with its visible skills far from max; that SP goes back to the 1st job once.
 */
public class NightWalkerBatSpTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int FIRST = 1;

    private static Char nightWalker() {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(14100);
        chr.setAccount(new Account(14101, WorldId.Bera.getVal()));
        chr.setSkills(new HashSet<>());
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(1410);
        cs.setLevel(30);
        for (int job : new int[]{1400, 1410}) {
            for (Skill s : SkillData.getSkillsByJob((short) job)) {
                s.setCurrentLevel(0);
                chr.getSkills().add(s);
            }
        }
        return chr;
    }

    private static int firstJobSp(Char chr) {
        return chr.getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel((byte) FIRST);
    }

    @Test
    public void theBatAttacksHaveShadowBatsLevel() {
        assertEquals(NightWalker.SHADOW_BAT, SkillConstants.getLevelSourceSkill(NightWalker.SHADOW_BAT_ATOM));
        assertEquals(NightWalker.SHADOW_BAT, SkillConstants.getLevelSourceSkill(NightWalker.SHADOW_BAT_FROM_MOB_ATOM));
        assertEquals(NightWalker.SHADOW_BAT, SkillConstants.getOriginalSkillForSlv(NightWalker.SHADOW_BAT_ATOM));
        assertEquals(0, SkillConstants.getLevelSourceSkill(NightWalker.SHADOW_BAT));
    }

    @Test
    public void theyTakeNoSpFromTheFirstJob() {
        GameDataAssume.skills();
        Char chr = nightWalker();
        for (Skill s : chr.getSpSkillsForJobLevel(FIRST)) {
            assertFalse(String.valueOf(s.getSkillId()), SkillConstants.getLevelSourceSkill(s.getSkillId()) != 0);
        }
        assertTrue(chr.getSpSkillsForJobLevel(FIRST).stream().anyMatch(s -> s.getSkillId() == NightWalker.SHADOW_BAT));
    }

    @Test
    public void spPutIntoThemComesBackOnce() {
        GameDataAssume.skills();
        Char chr = nightWalker();
        chr.getSkill(NightWalker.SHADOW_BAT).setCurrentLevel(1);
        chr.getSkill(NightWalker.SHADOW_BAT_ATOM).setCurrentLevel(20); // what Auto-Assign spent
        chr.getSkill(NightWalker.SHADOW_BAT_FROM_MOB_ATOM).setCurrentLevel(20);

        NightWalker.syncBatAttacks(chr);
        assertEquals(40, firstJobSp(chr));
        assertEquals(1, chr.getSkill(NightWalker.SHADOW_BAT_ATOM).getCurrentLevel());

        chr.getSkill(NightWalker.SHADOW_BAT).setCurrentLevel(20);
        NightWalker.syncBatAttacks(chr); // the next login: no second refund
        assertEquals(40, firstJobSp(chr));
        assertEquals(20, chr.getSkill(NightWalker.SHADOW_BAT_ATOM).getCurrentLevel());
        assertEquals(20, chr.getSkill(NightWalker.SHADOW_BAT_FROM_MOB_ATOM).getCurrentLevel());
    }
}
