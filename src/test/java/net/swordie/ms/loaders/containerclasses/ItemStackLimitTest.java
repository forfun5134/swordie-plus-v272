package net.swordie.ms.loaders.containerclasses;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.DropPickupMessageType;
import net.swordie.ms.enums.InvType;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.assertEquals;

public class ItemStackLimitTest {
    private static final int SPELL_TRACE_SLOT_MAX = 90_000;
    private static final int COIN = 4310180;
    private static final int COIN_SLOT_MAX = 99_999;

    private static ItemInfo info(int itemId, int slotMax) {
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(InvType.ETC);
        info.setSlotMax(slotMax);
        return info;
    }

    @Test
    public void spellTracesStackToTheGameData() {
        assertEquals(SPELL_TRACE_SLOT_MAX, info(ItemConstants.SPELL_TRACE_ID, SPELL_TRACE_SLOT_MAX).getSlotMax());
    }

    @Test
    public void coinsStackToTheGameData() {
        ItemInfo coin = info(COIN, COIN_SLOT_MAX);
        assertEquals(COIN_SLOT_MAX, coin.getSlotMax());
        assertEquals(COIN_SLOT_MAX, coin.getDataSlotMax());
    }

    @Test
    public void aBigPickupKeepsItsAmount() {
        int picked = 50_000;
        OutPacket out = new OutPacket();
        MessagePacket.dropPickupMessage(ItemConstants.SPELL_TRACE_ID, 0, DropPickupMessageType.Item, (short) 0, picked)
                .encode(out);
        ByteBuffer data = ByteBuffer.wrap(out.getData()).order(ByteOrder.LITTLE_ENDIAN);
        int quantityAt = data.limit() - Integer.BYTES - Byte.BYTES; // the item id, the quantity, then the bag byte
        assertEquals(picked, data.getInt(quantityAt));
    }
}
