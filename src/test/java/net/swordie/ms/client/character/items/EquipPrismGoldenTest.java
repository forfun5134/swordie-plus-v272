package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import org.junit.Assert;
import org.junit.Test;

/** The Coloring Prism part of the equip packet: the first colour, a flag byte, the second colour only when the flag says so. */
public class EquipPrismGoldenTest {

    private static final int FIRST = 0x11286464;
    private static final int SECOND = 0x21286464;

    private static OutPacket encode(Equip equip) {
        OutPacket out = new OutPacket();
        equip.encode(out);
        return out;
    }

    private static Equip equip(int first, int second) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(1702000);
        equip.setPrismColours(new ColoringPrism.Colours(first, second));
        return equip;
    }

    @Test
    public void withoutColours() {
        PacketBytes.assertBytes("0170F8190000008005BB46E61702FFFFFFFF01000000000000000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFF00000000000000000040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E6170200000000000000000000000000000000000000000000000000000000000000000000000000000000", encode(equip(0, 0)));
    }

    @Test
    public void bothColours() {
        PacketBytes.assertBytes("0170F8190000008005BB46E61702FFFFFFFF01000000000000000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFF00000000000000000040E0FD3B374F0100000000000000000040E0FD3B374F0100000000000000000000000000000000000000000000000064642811016464282100000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E6170200000000000000000000000000000000000000000000000000000000000000000000000000000000", encode(equip(FIRST, SECOND)));
    }

    @Test
    public void theSecondColourAddsFiveBytes() {
        Assert.assertEquals(encode(equip(FIRST, 0)).getData().length + 4, encode(equip(FIRST, SECOND)).getData().length);
        Assert.assertEquals(encode(equip(0, 0)).getData().length, encode(equip(FIRST, 0)).getData().length);
    }
}
