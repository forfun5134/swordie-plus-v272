package net.swordie.ms.client.trunk;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

/** A locker entry that is refunded, used up or unlinked takes its item row with it; one moved out keeps it. */
public class LockerDeleteTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    private static CashItemInfo entry(Trunk trunk, long id, long itemRow) {
        Item item = new Item(5000000, 0, id, FileTime.MAX_TIME(), InvType.CASH, true, Item.Type.ITEM);
        item.setId(itemRow);
        item.setInit(false);
        CashItemInfo cii = new CashItemInfo();
        cii.setId(id);
        cii.setItem(item);
        trunk.getLocker().add(cii);
        return cii;
    }

    /** the stand-in names each delete without its table: the locker row is one, the item row another */
    private long deletes() {
        return database.events.stream().filter("delete"::equals).count();
    }

    @Test
    public void aDeletedEntryTakesItsItemRow() {
        Trunk trunk = new Trunk((byte) 4);
        CashItemInfo cii = entry(trunk, 81001, 82001);

        trunk.deleteCashItem(cii);

        Assert.assertFalse(trunk.getLocker().contains(cii));
        Assert.assertEquals(String.join(" ", database.events), 2, deletes());
    }

    @Test
    public void aMovedEntryKeepsItsItemRow() {
        Trunk trunk = new Trunk((byte) 4);
        CashItemInfo cii = entry(trunk, 81002, 82002);

        trunk.removeCashItem(cii);

        Assert.assertFalse(trunk.getLocker().contains(cii));
        Assert.assertEquals(String.join(" ", database.events), 1, deletes());
    }
}
