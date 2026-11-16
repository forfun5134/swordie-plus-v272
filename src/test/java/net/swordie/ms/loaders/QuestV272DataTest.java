package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.quest.requirement.QuestStartItemRequirement;
import net.swordie.ms.client.character.quest.requirement.QuestStartJobRequirement;
import net.swordie.ms.client.character.quest.requirement.QuestStartRequirement;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The v272 quests and the v272 changes to older quests are read from Quest.wz with no code of their own. */
public class QuestV272DataTest {

    private static final int OPERATION_ULTIMA_START = 103101;
    private static final int GENESIS_PASS_PLUS = 103115;
    private static final int GENESIS_REISSUE = 35668;
    private static final int LETHE_1ST_JOB = 19200;
    private static final int LETHE_6TH_JOB = 19214;
    private static final int SEALED_GENESIS_DOMINIUM = 1216023;
    private static final int GENESIS_DOMINIUM = 1216024;

    @Before
    public void v272Data() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "quests.dat")));
        Assume.assumeTrue("the game data is older than v272", QuestData.getQuestInfoById(OPERATION_ULTIMA_START) != null);
    }

    @Test
    public void anEventQuestKeepsItsNpcScriptAndEndDate() {
        QuestInfo qi = QuestData.getQuestInfoById(OPERATION_ULTIMA_START);
        assertEquals(9064001, qi.getStartNpc());
        assertEquals("q103101s", qi.getStartScript());
        assertEquals(202702092359L, qi.getEnd());
    }

    @Test
    public void aQuestWithoutScriptsKeepsItsMobCountAndNpc() {
        QuestInfo qi = QuestData.getQuestInfoById(GENESIS_PASS_PLUS);
        assertNotNull(qi);
        assertEquals(9063152, qi.getStartNpc());
        assertTrue(qi.getStartScript() == null || qi.getStartScript().isEmpty());
        assertTrue(qi.getEndScript() == null || qi.getEndScript().isEmpty());
        assertTrue(!qi.getQuestProgressRequirements().isEmpty());
    }

    @Test
    public void olderQuestsNameTheNewJobs() {
        QuestInfo qi = QuestData.getQuestInfoById(2020);
        Set<Short> jobs = new HashSet<>();
        for (QuestStartRequirement req : qi.getQuestStartRequirements()) {
            if (req instanceof QuestStartJobRequirement) {
                jobs.addAll(((QuestStartJobRequirement) req).getJobReq());
            }
        }
        assertTrue(jobs.contains((short) LETHE_1ST_JOB));
        assertTrue(jobs.contains((short) LETHE_6TH_JOB));
    }

    @Test
    public void theGenesisReissueAsksForTheNewWeapon() {
        QuestInfo qi = QuestData.getQuestInfoById(GENESIS_REISSUE);
        Set<Integer> items = new HashSet<>();
        for (QuestStartRequirement req : qi.getQuestStartRequirements()) {
            if (req instanceof QuestStartItemRequirement) {
                items.add(((QuestStartItemRequirement) req).getId());
            }
        }
        assertTrue(items.contains(SEALED_GENESIS_DOMINIUM));
        assertTrue(items.contains(GENESIS_DOMINIUM));
    }
}
