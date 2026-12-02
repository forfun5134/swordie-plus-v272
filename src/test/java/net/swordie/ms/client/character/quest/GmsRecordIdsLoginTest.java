package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A key a script set on a quest in progress (Feng's chk=1 for 65980) goes out at login too: the client checks the
 * hand-in's quest-ex condition against it, and a relog before handing in lost the hand-in.
 */
public class GmsRecordIdsLoginTest {

    /** quest-npc-visibility.tsv: Rondo (1541007) shows by key 07 of 36300; 1510007 by the whole value of 32194. */
    private static final int RONDO_RECORD = 36300;
    private static final int VALUE_RECORD = 32194;
    private static final int A_GREATER_POWER = 1466;
    private static final int HAPPY_ERDA = 8641000;
    private static final int MAPLE_GUIDE_ARCANE = 102619;
    private static final int V_MATRIX_CHECK = 500631;

    private static Quest quest(int id, QuestStatus status, String value) {
        Quest q = new Quest();
        q.setQRKey(id);
        q.setStatus(status);
        q.setQrValue(value);
        return q;
    }

    @Test
    public void aScriptSetKeyOnAQuestInProgressIsSentAtLogin() {
        assertTrue(GmsRecordIds.sendsAtLogin(quest(65980, QuestStatus.Started, "chk=1")));
    }

    @Test
    public void aQuestInProgressWithoutKeysIsNotAddedToTheList() {
        assertFalse(GmsRecordIds.sendsAtLogin(quest(65980, QuestStatus.Started, "")));
    }

    @Test
    public void aDoneQuestsKeysStayOnTheServer() {
        assertFalse(GmsRecordIds.sendsAtLogin(quest(65980, QuestStatus.Completed, "chk=1")));
    }

    @Test
    public void diggingDeeperIsSentAsStartedEvenWithAnEmptyRecord() {
        int id = 20996;
        QuestInfo info = new QuestInfo();
        info.setQuestID(id);
        info.setSelfStart(true);
        info.setHiddenInQuestLog(true); // a hidden record GMS sends in F16 only, unless it is a self-start quest
        var previous = QuestData.getBaseQuests().put(id, info);
        try {
            assertTrue(GmsRecordIds.sendsInProgressAtLogin(quest(id, QuestStatus.Started, "")));
            assertFalse(GmsRecordIds.sendsInProgressAtLogin(quest(id, QuestStatus.NotStarted, "")));
            info.setSelfStart(false);
            assertFalse(GmsRecordIds.sendsInProgressAtLogin(quest(id, QuestStatus.Started, "")));
        } finally {
            if (previous == null) {
                QuestData.getBaseQuests().remove(id);
            } else {
                QuestData.getBaseQuests().put(id, previous);
            }
        }
    }

    @Test
    public void aRecordThatShowsAHiddenNpcIsSentAtLogin() {
        assertTrue(GmsRecordIds.sendsAtLogin(quest(RONDO_RECORD, QuestStatus.NotStarted, "07=h1")));
        assertTrue(GmsRecordIds.sendsAtLogin(quest(RONDO_RECORD, QuestStatus.Completed, "07=h1")));
    }

    @Test
    public void aWholeValueThatShowsAHiddenNpcIsSentAtLogin() {
        assertTrue(GmsRecordIds.sendsAtLogin(quest(VALUE_RECORD, QuestStatus.Started, "1")));
    }

    @Test
    public void anEmptyNpcRecordIsNotSent() {
        assertFalse(GmsRecordIds.sendsAtLogin(quest(RONDO_RECORD, QuestStatus.Started, "")));
    }

    @Test
    public void visibleQuestsInTheExListStayInQuestsInProgress() {
        QuestInfo visible = mock(QuestInfo.class);
        when(visible.isHiddenInQuestLog()).thenReturn(false);
        QuestInfo hidden = mock(QuestInfo.class);
        when(hidden.isHiddenInQuestLog()).thenReturn(true);

        try (MockedStatic<QuestData> data = mockStatic(QuestData.class)) {
            data.when(() -> QuestData.getQuestInfoById(A_GREATER_POWER)).thenReturn(visible);
            data.when(() -> QuestData.getQuestInfoById(MAPLE_GUIDE_ARCANE)).thenReturn(hidden);
            data.when(() -> QuestData.getQuestInfoById(V_MATRIX_CHECK)).thenReturn(null);

            assertFalse(GmsRecordIds.isQuestExOnly(A_GREATER_POWER));
            assertTrue(GmsRecordIds.isQuestExOnly(MAPLE_GUIDE_ARCANE));
            assertTrue(GmsRecordIds.isQuestExOnly(V_MATRIX_CHECK));
        }
    }

    @Test
    public void aGreaterPowerWithKillRequirementAndExKeyGoesInBothListsAtLogin() {
        Quest started = new Quest(A_GREATER_POWER, QuestStatus.Started);
        QuestProgressMobRequirement kill = new QuestProgressMobRequirement();
        kill.setMobID(HAPPY_ERDA);
        kill.setRequiredCount(1);
        started.addQuestProgressRequirement(kill);
        started.putPropertiesEx(Map.of("dir", "end"));

        assertFalse(GmsRecordIds.isQuestExOnly(started));
        assertTrue(GmsRecordIds.sendsAtLogin(started));
    }
}
