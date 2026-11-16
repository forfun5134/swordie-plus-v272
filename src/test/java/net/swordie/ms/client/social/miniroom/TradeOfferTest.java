package net.swordie.ms.client.social.miniroom;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

/**
 * Taking an offer out of the inventory for a trade window (audit F-48). A throwing-star or bullet set is never
 * used up by consumeItem, so the window used to leave it in the inventory, and cancelling gave the offer back as a
 * second set. A set always moves whole, whatever quantity the client sends (other handlers show it sends 1).
 */
public class TradeOfferTest {

    private static final int SUBI = 2070000; // a throwing-star set
    private static final int RED_POTION = 2000000;

    private static Item item(int itemId, int quantity) {
        Item item = new Item(itemId, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CONSUME, false,
                Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    private static Char charWith(Item item) {
        Char chr = new Char();
        chr.setEquippedInventory(new Inventory(InvType.EQUIPPED, 60));
        chr.setConsumeInventory(new Inventory(InvType.CONSUME, 24));
        chr.getConsumeInventory().getItems().add(item); // addItem would ask the database for an id
        return chr;
    }

    @Test
    public void aStarSetIsAlwaysOfferedWhole() {
        Assert.assertEquals(500, MiniRoomModule.offerQuantity(item(SUBI, 500), 1));
    }

    @Test
    public void otherItemsAreOfferedInTheQuantityAsked() {
        Assert.assertEquals(30, MiniRoomModule.offerQuantity(item(RED_POTION, 100), 30));
    }

    @Test
    public void aWholeStarSetPutInATradeLeavesTheInventory() {
        Item set = item(SUBI, 500);
        Char chr = charWith(set);

        MiniRoomModule.takeFromInventory(chr, set, MiniRoomModule.offerQuantity(set, 1));

        Assert.assertNull(chr.getConsumeInventory().getItemBySlot(1));
    }
}
