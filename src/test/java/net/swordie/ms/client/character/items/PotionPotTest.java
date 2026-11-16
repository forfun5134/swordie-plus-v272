package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PotionPotTest {
    private static final String REC = "id=5820000;max=1000000;hp=500;mp=0;s=0;e=0;oh=1;om=1";

    private static Char charWithRecord(String value) {
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        if (value != null) {
            Quest q = mock(Quest.class);
            when(q.getQRValue()).thenReturn(value);
            when(qm.getQuestById(PotionPot.QR)).thenReturn(q);
        }
        return chr;
    }

    @Test
    public void potListIsOneRecordOf36Bytes() {
        OutPacket none = new OutPacket();
        PotionPot.encodeList(none, charWithRecord(null));
        assertEquals(4, none.getData().length);
        OutPacket with = new OutPacket();
        PotionPot.encodeList(with, charWithRecord(REC));
        assertEquals(40, with.getData().length);
    }
}
