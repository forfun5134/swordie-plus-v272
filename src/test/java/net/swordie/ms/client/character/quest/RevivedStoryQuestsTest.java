package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.RevivedStoryQuests.Step;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * House rule: The Asura Crisis is a 2020 GMS event, so the client neither offers nor hands in its quests (their
 * Quest.wz dates are long past). RevivedStoryQuests picks what the server starts or hands in itself.
 */
public class RevivedStoryQuestsTest {

    private static final int HARUAKI = 9401179, SAKUNO = 9401178, OTHER = 9000000;

    private final Map<Integer, QuestInfo> infos = new HashMap<>();
    private QuestManager qm;
    private Char chr;

    private QuestInfo quest(int id, int startNpc, int endNpc, boolean autoStart, boolean autoComplete) {
        QuestInfo qi = new QuestInfo();
        qi.setQuestID(id);
        qi.setStartNpc(startNpc);
        qi.setEndNpc(endNpc);
        // as in Quest.wz: these quests carry Check normalAutoStart, never Check autoStart (QuestInfo's autoStart
        // isn't loaded), so isAutoStart() stays false
        qi.setNormalAutoStart(autoStart);
        qi.setAutoComplete(autoComplete);
        infos.put(id, qi);
        return qi;
    }

    private void inProgress(int id, boolean done) {
        Quest q = mock(Quest.class);
        when(q.isComplete(chr)).thenReturn(done);
        when(qm.hasQuestInProgress(id)).thenReturn(true);
        when(qm.getQuestById(id)).thenReturn(q);
        when(qm.meetsCompleteRequirements(id)).thenReturn(done);
    }

    private Step npcStep(int npc, int... ids) {
        return RevivedStoryQuests.npcStep(chr, qm, npc, toList(ids), infos::get);
    }

    /** NPCs standing in the character's map */
    private final Set<Integer> here = new HashSet<>();

    private Step autoStep(Set<Integer> offered, int... ids) {
        return RevivedStoryQuests.autoStep(chr, qm, toList(ids), infos::get, offered, here::contains);
    }

    private static List<Integer> toList(int... ids) {
        return java.util.Arrays.stream(ids).boxed().toList();
    }

    @Before
    public void setUp() {
        qm = mock(QuestManager.class);
        chr = mock(Char.class);
    }

    @Test
    public void theStartNpcStartsAQuestTheClientWontOffer() {
        quest(65508, SAKUNO, SAKUNO, false, false);
        when(qm.canStartQuestQuietly(65508)).thenReturn(true);

        assertEquals(new Step(65508, true), npcStep(SAKUNO, 65508));
        assertNull(npcStep(OTHER, 65508));
    }

    @Test
    public void theEndNpcHandsInADoneQuest() {
        quest(65509, SAKUNO, HARUAKI, false, false);
        inProgress(65509, true);

        assertEquals(new Step(65509, false), npcStep(HARUAKI, 65509));
        assertNull(npcStep(SAKUNO, 65509));
    }

    @Test
    public void aQuestStillInProgressLetsTheNpcTalkNormally() {
        quest(65509, SAKUNO, HARUAKI, false, false);
        inProgress(65509, false);

        assertNull(npcStep(HARUAKI, 65509));
    }

    @Test
    public void blockedQuestsAreLeftAlone() {
        quest(65525, HARUAKI, HARUAKI, true, false).setBlocked(true);
        when(qm.canStartQuestQuietly(65525)).thenReturn(true);

        assertNull(npcStep(HARUAKI, 65525));
        assertNull(autoStep(new HashSet<>(), 65525));
    }

    @Test
    public void aLightbulbQuestIsOfferedOncePerVisit() {
        quest(65507, HARUAKI, HARUAKI, true, true);
        when(qm.canStartQuestQuietly(65507)).thenReturn(true);
        Set<Integer> offered = new HashSet<>();

        assertEquals(new Step(65507, true), autoStep(offered, 65507));
        offered.add(65507);
        assertNull(autoStep(offered, 65507));
        // the NPC can still start it after a "no"
        assertEquals(new Step(65507, true), npcStep(HARUAKI, 65507));
    }

    @Test
    public void anNpcOfferedQuestWaitsForItsNpcsMap() {
        quest(65508, SAKUNO, SAKUNO, false, false);
        when(qm.canStartQuestQuietly(65508)).thenReturn(true);

        assertNull(autoStep(new HashSet<>(), 65508));
    }

    /** The client answers a click on a scriptless NPC itself (Sakuno: no USER_SELECT_NPC), so her map opens it. */
    @Test
    public void anNpcOfferedQuestOpensInItsNpcsMapOncePerVisit() {
        quest(65508, SAKUNO, SAKUNO, false, false);
        when(qm.canStartQuestQuietly(65508)).thenReturn(true);
        here.add(SAKUNO);
        Set<Integer> offered = new HashSet<>();

        assertEquals(new Step(65508, true), autoStep(offered, 65508));
        offered.add(65508);
        assertNull(autoStep(offered, 65508));
    }

    @Test
    public void aDoneQuestIsHandedInInItsEndNpcsMap() {
        quest(65509, SAKUNO, HARUAKI, false, false);
        inProgress(65509, true);
        assertNull(autoStep(new HashSet<>(), 65509));

        here.add(HARUAKI);
        assertEquals(new Step(65509, false), autoStep(new HashSet<>(), 65509));
    }

    @Test
    public void anUnfinishedQuestIsNotHandedIn() {
        quest(65509, SAKUNO, HARUAKI, false, false);
        inProgress(65509, false);
        here.add(HARUAKI);

        assertNull(autoStep(new HashSet<>(), 65509));
    }

    @Test
    public void anAutoCompleteQuestHandsItselfInWhenDone() {
        quest(65512, HARUAKI, HARUAKI, true, true);
        inProgress(65512, false);
        assertNull(autoStep(new HashSet<>(), 65512));

        inProgress(65512, true);
        assertEquals(new Step(65512, false), autoStep(new HashSet<>(), 65512));
    }

    @Test
    public void questsOutsideTheStoryAreNotCovered() {
        assertTrue(RevivedStoryQuests.covers(65507));
        assertTrue(RevivedStoryQuests.covers(65542));
        assertFalse(RevivedStoryQuests.covers(65548)); // the repeatable Mitsuhide boss quest stays as it is
        assertFalse(RevivedStoryQuests.covers(65506));
    }
}
