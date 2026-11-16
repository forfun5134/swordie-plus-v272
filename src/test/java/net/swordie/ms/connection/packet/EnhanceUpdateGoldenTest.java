package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class EnhanceUpdateGoldenTest {

    private static final String ITEM = "011E8A120000008005BB46E61702FFFFFFFF017300000002000200050005005C0001021D0009080001FFE700000000000000000110000082250000000000005B000000000100000000000000000000000000000000FFFFFFFFFFFF00350600890300000040E0FD3B374F0100000000000000000040E0FD3B374F010000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E61702000000000000000000000000000000000000017300000002000200050005000200";

    private static Equip equipped() {
        Equip equip = new Equip() {
            @Override
            public void encode(OutPacket outPacket) {
                outPacket.encodeArr(ITEM);
            }
        };
        equip.setInvType(InvType.EQUIPPED);
        equip.setBagIndex(11);
        equip.setType(Item.Type.EQUIP);
        return equip;
    }

    @Test
    public void enhancedItemIsRemovedAndAddedWithTheUpdateCount() {
        assertBytes("9600" + "010002000000000301F5FF0001F5FF" + ITEM + "05", WvsContext.inventoryReplace((short) -11, equipped(), (byte) 5));
        assertBytes("9600" + "010002000000000301F5FF0001F5FF" + ITEM + "0A", WvsContext.inventoryReplace((short) -11, equipped(), (byte) 10));
    }

    @Test
    public void otherEquipUpdatesKeepTheirFixedByte() {
        assertBytes("960001000100000000" + "03" + "01F5FF" + "02", WvsContext.inventoryOperation(true, false,
                InventoryOperation.Remove, (short) -11, (short) 0, 0, equipped()));
    }

    @Test
    public void starForceWindowCosts() {
        Equip equip = new Equip();
        String discounted = "A90134" + "CA3A000000000000" + "FC53000000000000" + "FC53000000000000" + "0000000000000000" + "000000" + "B6030000";
        String plain = "A90134" + "E803000000000000" + "E803000000000000" + "0000000000000000" + "0000000000000000" + "000000" + "B6030000";
        String hexDiscounted = PacketBytes.hex(FieldPacket.hyperUpgradeDisplay(equip, true, 15050, 21500, new int[]{950, 3}, false, false, 0)).replace(" ", "");
        String hexPlain = PacketBytes.hex(FieldPacket.hyperUpgradeDisplay(equip, true, 1000, 1000, new int[]{950, 3}, false, false, 0)).replace(" ", "");
        Assert.assertTrue(hexDiscounted, hexDiscounted.startsWith(discounted));
        Assert.assertTrue(hexPlain, hexPlain.startsWith(plain));
    }
}
