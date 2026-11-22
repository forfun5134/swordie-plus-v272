package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.shop.NpcShopItem;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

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

    /**
     * A v272 Operation Ultima row prices a Plasma Heart at 3,000,000,000 mesos. The client reads the price as an
     * int64, so every byte has to survive: 3,000,000,000 little endian is 00 5E D0 B2 00 00 00 00.
     */
    @Test
    public void aMesoPricePastIntRangeKeepsAllItsBytes() {
        NpcShopItem item = new NpcShopItem();
        item.setItemID(1672099);
        item.setPrice(3_000_000_000L);
        item.setTabIndex(44);
        item.setBuyLimit(100000);
        item.setQuantity((short) 1);
        item.setMaxPerSlot((short) 1);
        OutPacket packet = new OutPacket(OutHeader.SHOP_OPEN);
        item.encode(packet, 0);
        String hex = PacketBytes.hex(packet).replace(" ", "");
        assertTrue("price bytes missing: " + hex, hex.contains("005ED0B200000000"));
        assertEquals(3_000_000_000L, item.getPrice());
    }

    /**
     * A row with no sell window in the database carries a null date; the client wants the zero/max sentinels, and
     * the end date must not follow the start date's state.
     */
    @Test
    public void aRowWithNoSellWindowReadsAsAlwaysOpen() {
        NpcShopItem item = new NpcShopItem();
        item.setSellStart(null);
        item.setSellEnd(null);
        assertEquals(net.swordie.ms.util.FileTime.fromType(net.swordie.ms.util.FileTime.Type.ZERO_TIME),
                item.getSellStart());
        assertEquals(net.swordie.ms.util.FileTime.fromType(net.swordie.ms.util.FileTime.Type.MAX_TIME),
                item.getSellEnd());

        NpcShopItem openEnded = new NpcShopItem();
        openEnded.setSellStart(net.swordie.ms.util.FileTime.fromDate(java.time.LocalDateTime.of(2026, 11, 11, 0, 0)));
        openEnded.setSellEnd(null);
        assertEquals(net.swordie.ms.util.FileTime.fromType(net.swordie.ms.util.FileTime.Type.MAX_TIME),
                openEnded.getSellEnd());
    }
}
