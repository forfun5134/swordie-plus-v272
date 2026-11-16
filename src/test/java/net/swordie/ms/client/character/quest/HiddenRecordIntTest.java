package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class HiddenRecordIntTest {

    private static final int RECORD = 99993265;

    @Rule public StandInDatabase database = new StandInDatabase();

    private static QuestManager records() {
        return new QuestManager(new Char());
    }

    @Test
    public void aRecordNeverSetGivesTheFallback() {
        assertEquals(7, records().getHiddenRecordInt(RECORD, 7));
    }

    @Test
    public void aNumberIsReadBack() {
        QuestManager qm = records();
        qm.setHiddenRecord(RECORD, "100000000");
        assertEquals(100000000, qm.getHiddenRecordInt(RECORD, 0));
    }

    @Test
    public void anEmptyOrNonNumberRecordGivesTheFallback() {
        QuestManager qm = records();
        qm.setHiddenRecord(RECORD, "");
        assertEquals(0, qm.getHiddenRecordInt(RECORD, 0));
        qm.setHiddenRecord(RECORD, "mapR=1");
        assertEquals(0, qm.getHiddenRecordInt(RECORD, 0));
    }
}
