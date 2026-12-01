package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ClassQuestSetupModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Mihile's Lv. 120 Trails of the Wind/Flame/Lightning/Dark quests (36643-36646) have empty Quest.wz Act nodes; GMS
 * end scripts level Mihile's Noble Mind (50000202) to 1, 2, 4, and 6.
 */
public class MihileNobleMindTest {
    private static final int TRAILS_OF_THE_WIND = 36643;
    private static final int TRAILS_OF_THE_FLAME = 36644;
    private static final int TRAILS_OF_THE_LIGHTNING = 36645;
    private static final int TRAILS_OF_THE_DARK = 36646;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Char player(int job, int level, List<OutPacket> sent) {
        Char base = WorldTestUtil.player(WorldType.Normal);
        World world = base.getWorld();
        Char chr = new Char() {
            @Override public World getWorld() { return world; }
            @Override public void write(OutPacket outPacket) {
                if (sent != null) {
                    sent.add(outPacket);
                }
            }
        };
        chr.setAvatarData(base.getAvatarData());
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(base.getId());
        chr.setAccount(base.getAccount());
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.getAvatarData().getCharacterStat().setJob(job);
        chr.getAvatarData().getCharacterStat().setLevel(level);
        return chr;
    }

    private static void markCompleted(Char chr, int questId) {
        Quest q = QuestData.createQuestFromId(questId);
        if (q == null) {
            q = new Quest(questId, QuestStatus.Completed);
        }
        q.setStatus(QuestStatus.Completed);
        chr.getQuestManager().getQuests().put(questId, q);
    }

    @Test
    public void completingTrailsQuestsLevelsMihileNobleMind() {
        GameDataAssume.dats();
        List<OutPacket> sent = new ArrayList<>();
        Char mihile = player(5112, 120, sent);

        int[][] expected = {
                {TRAILS_OF_THE_WIND, 1},
                {TRAILS_OF_THE_FLAME, 2},
                {TRAILS_OF_THE_LIGHTNING, 4},
                {TRAILS_OF_THE_DARK, 6},
        };
        for (int[] step : expected) {
            sent.clear();
            assertTrue("complete " + step[0], mihile.getQuestManager().completeQuest(step[0]));
            Skill nm = mihile.getSkill(Mihile.NOBLE_MIND);
            assertNotNull("Noble Mind after quest " + step[0], nm);
            assertEquals("Noble Mind level after quest " + step[0], step[1], nm.getCurrentLevel());
            assertEquals("Noble Mind master level after quest " + step[0], 6, nm.getMasterLevel());
            assertTrue("sent CHANGE_SKILL_RECORD_RESULT for quest " + step[0],
                    sent.stream().anyMatch(p -> p.getHeader() == OutHeader.CHANGE_SKILL_RECORD_RESULT.getValue()));
        }
    }

    @Test
    public void loginRepairsMihileWhoAlreadyCompletedTrailsQuests() {
        GameDataAssume.dats();
        Char mihile = player(5112, 150, new ArrayList<>());
        markCompleted(mihile, TRAILS_OF_THE_WIND);
        markCompleted(mihile, TRAILS_OF_THE_FLAME);
        markCompleted(mihile, TRAILS_OF_THE_LIGHTNING);
        markCompleted(mihile, TRAILS_OF_THE_DARK);

        mihile.initNobleMind();

        Skill nm = mihile.getSkill(Mihile.NOBLE_MIND);
        assertNotNull("repaired Noble Mind", nm);
        assertEquals(6, nm.getCurrentLevel());
        assertEquals(6, nm.getMasterLevel());
    }

    @Test
    public void syncDoesNotLowerExistingHigherNobleMindLevel() {
        GameDataAssume.dats();
        Char mihile = player(5112, 150, new ArrayList<>());
        mihile.addSkill(Mihile.NOBLE_MIND, 6, 6);
        markCompleted(mihile, TRAILS_OF_THE_WIND);

        mihile.initNobleMind();
        ClassQuestSetupModule.onQuestCompleted(mihile, TRAILS_OF_THE_WIND);

        assertEquals(6, mihile.getSkillLevel(Mihile.NOBLE_MIND));
    }

    @Test
    public void nonMihileDoesNotReceiveMihileNobleMind() {
        GameDataAssume.dats();
        Char dawnWarrior = player(1112, 150, new ArrayList<>());
        markCompleted(dawnWarrior, TRAILS_OF_THE_DARK);

        ClassQuestSetupModule.onQuestCompleted(dawnWarrior, TRAILS_OF_THE_DARK);

        assertNull(dawnWarrior.getSkill(Mihile.NOBLE_MIND));
    }

    @Test
    public void mihileNobleMindRaisesEmpressBlessingTo30ForOtherAccountCharacters() {
        GameDataAssume.dats();
        Char mihile = player(5112, 150, new ArrayList<>());
        mihile.setId(501);
        mihile.getAvatarData().getCharacterStat().setName("MihileMain");
        mihile.getQuestManager().completeQuest(TRAILS_OF_THE_DARK);

        Char mule = WorldTestUtil.player(mihile.getWorld());
        mule.setId(502);
        mule.setAccount(mihile.getAccount());
        mule.setSkills(ConcurrentHashMap.newKeySet());
        mule.getAvatarData().getCharacterStat().setName("MuleChar");
        mule.getAvatarData().getCharacterStat().setJob(112);
        mule.getAvatarData().getCharacterStat().setLevel(100);
        mihile.getAccount().addCharacter(mihile);
        mihile.getAccount().addCharacter(mule);

        mule.initBlessingSkills();

        int empressId = SkillConstants.getEmpressBlessingByJob(mule.getJob());
        assertEquals(30, mule.getSkillLevel(empressId));
    }
}
