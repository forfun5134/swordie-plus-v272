package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class JobAdvanceRecordTest {

    @Test
    public void advancementsAreAppendedInOrder() {
        String record = JobAdvanceRecord.with("", 16100, 10);
        record = JobAdvanceRecord.with(record, 16110, 30);
        record = JobAdvanceRecord.with(record, 16111, 60);
        record = JobAdvanceRecord.with(record, 16112, 100);
        Assert.assertEquals("16100=10;16110=30;16111=60;16112=100", record);
    }

    @Test
    public void aJobAlreadyInTheRecordKeepsItsLevel() {
        Assert.assertEquals("4200=10;4210=30", JobAdvanceRecord.with("4200=10;4210=30", 4210, 45));
        Assert.assertEquals("4200=10", JobAdvanceRecord.with(null, 4200, 10));
    }

    @Test
    public void recordIsSentAsQuestEx() {
        Quest q = new Quest(JobAdvanceRecord.QUEST_ID, QuestStatus.Started);
        q.setQrValue("16100=10;16110=30;16111=60;16112=100");
        assertBytes("B5000D31040000240031363130303D31303B31363131303D33303B31363131313D36303B31363131323D313030",
                WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }
}
