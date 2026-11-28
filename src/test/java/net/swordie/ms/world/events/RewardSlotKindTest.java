package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningWindows;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.RunRewards.Problem;
import net.swordie.ms.world.events.RunRewards.SlotKind;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** Which items a run step, a Burning Beyond step and a Winter Countdown slot take. */
public class RewardSlotKindTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int POTION = 2000005;
    private static final int ARCANE_SYMBOL = 1712002;
    private static final int SOL_ERDA = 0;
    private static final int PET = 5000000;

    @Test
    public void solErdaIsOnlyForBeyond() {
        assertEquals(Problem.ITEM_UNKNOWN, RunRewards.itemRefusal(SOL_ERDA, SlotKind.RUN).code());
        assertNull(RunRewards.itemRefusal(SOL_ERDA, SlotKind.BEYOND));
        assertEquals(Problem.ITEM_UNKNOWN, RunRewards.itemRefusal(SOL_ERDA, SlotKind.WINTER).code());
    }

    @Test
    public void winterKeepsItsOwnTextForItemZero() {
        assertEquals("No item has the id 0.", RunRewards.itemRefusal(SOL_ERDA, SlotKind.WINTER).text());
    }

    @Test
    public void beyondTakesNoSymbol() {
        assertEquals(Problem.SYMBOL_NOT_GIVEN, RunRewards.itemRefusal(ARCANE_SYMBOL, SlotKind.BEYOND).code());
        assertNull(RunRewards.itemRefusal(ARCANE_SYMBOL, SlotKind.RUN));
        assertNull(RunRewards.itemRefusal(ARCANE_SYMBOL, SlotKind.WINTER));
    }

    @Test
    public void aPetIsNeverARewardAndAPotionAlwaysIs() {
        for (SlotKind kind : SlotKind.values()) {
            assertNotNull(RunRewards.itemRefusal(PET, kind));
            assertEquals(Problem.ITEM_UNKNOWN, RunRewards.itemRefusal(PET, kind).code());
            assertNull(RunRewards.itemRefusal(POTION, kind));
        }
    }

    @Test
    public void everyBurningKindMapsToARunOrBeyondSlot() {
        for (BurningWindows.Kind kind : BurningWindows.Kind.values()) {
            SlotKind expected = kind == BurningWindows.Kind.BEYOND ? SlotKind.BEYOND : SlotKind.RUN;
            assertEquals(kind.name(), expected, SlotKind.of(kind));
        }
    }
}
