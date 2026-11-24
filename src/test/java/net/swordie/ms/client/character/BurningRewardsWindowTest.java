package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.loaders.RewardDisplayData;
import net.swordie.ms.loaders.RewardDisplayData.Slot;
import net.swordie.ms.loaders.RewardDisplayData.SlotKind;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The shipped rewards cover every slot the client's gift windows draw, held-back ones included. */
public class BurningRewardsWindowTest {
    private static final int SLOT_DIGITS = 10;
    private static final String LEVEL_PREFIX = "Lv.";
    private static final int BEYOND_270 = 270;
    private static final int BEYOND_265 = 265;
    private static final int ARCUS_COUPON = 2639960;
    private static final int ODIUM_COUPON = 2639961;
    private static final int COUPON_LEVEL = 5;
    private static final int ARCANE_SYMBOL_LEVEL = 10;
    private static final int SACRED_SYMBOL = 1713000;
    private static final int SACRED_LEVEL = 260;

    private static Kind kindOf(Slot slot) {
        return slot.kind() == SlotKind.HYPER ? Kind.HYPER : Kind.BEYOND;
    }

    private static List<Slot> windowSlots() {
        return RewardDisplayData.slots().stream()
                .filter(s -> (s.kind() == SlotKind.HYPER || s.kind() == SlotKind.BEYOND) && s.qrexKey() > 0).toList();
    }

    private static Reward find(Kind kind, int level, int slot) {
        return BurningRewards.all().stream()
                .filter(r -> r.kind() == kind && r.level() == level && r.slot() == slot).findFirst().orElse(null);
    }

    @Test
    public void everyWindowSlotHasAReward() {
        assertTrue(windowSlots().size() > 0);
        for (Slot s : windowSlots()) {
            Reward r = find(kindOf(s), s.level(), s.qrexKey() % SLOT_DIGITS);
            assertTrue(s.window() + " " + s.level() + " " + s.qrexKey(), r != null);
        }
    }

    @Test
    public void heldBackSlotsAreGiven() {
        Reward arcus = find(Kind.BEYOND, BEYOND_265, 1);
        assertEquals(ARCUS_COUPON, arcus.item());
        assertEquals(COUPON_LEVEL, arcus.symbolLevel());
        assertEquals(ODIUM_COUPON, find(Kind.BEYOND, BEYOND_270, 1).item());
        for (Slot s : windowSlots()) {
            if (s.kind() == SlotKind.HYPER && s.clientText().startsWith(LEVEL_PREFIX)) {
                Reward r = find(Kind.HYPER, s.level(), s.qrexKey() % SLOT_DIGITS);
                assertEquals(s.clientItem(), r.item());
                assertEquals(Integer.parseInt(s.clientText().substring(LEVEL_PREFIX.length())), r.symbolLevel());
            }
        }
        Reward sacred = find(Kind.HYPER, SACRED_LEVEL, 3);
        assertEquals(SACRED_SYMBOL, sacred.item());
        assertEquals(COUPON_LEVEL, sacred.symbolLevel());
        assertEquals(ARCANE_SYMBOL_LEVEL, find(Kind.HYPER, 210, 1).symbolLevel());
    }
}
