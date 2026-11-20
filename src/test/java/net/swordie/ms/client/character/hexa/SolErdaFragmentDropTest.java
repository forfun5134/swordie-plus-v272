package net.swordie.ms.client.character.hexa;

import net.swordie.ms.world.WorldType;
import org.junit.Assert;
import org.junit.Test;

/** GMS 272.3: Sol Erda Fragments from Geardock in an Interactive world are tradable; elsewhere nothing changed. */
public class SolErdaFragmentDropTest {

    private static final int GEARDOCK_B1 = 410013703;
    private static final int GEARDOCK_WORKSHOP_8 = 410013725;
    private static final int TALLAHART_TOWN = 410013600;

    @Test
    public void geardockInAnInteractiveWorldDropsTheTradableFragment() {
        Assert.assertEquals(HexaEffects.TRADABLE_FRAGMENT_ITEM, HexaEffects.fragmentItem(WorldType.Normal, GEARDOCK_B1));
        Assert.assertEquals(HexaEffects.TRADABLE_FRAGMENT_ITEM,
                HexaEffects.fragmentItem(WorldType.Normal, GEARDOCK_WORKSHOP_8));
    }

    @Test
    public void geardockInAHeroicWorldIsUnchanged() {
        Assert.assertEquals(HexaEffects.FRAGMENT_ITEM, HexaEffects.fragmentItem(WorldType.Reboot, GEARDOCK_B1));
    }

    @Test
    public void otherGrandisAreasAreUnchanged() {
        Assert.assertEquals(HexaEffects.FRAGMENT_ITEM, HexaEffects.fragmentItem(WorldType.Normal, TALLAHART_TOWN));
    }
}
