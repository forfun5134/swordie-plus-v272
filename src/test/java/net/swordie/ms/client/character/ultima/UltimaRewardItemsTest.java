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

    /**
     * The Complete Sylph Ring only takes 2643116-2643127; the 2643002-2643007 stones fit the pendant, not the ring.
     * The coupon picks one ring, then one stone type, and gives 10 of it.
     */
    @Test
    public void theSylphCouponGivesTheRingStones() throws IOException {
        String text = script("consume_2636705.py");
        // the comment explains which stones fit the pendant; only the code decides what is given
        String code = String.join("\n", text.lines().filter(l -> !l.trim().startsWith("#")).toList());
        for (int stone = 2643116; stone <= 2643127; stone++) {
            assertTrue("stone " + stone, code.contains(String.valueOf(stone)));
        }
        for (int pendantStone = 2643002; pendantStone <= 2643007; pendantStone++) {
            assertFalse("pendant stone " + pendantStone, code.contains(String.valueOf(pendantStone)));
        }
        assertTrue(code.contains("STONE_COUNT = 10"));
    }

    /** The Arcane and Sacred coupons keep their typed quantity; no "use all" choice (reverted by request). */
    @Test
    public void theSymbolCouponsKeepTheirQuantityDialog() throws IOException {
        for (String name : new String[]{"consume_2630437.py", "_sacred_symbol_selector.py"}) {
            String text = script(name);
            assertTrue(name, text.contains("sendAskNumber"));
            assertFalse(name, text.contains("#L2#"));
        }
    }

    /** 2831743 is the v272 Symbol Selector Coupon id; with no item script it uses the row and box_selector's quantity. */
    @Test
    public void theV272SymbolSelectorRowIsThere() {
        ItemBoxRewards.Box box = ItemBoxRewards.get(2831743);
        assertNotNull(box);
        assertTrue(box.isChoice());
        assertEquals(List.of(2630437, 2633336),
                box.rewards().stream().map(ItemBoxRewards.Reward::itemId).toList());
        assertEquals(List.of(5, 2), box.rewards().stream().map(ItemBoxRewards.Reward::count).toList());
        // a script would take precedence over the row and open one coupon per dialog
        assertFalse(Files.exists(Path.of("scripts", "item", "consume_2831743.py")));
    }

    /** The Challenger rings come at level 4 (defaultSlotLevel), so their skills are added at level 4. */
    @Test
    public void theChallengerRingsComeAtLevelFour() {
        assertEquals(4, net.swordie.ms.constants.ItemConstants.getDefaultSlotLevel(1113344));
        assertEquals(4, net.swordie.ms.constants.ItemConstants.getDefaultSlotLevel(1113345));
    }

    /** The Continuous Ring's buff is applied on attack; the Restraint Ring's skill was already handled. */
    @Test
    public void theContinuousRingAppliesItsBuff() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "net", "swordie", "ms", "client", "jobs",
                "common", "OzSkillHandler.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("CONTINUOUS_RING_BUFF = 80003342"));
        assertTrue(source.contains("putCharacterStatValue(IndiePADR, pad)"));
        assertTrue(source.contains("putCharacterStatValue(IndieBDR, bdr)"));
    }

    /** The Sylph stones can be double-clicked, since the Enhance window refuses the ring. */
    @Test
    public void theSylphStonesCanBeDoubleClicked() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "net", "swordie", "ms", "handlers", "item",
                "ItemHandlerModule.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("useSylphRingStone(chr, item)"));
        assertTrue(source.contains("SYLPH_RING_STONE_FIRST = 2643116"));
    }

    /** The Challenger ring selectors: Lv. 3/4 at their tier and gated by the Challenger World, Lv. 5 lists the rings. */
    @Test
    public void theChallengerRingSelectorsHaveTheirLists() throws IOException {
        String shared = script("_challenger_ring_selector.py");
        assertTrue(shared.contains("2832310: (3, [1113344, 1113345])"));
        assertTrue(shared.contains("2639051: (4, [1113344, 1113345])"));
        for (int ring : new int[]{1113122, 1113329, 1113113, 1113114, 1113115, 1113116, 1113098, 1113108, 1113104}) {
            assertTrue("ring " + ring, shared.contains(String.valueOf(ring)));
        }
        assertTrue(shared.contains("ChallengerWorld.isChallenger(chr)"));
        assertTrue(shared.contains("sm.giveRingAtLevel(rings[selection], level)"));
        for (int item : new int[]{2832310, 2639051, 2637912}) {
            assertTrue("coupon " + item, script("consume_" + item + ".py").contains("_challenger_ring_selector.py"));
        }
    }

    /** The extraction coupon grants a tradable copy of the skin, not the untradable coupon that applied it. */
    @Test
    public void theExtractionCouponGrantsATradableSkin() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "net", "swordie", "ms", "handlers", "item",
                "ItemHandlerModule.java"), StandardCharsets.UTF_8);
        assertTrue(source.contains("DamageSkinConstants.getTradeableItemIdByDmgSkinId(skinId)"));
        // the table's own choice: skin 20 (Halloween) has the tradable 2438178, not the tradable-less 2431969
        assertEquals(2438178, net.swordie.ms.constants.DamageSkinConstants.getTradeableItemIdByDmgSkinId(20));
        assertEquals(2438160, net.swordie.ms.constants.DamageSkinConstants.getTradeableItemIdByDmgSkinId(1));
        assertTrue(Files.readString(Path.of("resources", "data", "damage-skin-items.tsv"), StandardCharsets.UTF_8)
                .startsWith("# Damage skin item that can be traded"));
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
