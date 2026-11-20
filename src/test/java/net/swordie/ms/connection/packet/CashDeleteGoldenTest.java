package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * GMS's answer to deleting a Cash Shop locker item (friend loose logs, Delete Cash Item.txt 12:41:43.008): the item's
 * cash SN the client sent, not the locker row's id, so the client takes the item off its list.
 */
public class CashDeleteGoldenTest {
    private static final long SN = 0x2104A63BL;
    private static final long LOCKER_ROW_ID = 77;

    @Test
    public void deleteEchoesTheCashSn() {
        Item item = new Item();
        item.setId(SN);
        CashItemInfo deleted = new CashItemInfo();
        deleted.setId(LOCKER_ROW_ID);
        deleted.setItem(item);
        assertBytes("C10A 4E 3B A6 04 21 00 00 00 00 00 00 00 00", CCashShop.rebateDone(deleted));
    }
}
