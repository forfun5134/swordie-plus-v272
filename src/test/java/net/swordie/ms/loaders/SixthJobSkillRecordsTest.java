package net.swordie.ms.loaders;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * GMS v272 skill records of 6th job characters (Ren at 290 with 17 HEXA skills, Hayato, Mercedes, Pathfinder, Lynn,
 * Erel Light): every skill a HEXA node names is listed, and no invisible skill of a class's own 6th job file that no node
 * names is, though the client casts them (Ren's Raining Blossoms at its node's level). Hero's Final Blade is one of them.
 */
public class SixthJobSkillRecordsTest {
    private static final int REN_PLUM_BLOSSOM_SWORD = 161140007;
    private static final int REN_RAINING_BLOSSOMS = 161141008;
    private static final int REN_BURROWING_EARTH = 161141011;
    private static final int REN_YEARS_UNCOUNTED_FOLLOW_UP = 161141012;
    private static final int REN_HEARTS_UNITED = 161141013;
    private static final int REN_WISH_UNENDING_SWORD = 161141002;
    private static final int HAYATO_AFTERIMAGE_SLASH = 41141001;
    private static final int HAYATO_AFTERIMAGE_RETURN = 41141002;
    private static final int HAYATO_AFTERIMAGE_BURST = 41141003;
    /** Skill.wz 50000.img, invisible, no node names it, still listed at level 1 for Erel Light: not a class's own file */
    private static final int SHARED_SIXTH_JOB_SKILL = 500001144;
    private static final byte NO_CHANGE_POINT = 0;
    private static final int MAX_NODE_LEVEL = 30;

    @Before
    public void v272Data() {
        GameDataAssume.wz();
        Assume.assumeFalse(HexaCoreData.getSkillCores().isEmpty());
    }

    @Test
    public void finalBladeIsLeftOutHexaBeamBladeIsListed() {
        assertTrue(SkillData.isLeftOutOfSkillRecords(Hero.FINAL_BLADE));
        assertFalse(SkillData.isLeftOutOfSkillRecords(Hero.HEXA_BEAM_BLADE));
    }

    @Test
    public void otherClassesUnnamedInvisibleSixthJobSkillsAreLeftOut() {
        for (int skillId : List.of(REN_RAINING_BLOSSOMS, REN_BURROWING_EARTH, REN_YEARS_UNCOUNTED_FOLLOW_UP,
                REN_HEARTS_UNITED, HAYATO_AFTERIMAGE_RETURN, HAYATO_AFTERIMAGE_BURST)) {
            assertTrue(String.valueOf(skillId), SkillData.isLeftOutOfSkillRecords(skillId));
        }
    }

    @Test
    public void nodeSkillsAndSharedSixthJobSkillsStayListed() {
        for (int skillId : List.of(REN_PLUM_BLOSSOM_SWORD, REN_WISH_UNENDING_SWORD, HAYATO_AFTERIMAGE_SLASH,
                SHARED_SIXTH_JOB_SKILL)) {
            assertFalse(String.valueOf(skillId), SkillData.isLeftOutOfSkillRecords(skillId));
        }
    }

    @Test
    public void skillRecordResultCarriesBeamBladeNotFinalBlade() {
        byte[] data = WvsContext.changeSkillRecordResult(List.of(nodeSkill(Hero.HEXA_BEAM_BLADE),
                nodeSkill(Hero.FINAL_BLADE)), NO_CHANGE_POINT).getData();

        assertTrue(contains(data, Hero.HEXA_BEAM_BLADE));
        assertFalse(contains(data, Hero.FINAL_BLADE));
    }

    private static Skill nodeSkill(int skillId) {
        Skill skill = new Skill();
        skill.setSkillId(skillId);
        skill.setCurrentLevel(MAX_NODE_LEVEL);
        skill.setMasterLevel(MAX_NODE_LEVEL);
        return skill;
    }

    private static boolean contains(byte[] data, int value) {
        byte[] le = ByteBuffer.allocate(Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array();
        outer:
        for (int i = 0; i + le.length <= data.length; i++) {
            for (int j = 0; j < le.length; j++) {
                if (data[i + j] != le[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }
}
