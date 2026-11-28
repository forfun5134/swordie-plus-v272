package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class DailyHuntQuestTest {
    private static Char withCompleted(int... quests) {
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        for (int q : quests) {
            when(qm.hasQuestCompleted(q)).thenReturn(true);
        }
        return chr;
    }

    @Test public void huntSizeFollowsStoryProgress() {
        assertEquals(500, DailyHuntQuest.killCount(withCompleted(), 38450));
        assertEquals(300, DailyHuntQuest.killCount(withCompleted(34218), 38450));
        assertEquals(100, DailyHuntQuest.killCount(withCompleted(34331), 38450));
        assertEquals(100, DailyHuntQuest.killCount(withCompleted(36772), 38470));
        assertEquals(100, DailyHuntQuest.killCount(withCompleted(), 38475));
        assertEquals(500, DailyHuntQuest.killCount(withCompleted(), 19048));
    }

    @Test public void onlyListedQuestsAreHunts() {
        assertTrue(DailyHuntQuest.hasAssignment(19020));
        assertFalse(DailyHuntQuest.hasAssignment(19021));
        assertEquals(0, DailyHuntQuest.killCount(withCompleted(), 19021));
    }
}
