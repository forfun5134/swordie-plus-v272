package net.swordie.ms.client.trunk;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * What storage may add onto a stack it already holds (audit F-50). Storing a part-used throwing-star or bullet set
 * next to another part-used set of the same kind added the stars together, and one set was gone.
 */
public class TrunkStackTest {

    private static final int SUBI = 2070000; // a throwing-star set

    private static Item item(int itemId, int quantity) {
        Item item = new Item(itemId, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CONSUME, false,
                Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    /** the item's data, so a stored stack below slotMax is one getItemByItemID would add onto */
    private static void info(int itemId, int slotMax) {
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setSlotMax(slotMax);
        ItemData.addItemInfo(info);
    }

    private static Trunk trunkWith(Item stored) {
        Trunk trunk = new Trunk(4);
        trunk.setItems(new ArrayList<>(List.of(stored))); // getItems would ask the database
        return trunk;
    }

    @Test
    public void starAndBulletSetsAreNeverAddedTogether() {
        Assert.assertFalse(Trunk.stacks(2070000)); // Subi throwing stars
        Assert.assertFalse(Trunk.stacks(2330000)); // bullets
    }

    @Test
    public void otherItemsStillStack() {
        Assert.assertTrue(Trunk.stacks(2000000)); // a potion
        Assert.assertTrue(Trunk.stacks(4000000)); // an etc item
    }

    /**
     * addItem adds onto what stackFor finds; it isn't called here, as a new row gets its id from the database. (A
     * potion's case isn't tested: the stack lookup reads ItemConstants, which loads from the database.)
     */
    @Test
    public void aSecondStarSetIsNotAddedOntoAPartUsedOne() {
        info(SUBI, 800);

        Assert.assertNull(trunkWith(item(SUBI, 300)).stackFor(item(SUBI, 500)));
    }
}
