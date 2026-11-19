package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.ScriptMan;
import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.life.npc.NpcScriptInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/** The script items' own packets against GMS v272 (1118 use-items.txt, bags-use-open-transfer.txt). */
public class ItemDialogGoldenTest {

    // the opcode and the dialog's handle GMS numbers itself, before the speaker type
    private static final int SCRIPT_MESSAGE_HEAD_CHARS = 12;

    /** use-items.txt 12:24:06.791: 3 selector coupons taken and 3 Sol Erda given, in one effect after the Say. */
    @Test
    public void theSelectorsEffect() {
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(org.mockito.ArgumentMatchers.any(OutPacket.class));
        new ScriptManagerImpl(chr).showQuestItemEffectAfterLine(List.of(List.of(2832439, -3), List.of(2637338, 3)));

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr).write(sent.capture());
        assertBytes("EE04 08 02 37382B00 FDFFFFFF 00 1A3E2800 03000000 00 FFFFFFFF", sent.getValue());
    }

    /** bags-use-open-transfer.txt 12:18:08.967: the mount coupon's Say. */
    @Test
    public void theMountCouponsSay() {
        NpcScriptInfo nsi = new NpcScriptInfo();
        nsi.setSpeakerType((byte) 3);
        nsi.setTemplateID(0);
        nsi.setParam((short) 4);
        nsi.setInnerOverrideSpeakerTemplateID(9010000);
        nsi.setSayIndex(1);
        nsi.setText("You learned the #b#s 80012717# #q80012717# #kskill!");

        String hex = PacketBytes.hex(ScriptMan.scriptMessage(nsi, NpcMessageType.SayNext)).replace(" ", "");
        String gms = "03 00 00 00 00 00 00 04 00 00 01 00 00 00 50 7B 89 00 33 00 59 6F 75 20 6C 65 61 72 6E 65 64 20 74 68 "
                + "65 20 23 62 23 73 20 38 30 30 31 32 37 31 37 23 20 23 71 38 30 30 31 32 37 31 37 23 20 23 6B 73 6B 69 6C "
                + "6C 21 00 01 00 00 00 00 00";
        assertEquals(gms.replace(" ", ""), hex.substring(SCRIPT_MESSAGE_HEAD_CHARS));
    }
}
