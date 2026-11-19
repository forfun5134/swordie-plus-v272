package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/** What a save writes and deletes when quests are taken out or added back around it (no database). */
public class QuestSaveSnapshotTest {

    private static final int RECORD = QuestManager.HIDDEN_RECORD_FIRST + 12;

    private QuestManager qm;

    @Before
    public void manager() {
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        qm = new QuestManager(chr);
    }

    @Test
    public void questTakenOutDuringASaveIsDeletedByTheNextOne() {
        Quest quest = saved(41);
        qm.addRecord(quest);
        var writing = qm.takeSaveSnapshot();

        qm.removeQuest(quest);

        assertSame(quest, writing.quests().get(0).quest());
        assertEquals(1, writing.quests().get(0).requirements().size());
        assertTrue(writing.deleted().isEmpty());
        var next = qm.takeSaveSnapshot();
        assertTrue(next.quests().isEmpty());
        assertSame(quest, next.deleted().get(0).quest());
        assertTrue(qm.takeSaveSnapshot().deleted().isEmpty());
    }

    @Test
    public void questStartedAgainDeletesTheOldRowBeforeTheNewOneIsWritten() {
        Quest old = saved(41);
        qm.addRecord(old);
        qm.removeQuest(old);
        Quest again = new Quest(RECORD, QuestStatus.Started);
        qm.addRecord(again);

        var snapshot = qm.takeSaveSnapshot();

        assertSame(old, snapshot.deleted().get(0).quest());
        assertSame(again, snapshot.quests().get(0).quest());
    }

    @Test
    public void questAddedBackKeepsItsRow() {
        Quest quest = saved(41);
        qm.addRecord(quest);
        qm.removeQuest(quest);
        quest.setStatus(QuestStatus.Started);
        qm.addRecord(quest);

        var snapshot = qm.takeSaveSnapshot();

        assertTrue(snapshot.deleted().isEmpty());
        assertSame(quest, snapshot.quests().get(0).quest());
    }

    @Test
    public void unsavedQuestTakenOutHasNoRowToDelete() {
        Quest quest = new Quest(RECORD, QuestStatus.Started);
        qm.addRecord(quest);
        qm.removeQuest(quest);

        var snapshot = qm.takeSaveSnapshot();

        assertTrue(snapshot.deleted().isEmpty());
        assertTrue(snapshot.quests().isEmpty());
    }

    @Test
    public void rowAnotherQuestHoldsIsNotDeleted() {
        Quest old = saved(41);
        qm.addRecord(old);
        qm.removeQuest(old);
        Quest holder = saved(41);
        qm.getQuests().put(RECORD, holder);

        assertTrue(qm.takeSaveSnapshot().deleted().isEmpty());
    }

    @Test
    public void failedDeleteIsTriedAgainUnlessTheQuestIsBack() {
        Quest gone = saved(41);
        qm.addRecord(gone);
        qm.removeQuest(gone);
        Quest back = saved(42);
        back.setQRKey(RECORD + 1);
        qm.addRecord(back);
        var failed = qm.takeSaveSnapshot();

        qm.deleteOnNextSave(List.of(failed.deleted().get(0).quest(), back));

        var retry = qm.takeSaveSnapshot().deleted();
        assertEquals(1, retry.size());
        assertSame(gone, retry.get(0).quest());
    }

    @Test
    public void requirementsAreTakenWithTheSnapshot() {
        Quest quest = saved(41);
        qm.addRecord(quest);
        var snapshot = qm.takeSaveSnapshot();

        quest.addQuestProgressRequirement(new QuestProgressMobRequirement());

        assertEquals(1, snapshot.quests().get(0).requirements().size());
    }

    private static Quest saved(long id) {
        Quest quest = new Quest(RECORD, QuestStatus.Started);
        quest.setId(id);
        quest.setProgressRequirements(new ArrayList<>());
        var kills = new QuestProgressMobRequirement();
        kills.setRequiredCount(10);
        quest.addQuestProgressRequirement(kills);
        return quest;
    }
}
