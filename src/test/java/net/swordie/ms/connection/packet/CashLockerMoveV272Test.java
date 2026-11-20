package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.Test;
import org.mockito.Mockito;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * moving between the Cash Shop locker and the inventory. The v272.2 client reads one byte more at the end of
 * both results than v271 did (and ignores it); a short packet disconnects with Error 38. The item and the locker entry
 * are stand-ins that write nothing, so only the frame is checked.
 */
public class CashLockerMoveV272Test {

    @Test
    public void lockerToInventoryEndsWithTheV272Byte() {
        Item item = Mockito.mock(Item.class);
        Mockito.when(item.getBagIndex()).thenReturn(3);
        // type 0x25, exclusive request, slot 3, (item), no SNs, no bonus item, the v272 byte
        assertBytes("C10A 25 01 0300 00000000 00 00", CCashShop.resMoveLtoSDone(item));
    }

    @Test
    public void inventoryToLockerEndsWithTheV272Byte() {
        CashItemInfo cii = Mockito.mock(CashItemInfo.class);
        // type 0x27, no extra item, (locker entry), the v272 byte
        assertBytes("C10A 27 00 00", CCashShop.resMoveStoLDone(cii, null));
    }
}
