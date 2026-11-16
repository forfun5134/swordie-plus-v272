package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** In 1991 and its quest-ex record 102702. */
public class UiOptionRecordTest {

    @Test
    public void aNewRecordGrowsKeyByKey() {
        List<String> values = ClientRecordHandler.uiOptionValues(true, 1, 0, 127);
        Assert.assertEquals(List.of("0=1", "0=1;1=0", "0=1;1=0;2=127"), values);
        String[] gms = {"B500 0D 2E910100 0300 303D31", "B500 0D 2E910100 0700 303D313B313D30",
                "B500 0D 2E910100 0D00 303D313B313D303B323D313237"};
        for (int i = 0; i < gms.length; i++) {
            assertBytes(gms[i], WvsContext.message(MessagePacket.questRecordExMessage(record(values.get(i)))));
        }
    }

    @Test
    public void anExistingRecordIsSentWhole() {
        List<String> values = ClientRecordHandler.uiOptionValues(false, 1, 1, 127);
        Assert.assertEquals(List.of("0=1;1=1;2=127"), values);
        assertBytes("B500 0D 2E910100 0D00 303D313B313D313B323D313237",
                WvsContext.message(MessagePacket.questRecordExMessage(record(values.get(0)))));
    }

    private static Quest record(String value) {
        Quest q = new Quest(ClientRecordHandler.UI_OPTION_RECORD, QuestStatus.Started);
        q.setQrValue(value);
        return q;
    }
}
