package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.scripts.ScriptManagerImpl;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** USER_CONSUME_HAIR_ITEM_USE_REQUEST: v272 sends short slot, int item, 2 bytes, with no tick in front. */
public class HairCouponRequestTest {
    private static final int COUPON = 2540064;
    private static final short SLOT = 4;
    private static final int SKIN = 2;

    private ScriptManagerImpl scripts;

    private Char player() {
        Char chr = spy(MockUtil.createChar());
        Item coupon = new Item();
        coupon.setItemId(COUPON);
        coupon.setQuantity(1);
        Inventory consume = mock(Inventory.class);
        when(consume.getItemBySlot(SLOT)).thenReturn(coupon);
        doReturn(consume).when(chr).getConsumeInventory();
        doReturn(mock(Inventory.class)).when(chr).getCashInventory();
        scripts = mock(ScriptManagerImpl.class);
        doReturn(scripts).when(chr).getScriptManager();
        doNothing().when(chr).chatMessage(any(String.class));
        doNothing().when(chr).dispose();
        return chr;
    }

    private void use(Char chr, byte[] packet) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(COUPON);
        ii.setCosmeticLook(SKIN);
        try (var items = mockStatic(ItemData.class)) {
            items.when(() -> ItemData.getItemInfoByID(COUPON)).thenReturn(ii);
            ItemHandler.handleUserConsumeHairItemUseRequest(chr, new InPacket(packet));
        }
    }

    /** The GMS v272.2 request for 2540064 in Use slot 4: "04 00 20C22600 0001". */
    @Test
    public void theV272RequestWithoutATickFindsTheCoupon() {
        Char chr = player();
        use(chr, new byte[]{0x04, 0x00, 0x20, (byte) 0xC2, 0x26, 0x00, 0x00, 0x01});
        verify(scripts).changeCharacterLook(SKIN);
    }

    @Test
    public void theOlderRequestWithATickStillFindsTheCoupon() {
        Char chr = player();
        use(chr, new byte[]{0x11, 0x22, 0x33, 0x44, 0x04, 0x00, 0x20, (byte) 0xC2, 0x26, 0x00});
        verify(scripts).changeCharacterLook(SKIN);
    }

    @Test
    public void aSlotThatDoesNotHoldTheCouponChangesNothing() {
        Char chr = player();
        use(chr, new byte[]{0x05, 0x00, 0x20, (byte) 0xC2, 0x26, 0x00, 0x00, 0x01});
        verify(scripts, never()).changeCharacterLook(anyInt());
    }
}
