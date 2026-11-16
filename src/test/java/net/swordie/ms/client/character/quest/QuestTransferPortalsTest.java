package net.swordie.ms.client.character.quest;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class QuestTransferPortalsTest {

    @Test
    public void namesThePortalOfTheTransferField() {
        assertEquals("manji00", QuestTransferPortals.name(2240, 0, 102000000));
        assertEquals("pt00", QuestTransferPortals.name(1571, 0, 926200004));
    }

    @Test
    public void anotherFieldOrStepHasNoName() {
        assertNull(QuestTransferPortals.name(2240, 0, 100000000));
        assertNull(QuestTransferPortals.name(2240, 1, 102000000));
    }
}
