package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Legion preset quest-ex record: GMS sends "presetNo=n" with no trailing ';' (Legion 20:19:08.294, presetNo=0). */
public class UnionPresetRecordGoldenTest {

    @Test
    public void presetRecordAsGms() {
        Quest q = new Quest(QuestConstants.UNION_PRESET, QuestStatus.Started);
        q.setQrValue(Union.presetRecord(1));
        assertBytes("B500" + "0D96A307000A007072657365744E6F3D31", WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    @Test
    public void thePresetReadsBackFromTheRecord() {
        Quest q = new Quest(QuestConstants.UNION_PRESET, QuestStatus.Started);
        q.setQrValue(Union.presetRecord(3));
        Assert.assertEquals("3", q.getProperty(Union.PRESET_RECORD_KEY));
    }
}
