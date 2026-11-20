package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** GMS v272's answer to moving a Cash Shop locker item into the inventory (gms-1112-v272-friend1112b lethe 4.txt, 20:31:48.527). */
public class CashMoveToInventoryV272GoldenTest {
    private static final int ITEM_ID = 5252030;
    private static final int SLOT = 5;
    private static final long SN = 996339;
    private static final long EXPIRE_FILETIME = 0x01DD7E1FD3A2CA10L;

    @Test
    public void moveLockerItemToSlotMatchesGms() {
        Item item = new Item(ITEM_ID, SLOT, SN, FileTime.fromEpochMillis(FileTime.fromClientFileTime(EXPIRE_FILETIME)),
                InvType.CASH, true, Item.Type.ITEM);
        item.setId(SN);
        item.setQuantity(1);
        assertBytes("C10A 25 01 05 00 02 BE 23 50 00 01 F3 33 0F 00 00 00 00 00 10 CA A2 D3 1F 7E DD 01 FF FF FF FF 00 01 00"
                + " 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00",
                CCashShop.resMoveLtoSDone(item));
    }
}
