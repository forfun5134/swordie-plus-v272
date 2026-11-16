package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Legion stat grid record the window reads when it opens. */
public class UnionSynergyRecordTest {
    private static final List<Integer> PLAIN_GRID = List.of(0, 1, 2, 3, 4, 5, 6, 7);

    @Test
    public void newRecordIsBuiltSlotBySlot() {
        List<String> steps = UnionHandler.synergyRecordSteps("", PLAIN_GRID);
        Assert.assertEquals(8, steps.size());
        Assert.assertEquals("0=0", steps.get(0));
        Assert.assertEquals("0=0;1=1;2=2", steps.get(2));

        Quest record = new Quest(QuestConstants.UNION_SYNERGY_BOARD, QuestStatus.Started);
        record.setQrValue(steps.get(0));
        assertBytes("B5000D67490000 0300 303D30", WvsContext.message(MessagePacket.questRecordExMessage(record)));
        record.setQrValue(steps.get(7));
        assertBytes("B5000D67490000 1F00 303D303B313D313B323D323B333D333B343D343B353D353B363D363B373D37",
                WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    @Test
    public void onlyChangedSlotsAreSent() {
        Assert.assertEquals(List.of(), UnionHandler.synergyRecordSteps("0=0;1=1;2=2;3=3;4=4;5=5;6=6;7=7", PLAIN_GRID));
        Assert.assertEquals(List.of("0=0;1=1;2=2;3=1;4=4;5=5;6=6;7=7", "0=0;1=1;2=2;3=3;4=4;5=5;6=6;7=7"),
                UnionHandler.synergyRecordSteps("0=0;1=3;2=2;3=1;4=4;5=5;6=6;7=7;", PLAIN_GRID));
    }
}
