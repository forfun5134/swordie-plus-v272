package net.swordie.ms.client.jobs.shine;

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

/**
 * Empowered Ray and Enhanced Boom take no SP (String.wz "Unaffected by SP. Instead this skill is based on the skill
 * level of Stellar Enhancement II"; the client reads their level from Stellar Enhancement II, 0x140bd8860). SP that
 * auto-assign put into them before goes back to the 4th job once.
 */
public class SiaEnhancedSkillsSpTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int FOURTH = 4;

    private static Char sia() {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(18212);
        chr.setAccount(new Account(18213, WorldId.Bera.getVal()));
        chr.setSkills(new HashSet<>());
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(18212);
        cs.setLevel(150);
        for (int job : new int[]{18200, 18210, 18211, 18212}) {
            for (Skill s : SkillData.getSkillsByJob((short) job)) {
                s.setCurrentLevel(0);
                chr.getSkills().add(s);
            }
        }
        return chr;
    }

    private static int fourthJobSp(Char chr) {
        return chr.getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel((byte) FOURTH);
    }

    @Test
    public void theirLevelIsStellarEnhancementIIs() {
        assertEquals(SiaAstelle.STELLAR_ENHANCEMENT_II, SkillConstants.getLevelSourceSkill(SiaAstelle.EMPOWERED_RAY));
        assertEquals(SiaAstelle.STELLAR_ENHANCEMENT_II, SkillConstants.getLevelSourceSkill(SiaAstelle.ENHANCED_BOOM));
        assertEquals(SiaAstelle.STELLAR_ENHANCEMENT_II, SkillConstants.getOriginalSkillForSlv(SiaAstelle.EMPOWERED_RAY));
        assertEquals(0, SkillConstants.getLevelSourceSkill(SiaAstelle.STELLAR_ENHANCEMENT_II));
    }

    @Test
    public void spPutIntoThemComesBackOnce() {
        GameDataAssume.skills();
        Char chr = sia();
        chr.getSkill(SiaAstelle.STELLAR_ENHANCEMENT_II).setCurrentLevel(30);
        chr.getSkill(SiaAstelle.EMPOWERED_RAY).setCurrentLevel(30); // what auto-assign spent
        chr.getSkill(SiaAstelle.ENHANCED_BOOM).setCurrentLevel(30);

        SiaAstelle.syncEnhancedSkills(chr);
        assertEquals(60, fourthJobSp(chr));
        assertEquals(30, chr.getSkill(SiaAstelle.EMPOWERED_RAY).getCurrentLevel());

        chr.getSkill(SiaAstelle.STELLAR_ENHANCEMENT_II).setCurrentLevel(12);
        SiaAstelle.syncEnhancedSkills(chr); // the next login: no second refund
        assertEquals(60, fourthJobSp(chr));
        assertEquals(12, chr.getSkill(SiaAstelle.EMPOWERED_RAY).getCurrentLevel());
        assertEquals(12, chr.getSkill(SiaAstelle.ENHANCED_BOOM).getCurrentLevel());
    }

    @Test
    public void theyTakeNoSpFromTheFourthJob() {
        GameDataAssume.skills();
        Char chr = sia();
        for (Skill s : chr.getSpSkillsForJobLevel(FOURTH)) {
            assertFalse(String.valueOf(s.getSkillId()), SkillConstants.getLevelSourceSkill(s.getSkillId()) != 0);
        }
        assertEquals(true, chr.getSpSkillsForJobLevel(FOURTH).stream()
                .anyMatch(s -> s.getSkillId() == SiaAstelle.STELLAR_ENHANCEMENT_II));
    }
}
