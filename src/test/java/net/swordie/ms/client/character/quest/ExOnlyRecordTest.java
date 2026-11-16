package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

/** The Legion's stat grid, coin and preset records go out only as quest-ex records, never as started quests. */
public class ExOnlyRecordTest {

    @Test
    public void legionRecordsGoOutOnlyAsQuestEx() {
        Char chr = spy(MockUtil.createChar());
        List<OutPacket> sent = new ArrayList<>();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        QuestManager qm = new QuestManager(chr);

        Quest preset = new Quest(QuestConstants.UNION_PRESET, QuestStatus.Started);
        preset.setQrValue("presetNo=1");
        qm.addQuest(preset);
        assertEquals(1, sent.size());
        assertBytes("B500 0D 96A30700 0A00 707265736574 4E6F3D31", sent.get(0));

        qm.addQuest(new Quest(QuestConstants.UNION_COIN, QuestStatus.Started));
        qm.addQuest(new Quest(QuestConstants.UNION_SYNERGY_BOARD, QuestStatus.Started));
        assertEquals("a new empty record sends nothing", 1, sent.size());

        assertTrue(qm.getQuestsInProgress().isEmpty());
        assertEquals(3, qm.getEx().size());
        assertTrue(qm.hasQuestInProgress(QuestConstants.UNION_COIN));
    }

    @Test
    public void artifactRecordWithValueGoesOutOnlyAsQuestEx() {
        Char chr = spy(MockUtil.createChar());
        List<OutPacket> sent = new ArrayList<>();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        QuestManager qm = new QuestManager(chr);

        qm.addQuest(new Quest(503144, QuestStatus.Started));
        qm.addQuestWithQr(chr, 503144, "missionState=0000000");

        assertEquals(1, sent.size());
        assertBytes("B500 0D 68AD0700 1400 6D697373696F6E53746174653D30303030303030", sent.get(0));
        assertTrue(qm.getQuestsInProgress().isEmpty());
    }

    @Test
    public void recordsHeldGoWithTheNextCharacterData() {
        Char chr = spy(MockUtil.createChar());
        List<OutPacket> sent = new ArrayList<>();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        QuestManager qm = new QuestManager(chr);

        qm.withRecordsHeld(() -> {
            qm.getQuests().put(65456, new Quest(65456, QuestStatus.Started));
            qm.addQuestWithQr(chr, 65456, "famimax=1");
            Quest done = new Quest(64996, QuestStatus.Completed);
            qm.getQuests().put(64996, done);
            qm.sendRecord(done);
        });

        assertEquals("only the quest-ex record goes out", 1, sent.size());
        assertBytes("B500 0D B0FF0000 0900 66616D696D61783D31", sent.get(0));
        assertFalse(qm.isQuiet());
        assertEquals(2, qm.getUntoldCount());
        assertTrue(qm.onFieldChange(false));
        qm.onCharacterDataSent();
        assertEquals(0, qm.getUntoldCount());
        assertEquals(1, sent.size());
    }
}
