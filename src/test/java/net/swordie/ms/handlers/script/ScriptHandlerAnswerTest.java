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
        Mockito.when(client.getChr().getScriptManager().isWaitingForAnswer()).thenReturn(true);
        return client;
    }

    @Test
    public void lateDelayAnswerDoesNotCloseAnOpenSayLine() {
        // Lucid's Dream 940200124: a delay answer came in while Lucid's first line was open
        Client client = clientWaitingFor(NpcMessageType.SayNext);
        Mockito.when(client.getChr().getScriptManager().isActive(Mockito.any())).thenReturn(true);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x15, 0x01, 0x00, 0x00, 0x01, 0, 0, 0,
                (byte) 0xB5, (byte) 0x81, 0x55, 0x01, (byte) 0xC2, 0x7F, 0x55, 0x01});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        var smi = client.getChr().getScriptManager();
        Mockito.verify(smi, Mockito.never())
                .handleAction(Mockito.any(NpcMessageType.class), Mockito.anyByte(), Mockito.anyInt());
        Mockito.verify(smi, Mockito.never())
                .handleAction(Mockito.any(NpcMessageType.class), Mockito.anyByte(), Mockito.<String>any());
        Mockito.verify(smi, Mockito.never()).dispose(Mockito.anyBoolean());
    }

    @Test
    public void cameraAnswerWithNoWaitOpenIsDropped() {
        // a skipped scene's camera move answering after the next scene's script started (Lucid's Dream 940200103)
        Client client = clientWaitingFor(NpcMessageType.AskIngameDirection);
        Mockito.when(client.getChr().getScriptManager().isWaitingForAnswer()).thenReturn(false);
        InPacket in = new InPacket(new byte[]{0, 0, 0, 0, 0x15, 0x03, 0x00, 0x01, 0, 0, 0, 0});
        ScriptHandler.handleUserScriptMessageAnswer(client, in);
        Mockito.verify(client.getChr().getScriptManager(), Mockito.never())
                .handleAction(Mockito.any(NpcMessageType.class), Mockito.anyByte(), Mockito.anyInt());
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
    public void flyerMenuWaitsForThePlayersChoiceAfterTheCameraReply() {
        for (byte choice : new byte[]{0, 1}) {
            Client client = clientWaitingFor(NpcMessageType.AskMenu);
            var sm = client.getChr().getScriptManager();
            // HomeTest v272.3: camera reset completed, then the player answered the flier.
            ScriptHandler.handleUserScriptMessageAnswer(client,
                    new InPacket(new byte[]{0, 0, 0, 0, 0x3B, 0x13, 1, 0, 0, 0}));
            Mockito.verify(sm, Mockito.never()).handleAction(Mockito.any(), Mockito.anyByte(), Mockito.anyInt());
            Mockito.verify(sm, Mockito.never()).dispose(false);
            ScriptHandler.handleUserScriptMessageAnswer(client,
                    new InPacket(new byte[]{0, 0, 0, 0, 6, 1, choice, 0, 0, 0}));
            Mockito.verify(sm).handleAction(NpcMessageType.AskMenu, (byte) 1, (int) choice);
        }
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
