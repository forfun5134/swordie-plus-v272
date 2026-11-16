package net.swordie.ms.client.trunk;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Storage lists each tab in the order items were stored; Sort puts each tab in item id order. */
public class TrunkOrderTest {

    private static Item stored(int itemId, InvType invType, int position) {
        Item item = new Item(itemId, position, -1, FileTime.fromType(FileTime.Type.MAX_TIME), invType, false,
                Item.Type.ITEM);
        item.setQuantity(1);
        return item;
    }

    private static List<Integer> ids(Trunk trunk, InvType invType) {
        return trunk.getSortedItems(invType).stream().map(Item::getItemId).collect(Collectors.toList());
    }

    private static Trunk trunk() {
        Trunk trunk = new Trunk(48);
        trunk.setItems(new ArrayList<>(List.of(
                stored(2881300, InvType.CONSUME, 1),
                stored(4001126, InvType.ETC, 2),
                stored(2881257, InvType.CONSUME, 3),
                stored(4000019, InvType.ETC, 4),
                stored(2881258, InvType.CONSUME, 5))));
        return trunk;
    }

    @Test
    public void tabsKeepTheOrderItemsWereStoredIn() {
        Trunk trunk = trunk();
        Assert.assertEquals(List.of(2881300, 2881257, 2881258), ids(trunk, InvType.CONSUME));
        Assert.assertEquals(List.of(4001126, 4000019), ids(trunk, InvType.ETC));
    }

    @Test
    public void sortPutsEachTabInItemIdOrder() {
        Trunk trunk = trunk();
        trunk.sortItems();
        Assert.assertEquals(List.of(2881257, 2881258, 2881300), ids(trunk, InvType.CONSUME));
        Assert.assertEquals(List.of(4000019, 4001126), ids(trunk, InvType.ETC));
    }
}
