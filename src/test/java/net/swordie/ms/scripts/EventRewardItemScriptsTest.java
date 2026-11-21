package net.swordie.ms.scripts;

import net.swordie.ms.client.character.items.GrowthPotions;
import net.swordie.ms.client.character.items.ItemBoxRewards;
import net.swordie.ms.client.character.skills.vmatrix.NodestoneModule;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The use-items handed out by the current events (Hyper Burning MAX / Beyond, New Recruit, Challenger Pass) that
 * Item.wz marks with a {@code spec/script}. Each must either have that script or a native handler; otherwise using it
 * only logs "Could not find script item/consume_<id>" and leaves it in the inventory.
 */
public class EventRewardItemScriptsTest {

    /** Handled in code or by a data table, so no scripts/item file is needed. */
    private static final Set<Integer> NATIVE = Set.of(
            2631527, // Experience Nodestone: NodestoneModule.EXPERIENCE_NODESTONES
            2831239, // Growth Potion (200 - 279): resources/growth-potions.tsv
            2832463  // Permanent Vargr Mount Coupon: ItemInfo.ridingSkillID
    );

    /** Handled by a row in resources/item-box-rewards.tsv, not a script. */
    private static final Set<Integer> DATA_ROW = Set.of(
            2638218, // 1-of-3 Event Ring Selector Coupon
            2832486, // Magic Fireplace Coupon
            2832487  // Antique Bed Coupon
    );

    private static final int[] REWARD_ITEMS = {
            2631527, 2634982, 2637170, 2832263, 2832284, 2832285,
            2638180, 2638218, 2638457, 2639250, 2639826, 2639829,
            2832463, 2832474, 2832481, 2832483, 2832485, 2832486,
            2832487, 2832488, 2832489, 2833509, 2439869, 2637168,
            2638500, 2830255, 2831239, 2831743, 2832350, 2830571
    };

    @Test
    public void everyRewardItemHasAScriptOrANativeHandler() {
        for (int itemId : REWARD_ITEMS) {
            if (DATA_ROW.contains(itemId)) {
                assertNotNull(itemId + " has no item-box-rewards row", ItemBoxRewards.get(itemId));
                continue;
            }
            Path script = Path.of("scripts", "item", "consume_" + itemId + ".py");
            boolean nativeHandler = NATIVE.contains(itemId);
            assertTrue(itemId + " has neither " + script + " nor a native handler", nativeHandler || Files.isRegularFile(script));
        }
    }

    @Test
    public void everyRewardScriptParses() throws Exception {
        try (PythonInterpreter py = new PythonInterpreter()) {
            for (int itemId : REWARD_ITEMS) {
                Path script = Path.of("scripts", "item", "consume_" + itemId + ".py");
                if (!Files.isRegularFile(script)) {
                    continue;
                }
                String source = Files.readString(script);
                assertTrue(itemId + " has an empty script", !source.isBlank());
                py.compile(source, script.toString());
            }
        }
    }

    @Test
    public void nativeRewardItemsAreStillHandled() {
        assertTrue(NodestoneModule.isFixedNodestone(2631527));
        assertTrue(GrowthPotions.isGrowthPotion(2831239));
    }
}
