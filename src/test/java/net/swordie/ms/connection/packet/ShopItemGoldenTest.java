package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.shop.NpcShopItem;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** One NPC shop row of a plain mesos item, as the shop window reads it. */
public class ShopItemGoldenTest {

    private static final String ROW = "A08601000000000008A214002F000000A0860100000000000040E0FD3B374F010000000080380100"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000040E0FD3B374F01008005BB46E61702000000000100000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000010000"
            + "000100000000000000000000000000000000000000";

    @Test
    public void plainMesosItemRow() {
        NpcShopItem item = new NpcShopItem();
        item.setItemID(1352200);
        item.setPrice(80000);
        item.setTabIndex(47);
        item.setBuyLimit(100000);
        item.setQuantity((short) 1);
        item.setMaxPerSlot((short) 1);
        OutPacket packet = new OutPacket(OutHeader.SHOP_OPEN);
        item.encode(packet, 0);
        assertBytes("AF09" + ROW, packet);
    }
}
