package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A Greater Power (1466) counts one Happy Erda while GMS v272 keeps "dir=end" as the quest's quest-ex
 * (gms-1113-v272-lethe-skip-arcane 2026-11-13 2022 Channel 1: QuestEx 20:40:18.716, kill record "001" 20:42:08.265).
 */
public class QuestExBesideRecordTest {

    private static final int A_GREATER_POWER = 1466;
    private static final int HAPPY_ERDA = 8641000;

    private static Quest startedWithKill() {
        Quest quest = new Quest(A_GREATER_POWER, QuestStatus.Started);
        QuestProgressMobRequirement kill = new QuestProgressMobRequirement();
        kill.setMobID(HAPPY_ERDA);
        kill.setRequiredCount(1);
        quest.addQuestProgressRequirement(kill);
        return quest;
    }

    @Test
    public void questExKeysLeaveTheKillCountAlone() {
        Quest quest = startedWithKill();
        assertTrue(quest.keepsExBesideRecord());
        quest.putPropertiesEx(Map.of("dir", "end"));

        assertBytes("B500 0D BA050000 0700 6469723D656E64",
                WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        assertEquals("000", quest.getQRValue());
        assertEquals("end", quest.getProperty("dir"));

        quest.getMobReqByMobID(HAPPY_ERDA).incCurrentCount(1);
        assertEquals("001", quest.getQRValue());
        assertEquals("dir=end", quest.exMessageValue());
    }

    @Test
    public void exKeysStayApartOnceTheQuestIsDone() {
        Quest quest = startedWithKill();
        quest.putPropertiesEx(Map.of("dir", "end"));
        quest.setStatus(QuestStatus.Completed);
        assertEquals("end", quest.getProperty("dir"));
        assertEquals("dir=end", quest.exMessageValue());
    }

    @Test
    public void recordsWithoutKillsKeepTheirKeysInTheRecord() {
        Quest quest = new Quest(A_GREATER_POWER, QuestStatus.Started);
        assertFalse(quest.keepsExBesideRecord());
        quest.setProperty("dir", "end");
        assertEquals("dir=end", quest.exMessageValue());
    }

    @Test
    public void exValueIsJoinedWithoutATrailingSeparator() {
        Quest quest = startedWithKill();
        quest.putPropertiesEx(Map.of("dir", "end"));
        quest.putPropertiesEx(Map.of("seen", "1"));
        assertEquals("dir=end;seen=1", quest.getQRExValue());
    }
}
