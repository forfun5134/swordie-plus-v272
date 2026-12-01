package net.swordie.ms.handlers.item;

import net.swordie.ms.enums.ItemGrade;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class EventPotentialScrollTest {
    @Test
    public void bothLegendaryEventScrollsAcceptUniqueMainPotential() {
        for (int itemId : new int[]{2644100, 2644101, 2644103}) {
            int[] info = ItemUpgradeHandler.potentialScrollInfo(itemId);
            assertEquals(0, info[0]);
            assertEquals(ItemGrade.HiddenLegendary.getVal(), info[1]);
            assertEquals(ItemGrade.HiddenUnique.getVal(), info[2]);
        }
    }
}
