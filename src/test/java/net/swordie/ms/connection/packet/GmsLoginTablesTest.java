package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** The GMS tables of the login go out as GMS sent them (build 272, Channel 1 at 22:29:34.569). */
public class GmsLoginTablesTest {
    private static final int PROBABILITY_TABLES_BYTES = 2 + 47848;
    private static final int CHAT_COMMAND_LIST_BYTES = 2 + 51235;

    @Test
    public void probabilityTablesAreGmsBytes() {
        List<OutPacket> packets = GmsLoginTables.packets(LoginContextPackets.Slot.BEFORE_DAILY_GIFT_INIT);
        Assert.assertEquals(1, packets.size());
        String hex = PacketBytes.hex(packets.get(0)).replace(" ", "");
        Assert.assertEquals(PROBABILITY_TABLES_BYTES * 2, hex.length());
        Assert.assertTrue(hex.startsWith("2A010D0000001400616269"));
    }

    @Test
    public void chatCommandListIsGmsBytes() {
        List<OutPacket> packets = GmsLoginTables.packets(LoginContextPackets.Slot.LOGIN_SERVER_AFTER_SECURITY_CODE);
        Assert.assertEquals(1, packets.size());
        String hex = PacketBytes.hex(packets.get(0)).replace(" ", "");
        Assert.assertEquals(CHAT_COMMAND_LIST_BYTES * 2, hex.length());
        Assert.assertTrue(hex.startsWith("CC0B4404000005002F66696E6401000000"));
    }

    @Test
    public void passListIsGmsBytes() {
        List<OutPacket> packets = GmsLoginTables.packets(LoginContextPackets.Slot.BEFORE_LOGIN_MESSAGES);
        Assert.assertEquals(1, packets.size());
        PacketBytes.assertBytes("F5 00 04 00 00 00 00 00 00 00 46 B1 56 00 F8 A4 BF 07 03 90 01 00 08 00 70 61 73 73 49 74 65 6D"
                + " 00 C0 CD AB F1 B8 DD 01 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"
                + " 00 00 02 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 03 00 00 00"
                + " 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00", packets.get(0));
    }

    @Test
    public void channelLoginLeavesOutTheChatCommandList() {
        for (LoginContextPackets.Slot slot : LoginContextPackets.channelSlots()) {
            for (OutPacket out : GmsLoginTables.packets(slot)) {
                Assert.assertFalse(slot.name(), PacketBytes.hex(out).replace(" ", "").startsWith("CC0B"));
            }
        }
    }

    @Test
    public void otherSlotsHaveNoTables() {
        Assert.assertTrue(GmsLoginTables.packets(LoginContextPackets.Slot.AFTER_GUILD_RESULT).isEmpty());
    }
}
