package net.swordie.ms.client.character.quest;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** The Hyper Burning MAX claim records go out as quest-ex at login; without them a channel change clears the ticks. */
public class GmsRecordIdsTest {

    @Test
    public void theGiftClaimRecordsTravelAsQuestEx() {
        assertTrue(GmsRecordIds.sendsAsQuestEx(600194));
        assertTrue(GmsRecordIds.sendsAsQuestEx(600941));
    }

    @Test
    public void theBeyondUpperStepRecordsTravelAsQuestEx() {
        assertTrue(GmsRecordIds.sendsAsQuestEx(103048));
        assertTrue(GmsRecordIds.sendsAsQuestEx(103057));
    }
}
