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

    /** quest-npc-visibility.tsv: Rondo (1541007) shows by key 07 of 36300; 1510007 by the whole value of 32194. */
    private static final int RONDO_RECORD = 36300;
    private static final int VALUE_RECORD = 32194;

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
}
