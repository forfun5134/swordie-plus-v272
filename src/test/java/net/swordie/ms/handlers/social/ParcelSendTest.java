package net.swordie.ms.handlers.social;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

/**
 * What a Duey parcel takes from the sender (audit F-60). Sending part of a throwing-star or bullet set left the
 * sender a set and gave the receiver another: both recharge to full, a copy of the set.
 */
public class ParcelSendTest {

    private static Item item(int itemId, int quantity) {
        Item item = new Item(itemId, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CONSUME, false,
                Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    @Test
    public void aStarSetIsSentWhole() {
        Assert.assertEquals(500, ParcelHandler.sendAmount(item(2070000, 500), 1));
        Assert.assertEquals(200, ParcelHandler.sendAmount(item(2330000, 200), 7)); // bullets
    }

    @Test
    public void otherItemsAreSentInTheQuantityAsked() {
        Assert.assertEquals(30, ParcelHandler.sendAmount(item(2000000, 100), 30));
    }
}
