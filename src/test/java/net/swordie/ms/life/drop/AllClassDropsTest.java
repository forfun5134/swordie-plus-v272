package net.swordie.ms.life.drop;

import net.swordie.ms.loaders.DataTable;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/**
 * The Showa and Ninja Castle items the research documents as dropping for every class in Heroic keep dropping in
 * class-only worlds, for their own monster only.
 */
public class AllClassDropsTest {

    private static final int UNLISTED_ITEM = 1302000;

    private static List<DataTable.Row> rows() {
        return DataTable.read("equip-drop-all-classes").rows();
    }

    @Test
    public void everyListedItemDropsForEveryClassFromItsMonster() {
        Assert.assertFalse("the list is empty", rows().isEmpty());
        for (DataTable.Row r : rows()) {
            Assert.assertTrue("line " + r.line(), AllClassDrops.allows(r.i("mob"), r.i("item")));
        }
    }

    @Test
    public void otherItemsOfThatMonsterDoNot() {
        int mob = rows().get(0).i("mob");

        Assert.assertFalse(AllClassDrops.allows(mob, UNLISTED_ITEM));
    }

    @Test
    public void aListedItemFromAnotherMonsterDoesNot() {
        int item = rows().get(0).i("item");

        Assert.assertFalse(AllClassDrops.allows(0, item));
    }
}
