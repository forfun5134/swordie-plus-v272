package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.ScriptMan;
import net.swordie.ms.connection.packet.Stage;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.handlers.user.ActorRpcHandler;
import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.life.npc.NpcScriptInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.python.core.PyException;
import org.python.util.PythonInterpreter;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The guild window's Go to Guild Castle button against GMS v272: the client's RPC 57 on its AUserController
 * (1111-night 2234 Channel 1.txt 23:52:17.004 as a member, 1109 ren-guildcastle 22:07:22.385 as the master), what
 * GMS answers, and the controller in a map change's SET_FIELD that the button needs (2229 Channel 1.txt 22:30:20.995).
 */
public class GuildCastleButtonTest {

    private static final int USER = 0x0BCFF8A3;
    private static final int CHAR = 0x00C712AE;

    private Char chr;
    private Guild guild;
    private ScriptManagerImpl sm;

    @Before
    public void setUp() {
        chr = mock(Char.class);
        guild = mock(Guild.class);
        sm = mock(ScriptManagerImpl.class);
        when(chr.getGuild()).thenReturn(guild);
        when(chr.getScriptManager()).thenReturn(sm);
        when(chr.getUserId()).thenReturn(USER);
        when(chr.getId()).thenReturn(CHAR);
    }

    /** The client's call as GMS logged it (09 08 0A00 AB000000 3900 00000000), on the given object and RPC. */
    private static InPacket call(int objectId, int rpc) {
        byte[] data = {0x09, 0x08, 0x0A, 0x00, (byte) 0xAB, 0, 0, 0, 0x39, 0x00, 0, 0, 0, 0};
        for (int i = 0; i < 4; i++) {
            data[4 + i] = (byte) (objectId >>> (8 * i));
        }
        data[8] = (byte) rpc;
        data[9] = (byte) (rpc >>> 8);
        return new InPacket(data);
    }

    private static String body(OutPacket packet) {
        return PacketBytes.hex(packet).replace(" ", "").substring(4);
    }

    @Test
    public void aMemberGetsTheClearedStoryRecordThenTheScript() {
        ActorRpcHandler.handleActorRpc(chr, call(Stage.userControllerId(chr), GuildCastleButton.RPC));
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr).write(sent.capture());
        // 23:52:17.047: MESSAGE quest-ex 66704 ""
        assertEquals("0D900401000000", body(sent.getValue()));
        verify(sm).startScript(GuildCastleButton.OFFER_QUEST, GuildCastleButton.OFFER_SCRIPT, ScriptType.Quest);
    }

    @Test
    public void theMasterGoesStraightToTheOffer() {
        when(guild.isGuildMaster(chr)).thenReturn(true);
        ActorRpcHandler.handleActorRpc(chr, call(Stage.userControllerId(chr), GuildCastleButton.RPC));
        verify(chr, never()).write(any(OutPacket.class));
        verify(sm).startScript(GuildCastleButton.OFFER_QUEST, GuildCastleButton.OFFER_SCRIPT, ScriptType.Quest);
    }

    @Test
    public void withoutAGuildNothingHappens() {
        when(chr.getGuild()).thenReturn(null);
        ActorRpcHandler.handleActorRpc(chr, call(Stage.userControllerId(chr), GuildCastleButton.RPC));
        verify(chr, never()).write(any(OutPacket.class));
        verify(sm, never()).startScript(anyInt(), anyString(), any(ScriptType.class));
    }

    @Test
    public void otherCallsAreNotTheButton() {
        ActorRpcHandler.handleActorRpc(chr, call(Stage.userControllerId(chr), 75));
        ActorRpcHandler.handleActorRpc(chr, call(Stage.userControllerId(chr) + 1, GuildCastleButton.RPC));
        verify(sm, never()).startScript(anyInt(), anyString(), any(ScriptType.class));
    }

    @Test
    public void theClearedStoryRecordIsGmsBytes() {
        assertEquals("0D900401000000",
                body(WvsContext.message(MessagePacket.questRecordExMessage(GuildCastleButton.STORY, ""))));
    }

    /** 22:30:20.995: the AUserController GMS carries in a map change's SET_FIELD (object 0x77 there). */
    @Test
    public void aMapChangeCarriesTheUserController() {
        OutPacket out = new OutPacket();
        Stage.encodeActorBuffer(chr, out, false);
        String id = String.format("%08X", Integer.reverseBytes(Stage.userControllerId(chr)));
        assertBytes("36000000" + id + "12D55A820300010000000000000000001000A3F8CF0BAE12C70011000112"
                + "00001300001400FFFFFFFF000000000000000000", out);
    }

    /** GMS's login SET_FIELD carries no actor; the controller comes with the first map change. */
    @Test
    public void theLoginSetFieldCarriesNoUserController() {
        OutPacket out = new OutPacket();
        Stage.encodeActorBuffer(chr, out, true);
        assertBytes("04000000 00000000", out);
    }

    /** q66651s for a member, as GMS's Say at 23:52:17.131 (opcode and dialog handle left out). */
    @Test
    public void theMembersLineIsGmsBytes() {
        PythonInterpreter py = new PythonInterpreter();
        py.exec("class Stop(Exception):\n"
                + "    pass\n"
                + "class Sm:\n"
                + "    def __init__(self):\n"
                + "        self.v = {}\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.v[name] = args[0] if args else None\n"
                + "            return False\n"
                + "        return call\n"
                + "    def dispose(self):\n"
                + "        raise Stop()\n"
                + "class G:\n"
                + "    def getName(self):\n"
                + "        return 'Challenger'\n"
                + "    def isGuildMaster(self, c):\n"
                + "        return False\n"
                + "class C:\n"
                + "    def getGuild(self):\n"
                + "        return G()\n"
                + "sm = Sm()\n"
                + "chr = C()\n");
        boolean stopped = false;
        try {
            py.execfile("scripts/quest/q66651s.py");
        } catch (PyException e) {
            stopped = e.toString().contains("Stop");
        }
        assertTrue("the member's branch ends with sm.dispose()", stopped);
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setTemplateID(py.eval("sm.v['setSpeakerID']").asInt());
        nsi.setSpeakerType((byte) py.eval("sm.v['setSpeakerType']").asInt());
        nsi.setParam((short) py.eval("sm.v['setParam']").asInt());
        nsi.setColor((byte) py.eval("sm.v['setColor']").asInt());
        nsi.setInnerOverrideSpeakerTemplateID(py.eval("sm.v['setInnerOverrideSpeakerTemplateID']").asInt());
        nsi.setSayIndex(1);
        nsi.setText(py.eval("sm.v['sendNext']").asString());
        String hex = PacketBytes.hex(ScriptMan.scriptMessage(nsi, NpcMessageType.SayNext)).replace(" ", "");
        assertEquals("0300000000000024000101000000507B89006800536F7272792C20746865203C4368616C6C656E6765723E206775696C"
                + "6420686173206E6F74207965742061637469766174656420746865204775696C6420436173746C652E204F6E6C792074"
                + "6865206775696C64206C65616465722063616E20646F20746861742E00010000000000", hex.substring(12));
    }
}
