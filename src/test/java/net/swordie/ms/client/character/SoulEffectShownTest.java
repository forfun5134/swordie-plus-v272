package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The soul effect byte other players get in USER_ENTER_FIELD: on until the quest's effect setting says off (GMS 149 of 151). */
public class SoulEffectShownTest {

    private static Char withQuest(Quest quest) {
        QuestManager qm = mock(QuestManager.class);
        when(qm.getQuestById(QuestConstants.SOUL_EFFECT)).thenReturn(quest);
        Char chr = mock(Char.class, Mockito.CALLS_REAL_METHODS);
        doReturn(qm).when(chr).getQuestManager();
        return chr;
    }

    private static Quest effect(int value) {
        Quest quest = new Quest(QuestConstants.SOUL_EFFECT, QuestStatus.Started);
        quest.setProperty("effect", value);
        return quest;
    }

    @Test
    public void shownWithoutTheQuest() {
        Assert.assertTrue(withQuest(null).isSoulEffectShown());
    }

    @Test
    public void followsTheEffectSetting() {
        Assert.assertTrue(withQuest(effect(1)).isSoulEffectShown());
        Assert.assertFalse(withQuest(effect(0)).isSoulEffectShown());
    }
}
