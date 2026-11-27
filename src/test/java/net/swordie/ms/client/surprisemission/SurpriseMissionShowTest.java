package net.swordie.ms.client.surprisemission;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Showing a Surprise Mission must not send MESSAGE type 50 (SET_CURRENT_TIME). The v272 client crashes on it
 * (Error 38, "MESSAGE / 181, Data: 32 00 00") right as a random mission rolls for a character of level 90 or over.
 */
public class SurpriseMissionShowTest {

    private static final int SET_CURRENT_TIME = 50;

    @Test
    public void showingAMissionSendsNoSetCurrentTimeMessage() {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getQuestManager()).thenReturn(Mockito.mock(QuestManager.class));
        SurpriseMission mission = Mockito.mock(SurpriseMission.class);
        Mockito.when(mission.getCurrentSurpriseMission()).thenReturn(new Quest(100000, QuestStatus.Started));
        Mockito.when(mission.getSurpriseMissionInfo()).thenReturn(new Quest(100001, QuestStatus.Started));

        SurpriseMissionModule.showSurpriseMissionToClient(chr, mission);

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeastOnce()).write(sent.capture());
        boolean anyMessage = false;
        for (OutPacket packet : sent.getAllValues()) {
            ByteBuffer body = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
            if (body.getShort() != OutHeader.MESSAGE.getValue()) {
                continue;
            }
            anyMessage = true;
            assertFalse("MESSAGE type 50 crashes the v272 client", body.get() == SET_CURRENT_TIME);
        }
        assertTrue("the mission's quest records still go out", anyMessage);
    }

    @Test
    public void typeFiftyCarriesItsKindByteBeforeTheString() {
        byte[] data = WvsContext.message(MessagePacket.setCurrentTime(null)).getData();
        assertArrayEquals(new byte[]{SET_CURRENT_TIME, 0, 0, 0}, Arrays.copyOfRange(data, 2, data.length));
    }
}
