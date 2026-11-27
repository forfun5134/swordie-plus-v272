package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.NihalTradeModule;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

/** Nihal's Gold record (15324) is no Quest.wz quest; reading it must never give null. */
public class OrCreateRecordTest {

    @Before
    public void needsQuestData() {
        GameDataAssume.wz();
    }

    @Test
    public void goldRecordIsAlwaysThere() {
        Char chr = Mockito.spy(MockUtil.createChar());
        QuestManager qm = new QuestManager(chr);
        Quest first = qm.getOrCreateQuestById(NihalTradeModule.GOLD_QR);
        assertNotNull(first);
        assertSame(first, qm.getOrCreateQuestById(NihalTradeModule.GOLD_QR));
    }

    @Test
    public void recordTakenOutDuringAddIsStillReturned() {
        Char chr = Mockito.spy(MockUtil.createChar());
        QuestManager qm = Mockito.spy(new QuestManager(chr));
        // the add leaves nothing behind, as when another thread removes the record right after it
        Mockito.doNothing().when(qm).addQuest(Mockito.anyInt());
        assertNotNull(qm.getOrCreateQuestById(NihalTradeModule.WORKER_QR));
    }
}
