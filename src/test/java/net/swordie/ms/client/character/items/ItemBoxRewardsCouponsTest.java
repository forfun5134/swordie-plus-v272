package net.swordie.ms.client.character.items;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** v272 coupons with no item script, checked against their String.wz descriptions (Consume.img). */
public class ItemBoxRewardsCouponsTest {

    private static ItemBoxRewards.Box box(int id) {
        var box = ItemBoxRewards.get(id);
        assertTrue("no row for " + id, box != null);
        return box;
    }

    private static void one(int coupon, int item, int count, int days) {
        var box = box(coupon);
        assertEquals("all", box.mode());
        assertEquals(1, box.rewards().size());
        var r = box.rewards().get(0);
        assertEquals(item, r.itemId());
        assertEquals(count, r.count());
        assertEquals(days, r.days());
    }

    /** "Double-click to receive 100 Rice Drop Soup Coins." */
    @Test
    public void aCountInTheDescriptionIsTheRewardCount() {
        one(2435209, 4310198, 100, 0);
    }

    /** "Double-click to gain 3 Red Cubes (90-Day)." */
    @Test
    public void aDurationInTheDescriptionIsTheRewardDuration() {
        one(2433385, 5062009, 3, 90);
        one(2832398, 1202316, 1, 90);
    }

    /** "Use to obtain the following items: - Hero Cube Chair - Paladin Cube Chair - Dark Knight Cube Chair" */
    @Test
    public void aListedSetGivesEveryItem() {
        var box = box(2831087);
        assertEquals("all", box.mode());
        assertEquals(List.of(3017132, 3017133, 3017134),
                box.rewards().stream().map(ItemBoxRewards.Reward::itemId).toList());
    }

    /** "select and obtain one of the following items" with eight bags listed */
    @Test
    public void aSelectorLetsThePlayerChoose() {
        var box = box(2831774);
        assertTrue(box.isChoice());
        assertEquals(8, box.rewards().size());
    }

    /** 5,000 Spell Traces, a random slot coupon, one use per account, (F) items with (M) ids: not in the table */
    @Test
    public void couponsTheTableCannotMatchStayOut() {
        for (int id : new int[]{2435651, 2435891, 2432606, 2432208, 2434657, 2435617, 2435652, 2432788, 2436460}) {
            assertNull("row for " + id, ItemBoxRewards.get(id));
        }
    }

    @Test
    public void theOlderRowsAreKept() {
        one(2431403, 5044006, 1, 7);
    }

    /** Gender boxes: the (M)/(F) name for androids and chairs, else the id; hats, capes and weapons are for both. */
    @Test
    public void genderBoxesReadTheNameThenTheId() {
        assertEquals(1, ItemBoxRewards.genderOf(1662016, "M-Forcer Android (F)"));
        assertEquals(0, ItemBoxRewards.genderOf(3015650, "Obnoxious-Display-of-Wealth Chair (M)"));
        assertEquals(0, ItemBoxRewards.genderOf(1000070, "Bon-Bon Pony Hat"));
        assertEquals(1, ItemBoxRewards.genderOf(1051366, "Baby Doll Linka"));
        assertEquals(2, ItemBoxRewards.genderOf(1004591, "White Time"));
        assertEquals(2, ItemBoxRewards.genderOf(1102858, "Eternal Clockwork"));
        assertEquals(2, ItemBoxRewards.genderOf(1702624, "Master Time"));
    }

    /** "Lv. 7 Arcane Symbol: Vanishing Journey Coupon": the stars column is the symbol level. */
    @Test
    public void leveledSymbolCouponsGiveThatLevel() {
        var r = box(2638778).rewards().get(0);
        assertEquals(1712001, r.itemId());
        assertEquals(7, r.stars());
    }
}
