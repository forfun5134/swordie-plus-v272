package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Cash Shop entry records as GMS v272 sent them (friend v272 logs, gms-1112-v272-friend1112 Cash Shop.txt, 19:04:49.410). */
public class CashShopEntryGoldenTest {

    @Test
    public void emptyType6List() {
        // CASH_SHOP_CASH_ITEM_RESULT 3 bytes: type 6 and an empty short list
        assertBytes("C10A" + "06" + "0000", CCashShop.unk6());
    }

    @Test
    public void wishListType8() {
        // CASH_SHOP_CASH_ITEM_RESULT 49 bytes: type 8 and twelve empty slots
        assertBytes("C10A" + "08" + "00".repeat(48), CCashShop.wishList(CCashShop.WISH_LOAD_DONE, null));
    }
}
