package net.swordie.ms.constants;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** GMS v272 shows 0 mesos for every star of Spiegelmann's Ordinary Necklace (2356 Channel 1, 00:13:21.145-00:13:35.379). */
public class StarForceTutorialCostTest {
    private static final int ORDINARY_NECKLACE = 1122444;

    private EquipItemInfo saved;
    private boolean taken;

    private Equip necklace(boolean tutorial, int stars) {
        if (!taken) {
            saved = ItemData.getEquips().get(ORDINARY_NECKLACE);
            taken = true;
        }
        var info = new EquipItemInfo();
        info.setItemId(ORDINARY_NECKLACE);
        info.setrLevel((short) 100);
        info.setTutorial(tutorial);
        ItemData.getEquips().put(ORDINARY_NECKLACE, info);
        Equip equip = new Equip();
        equip.setItemId(ORDINARY_NECKLACE);
        equip.setChuc((short) stars, false);
        return equip;
    }

    @After
    public void restore() {
        if (saved == null) {
            ItemData.getEquips().remove(ORDINARY_NECKLACE);
        } else {
            ItemData.getEquips().put(ORDINARY_NECKLACE, saved);
        }
    }

    @Test
    public void theTutorialNecklaceIsFreeAtEveryStar() {
        for (int stars = 0; stars < 8; stars++) {
            Equip equip = necklace(true, stars);
            assertEquals(0, GameConstants.getEnchantmentMesoCost(equip));
            assertEquals(0, GameConstants.starForceCost(equip, 0, true));
        }
    }

    @Test
    public void otherItemsStillPay() {
        assertTrue(GameConstants.getEnchantmentMesoCost(necklace(false, 5)) > 0);
    }
}
