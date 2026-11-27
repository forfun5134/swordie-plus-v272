package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.items.ItemBoxRewards;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The Operation Ultima reward items that were broken or unusable: the symbol selector's row, the Sylph coupon's
 * stones, the Trait Boost Potions, the selective 8-slot coupon and the one-dialog stack opening of a selector.
 */
public class UltimaRewardItemsTest {

    private static final Path ITEM_SCRIPTS = Path.of("scripts", "item");

    private static String script(String name) throws IOException {
        Path p = ITEM_SCRIPTS.resolve(name);
        assertTrue("missing " + p, Files.exists(p));
        return Files.readString(p, StandardCharsets.UTF_8);
    }

    /** The Symbol Selector Coupon names 5 Arcane and 2 Sacred coupons, not the older 2437750/2633616 pair. */
    @Test
    public void theSymbolSelectorRowIsTheOneTheDescriptionNames() {
        ItemBoxRewards.Box box = ItemBoxRewards.get(2637464);
        assertNotNull(box);
        assertTrue(box.isChoice());
        assertEquals(List.of(2630437, 2633336),
                box.rewards().stream().map(ItemBoxRewards.Reward::itemId).toList());
        assertEquals(List.of(5, 2), box.rewards().stream().map(ItemBoxRewards.Reward::count).toList());
    }

    /** The Complete Sylph Ring only takes 2643116-2643127; the 2643002-2643007 stones fit the pendant, not the ring. */
    @Test
    public void theSylphCouponGivesTheRingStones() throws IOException {
        String text = script("consume_2636705.py");
        // the comment explains which stones fit the pendant; only the code decides what is given
        String code = String.join("\n", text.lines().filter(l -> !l.trim().startsWith("#")).toList());
        // the ring's onlyUpgrade list, 2643116-2643127
        assertTrue(code, code.contains("range(2643116, 2643128)"));
        for (int pendantStone = 2643002; pendantStone <= 2643007; pendantStone++) {
            assertFalse("pendant stone " + pendantStone, code.contains(String.valueOf(pendantStone)));
        }
    }

    /** Every "select one trait" Trait Boost Potion runs the shared menu; 2437032 was reported as usable but had none. */
    @Test
    public void everySelectOneTraitPotionHasItsMenu() throws IOException {
        for (int item : new int[]{2433604, 2434034, 2436273, 2436595, 2437032, 2632054}) {
            assertTrue("potion " + item, script("consume_" + item + ".py").contains("_trait_boost_potion.py"));
        }
    }

    /** The Selective 8-slot Coupon chooses a tab and adds 8 slots, the same path the working 2634366 uses. */
    @Test
    public void theSelectiveEightSlotCouponChoosesATab() throws IOException {
        String text = script("consume_2436783.py");
        assertTrue(text.contains("SLOTS = 8"));
        assertTrue(text.contains("SlotCoupons.useOn(chr, parentID"));
        assertTrue(text.contains("InvType.EQUIP"));
        assertTrue(text.contains("InvType.CONSUME"));
        assertTrue(text.contains("InvType.INSTALL"));
        assertTrue(text.contains("InvType.ETC"));
    }

    /** A stack of selector coupons opens with one choice and one quantity, not one dialog per coupon. */
    @Test
    public void aSelectorStackOpensInOneDialog() throws IOException {
        String text = script("box_selector.py");
        assertTrue(text.contains("getQuantityOfItem(parentID)"));
        assertTrue(text.contains("sendAskNumber"));
        assertTrue(text.contains("openChoice"));
    }

    /** The Knights box gives the event's only Knight Label Ring and Knight Chat Ring. */
    @Test
    public void theKnightsBoxGivesItsLabelAndChatRing() {
        ItemBoxRewards.Box box = ItemBoxRewards.get(2634927);
        assertNotNull(box);
        assertFalse(box.isChoice());
        assertEquals(List.of(1115357, 1115257),
                box.rewards().stream().map(ItemBoxRewards.Reward::itemId).toList());
    }

    /** The damage skin extraction coupon is handled by the server, not left to a missing script. */
    @Test
    public void theDamageSkinExtractionCouponHasAHandler() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "net", "swordie", "ms", "handlers", "item",
                "ItemHandlerModule.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("DAMAGE_SKIN_EXTRACTION = 2639043"));
        assertTrue(source.contains("extractDamageSkin(chr, item)"));
    }
}
