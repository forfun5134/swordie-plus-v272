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
        // The next server packet is the script's own delay
        Client client = clientWaitingFor(NpcMessageType.AskIngameDirection);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x15, 0x03, 0x00, 0x01, 0x01, 0, 0, 0});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        Mockito.verify(client.getChr().getScriptManager()).handleAction(NpcMessageType.AskIngameDirection, (byte) 1, 3);
        Mockito.verify(client.getChr(), Mockito.never()).write(Mockito.any());
    }

    @Test
    public void forcedMoveEndResumesTheScript() {
        // 49 00 after a ForcedMove sent with its answer flag
        Client client = clientWaitingFor(NpcMessageType.ForcedMoveDone);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x49, 0x00});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        Mockito.verify(client.getChr().getScriptManager()).handleAction(NpcMessageType.ForcedMoveDone, (byte) 1, 0);
    }

    @Test
    public void scriptVideoAnswerResumesTheScript() {
        // the client's answer to VIDEO_BY_SCRIPT: type 22 and whether the video played
        Client client = clientWaitingFor(NpcMessageType.PlayMovieClip);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x16, 0x01});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        Mockito.verify(client.getChr().getScriptManager()).handleAction(NpcMessageType.PlayMovieClip, (byte) 1, 1);
        Assert.assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void aScriptVideoThatCouldNotPlayStillResumesTheScript() {
        Client client = clientWaitingFor(NpcMessageType.PlayMovieClip);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x16, 0x00});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        Mockito.verify(client.getChr().getScriptManager()).handleAction(NpcMessageType.PlayMovieClip, (byte) 1, 0);
    }

    @Test
    public void narrationAnswerIsTheTypeByteAlone() {
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x29});
        ScriptHandler.handleUserScriptMessageAnswer(clientWithNoDialog(), in);
        Assert.assertEquals(0, in.getUnreadAmount());
    }
}
