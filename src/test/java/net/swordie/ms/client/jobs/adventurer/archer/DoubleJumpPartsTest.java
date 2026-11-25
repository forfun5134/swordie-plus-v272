package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.packet.UserPool;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Bowman and Pathfinder Double Jump: the visible skill (3001007, 3011005) is the only one the character holds; its
 * hidden parts (Skill.wz addAttack: forward, upward 38#38, downward 40#40) take its level in the client (0x14111fb80,
 * read by the skill level getter 0x141182060), and the client casts them at that level. GMS sends no record of them:
 * BowMaster.txt raises 3001007 to 10 at 14:36:18.830 and casts 3000009 at level 10 from 14:41:58.587 with no 3000009
 * record in the log, paying 10 MP a jump (mp 3517, then 3507 at 14:41:59.802).
 */
public class DoubleJumpPartsTest {

    private static final int BOWMAN_DOUBLE_JUMP = 3001007;
    private static final int BOWMAN_UP = 3000008;
    private static final int BOWMAN_FORWARD = 3000009;
    private static final int BOWMAN_DOWN = 3000010;
    private static final int PATHFINDER_DOUBLE_JUMP = 3011005;
    private static final int PATHFINDER_UP = 3011006;
    private static final int PATHFINDER_DOWN = 3011008;
    /** Auto-Assign at Lv. 10 on GMS v272: "Double Jump Level 4" */
    private static final int LEVEL_10_DOUBLE_JUMP = 4;
    private static final int MAX_DOUBLE_JUMP = 10;
    private static final int MP = 1000;
    /** BowMaster.txt 14:41:58.631 mp 3517, 14:41:59.802 mp 3507 */
    private static final int GMS_FORWARD_JUMP_MP = 10;
    /** v272 SKILL_ON_OFF_EFFECT after SKILL_ACTION_TOGGLE: gms-1113-v272-lethe-skip-arcane 2046 Channel 1 (2).txt 20:50:47.894 */
    private static final String GMS_TOGGLE_ON = "89bbc700" + "01" + "08d6d717";
    private static final int GMS_TOGGLE_CHR = 0x00C7BB89;
    private static final int GMS_TOGGLE_SKILL = 400021000;
    private static final int OPCODE_BYTES = 2;

    private Char chr;

    @Before
    public void aCharacter() {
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
        chr.setStat(Stat.mp, MP);
    }

    private void learn(int skillId, int level) {
        boolean pathfinder = skillId == PATHFINDER_DOUBLE_JUMP;
        chr.setJobHandler(pathfinder ? new Pathfinder(chr) : new BowMaster(chr));
        chr.getAvatarData().getCharacterStat().setJob((pathfinder ? JobConstants.JobEnum.PATHFINDER_4
                : JobConstants.JobEnum.BOWMASTER).getJobId());
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        skill.setCurrentLevel(level);
        chr.getSkills().add(skill);
    }

    private int mpOfJump(int hiddenId, int level) {
        int before = chr.getStat(Stat.mp);
        assertTrue(hiddenId + " at level " + level + " is refused",
                chr.payForSkill(hiddenId, level, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest));
        return before - chr.getStat(Stat.mp);
    }

    private static int skillMpCon(int skillId, int level) {
        return SkillData.getSkillInfoById(skillId).getValue(SkillStat.mpCon, level);
    }

    @Test
    public void theBowmansUpwardJumpIsCastAtTheDoubleJumpsLevel() {
        learn(BOWMAN_DOUBLE_JUMP, LEVEL_10_DOUBLE_JUMP);
        assertNull(chr.getSkill(BOWMAN_UP));
        assertEquals(skillMpCon(BOWMAN_UP, LEVEL_10_DOUBLE_JUMP), mpOfJump(BOWMAN_UP, LEVEL_10_DOUBLE_JUMP));
        assertEquals(skillMpCon(BOWMAN_DOWN, LEVEL_10_DOUBLE_JUMP), mpOfJump(BOWMAN_DOWN, LEVEL_10_DOUBLE_JUMP));
    }

    @Test
    public void aMaxedForwardJumpCostsWhatGmsTook() {
        learn(BOWMAN_DOUBLE_JUMP, MAX_DOUBLE_JUMP);
        assertEquals(GMS_FORWARD_JUMP_MP, mpOfJump(BOWMAN_FORWARD, MAX_DOUBLE_JUMP));
    }

    @Test
    public void thePathfindersUpwardJumpIsCastAtTheDoubleJumpsLevel() {
        learn(PATHFINDER_DOUBLE_JUMP, LEVEL_10_DOUBLE_JUMP);
        assertNull(chr.getSkill(PATHFINDER_UP));
        assertEquals(skillMpCon(PATHFINDER_UP, LEVEL_10_DOUBLE_JUMP), mpOfJump(PATHFINDER_UP, LEVEL_10_DOUBLE_JUMP));
        assertEquals(skillMpCon(PATHFINDER_DOWN, LEVEL_10_DOUBLE_JUMP), mpOfJump(PATHFINDER_DOWN, LEVEL_10_DOUBLE_JUMP));
    }

    @Test
    public void bothDoubleJumpsTakeTheActionCustomizationToggle() {
        assertTrue(SkillConstants.isActionToggleSkill(BOWMAN_DOUBLE_JUMP));
        assertTrue(SkillConstants.isActionToggleSkill(PATHFINDER_DOUBLE_JUMP));
        assertEquals(BOWMAN_DOUBLE_JUMP, SkillConstants.getActionToggleBase(BOWMAN_DOUBLE_JUMP));
        assertEquals(PATHFINDER_DOUBLE_JUMP, SkillConstants.getActionToggleBase(PATHFINDER_DOUBLE_JUMP));
    }

    @Test
    public void theToggleAnswerIsGmsV272s() {
        byte[] data = UserPool.skillOnOffEffectOf(GMS_TOGGLE_CHR, GMS_TOGGLE_SKILL, true).getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        assertEquals(GMS_TOGGLE_ON, sb.toString());
    }
}
