package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

/** Sacred Symbol: Cernium comes with A Divine Power (1484), which a new character no longer has done at creation. */
public class CerniumSymbolTest {

    @Test
    public void cerniumUnifiedAloneGivesNoSymbol() {
        Char chr = new Char();
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(CerniumStoryModule.LAST_QUEST,
                new Quest(CerniumStoryModule.LAST_QUEST, QuestStatus.Completed));

        Assert.assertFalse(chr.getQuestManager().hasQuestCompleted(QuestConstants.A_DIVINE_POWER));
        Assert.assertFalse(CerniumStoryModule.giveSymbol(chr));
    }
}
