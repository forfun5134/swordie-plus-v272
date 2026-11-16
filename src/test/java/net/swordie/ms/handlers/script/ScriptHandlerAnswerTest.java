package net.swordie.ms.handlers.script;

import net.swordie.ms.client.Client;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.life.npc.NpcMessageType;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

public class ScriptHandlerAnswerTest {

    private static Client clientWithNoDialog() {
        Client client = Mockito.mock(Client.class, Mockito.RETURNS_DEEP_STUBS);
        Mockito.when(client.getChr().getScriptManager().getNpcScriptInfo().getMessageType()).thenReturn(null);
        return client;
    }

    private static Client clientWaitingFor(NpcMessageType type) {
        Client client = Mockito.mock(Client.class, Mockito.RETURNS_DEEP_STUBS);
        Mockito.when(client.getChr().getScriptManager().getNpcScriptInfo().getMessageType()).thenReturn(type);
        return client;
    }

    @Test
    public void cameraAnswerResumesTheScriptWithoutAnExtraDelay() {
        // gms-1112-v272-friend1112c Quanah World Start 21:45:11.027: the next server packet is the script's own delay
        Client client = clientWaitingFor(NpcMessageType.AskIngameDirection);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x15, 0x03, 0x00, 0x01, 0x01, 0, 0, 0});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        Mockito.verify(client.getChr().getScriptManager()).handleAction(NpcMessageType.AskIngameDirection, (byte) 1, 3);
        Mockito.verify(client.getChr(), Mockito.never()).write(Mockito.any());
    }

    @Test
    public void forcedMoveEndResumesTheScript() {
        // gms-1112-v272-friend1112c Quanah World Start 21:46:06.182: 49 00 after a ForcedMove sent with its answer flag
        Client client = clientWaitingFor(NpcMessageType.ForcedMoveDone);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x49, 0x00});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        Mockito.verify(client.getChr().getScriptManager()).handleAction(NpcMessageType.ForcedMoveDone, (byte) 1, 0);
    }

    @Test
    public void narrationAnswerIsTheTypeByteAlone() {
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x29});
        ScriptHandler.handleUserScriptMessageAnswer(clientWithNoDialog(), in);
        Assert.assertEquals(0, in.getUnreadAmount());
    }
}
