package net.swordie.ms.world.field.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class RuneUseCountTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int[] RECORDS = {QuestConstants.RUNE_COUNT, QuestConstants.RUNE_STATE};

    @Before
    public void knowTheRecords() {
        for (int id : RECORDS) {
            QuestInfo qi = new QuestInfo();
            qi.setQuestID(id);
            QuestData.getBaseQuests().put(id, qi);
        }
    }

    @After
    public void forgetTheRecords() {
        for (int id : RECORDS) {
            QuestData.getBaseQuests().remove(id);
        }
    }

    private Char player() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(QuestConstants.RUNE_COUNT, "");
        chr.getQuestManager().setHiddenRecord(QuestConstants.RUNE_STATE, "");
        return chr;
    }

    @Test
    public void aCharacterWithoutRunesHasUsedNone() {
        assertEquals(0, RuneStoneFieldModule.usedRunes(player()));
    }

    @Test
    public void eachUseRaisesTheCountOnBothRecords() {
        Char chr = player();

        RuneStoneFieldModule.countUse(chr);
        RuneStoneFieldModule.countUse(chr);

        assertEquals("ROC=2", chr.getQuestManager().getQuestById(QuestConstants.RUNE_COUNT).getQRValue());
        assertEquals("runeCountForSpecial=2", chr.getQuestManager().getQuestById(QuestConstants.RUNE_STATE).getQRValue());
        assertEquals(2, RuneStoneFieldModule.usedRunes(chr));
    }
}
