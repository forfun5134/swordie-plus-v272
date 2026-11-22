package net.swordie.ms.client.character.quest;

import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A key a script set on a quest in progress (Feng's chk=1 for 65980) goes out at login too: the client checks the
 * hand-in's quest-ex condition against it, and a relog before handing in lost the hand-in.
 */
public class GmsRecordIdsLoginTest {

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
}
