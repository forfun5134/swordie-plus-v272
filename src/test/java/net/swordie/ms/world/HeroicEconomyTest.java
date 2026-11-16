package net.swordie.ms.world;

import org.junit.Test;
import static org.junit.Assert.*;

public class HeroicEconomyTest {
    @Test public void ownerMesoSettingGivesTwiceOfficialHeroicAfterComposition() {
        double normalCharacterPercent = 100;
        double savedMesoRate = 2;
        double effectivePercent = HeroicEconomy.monsterMesoRate(WorldType.Reboot,
                normalCharacterPercent * savedMesoRate, 6);
        assertEquals(1200, HeroicEconomy.dropMesoAmount(100, effectivePercent));
    }
    @Test public void monsterFactorStacksWithExistingRatesOnlyOnHeroic() {
        assertEquals(12000D, HeroicEconomy.monsterMesoRate(WorldType.Reboot, 2000D, 6), 0D);
        assertEquals(2000D, HeroicEconomy.monsterMesoRate(WorldType.Normal, 2000D, 6), 0D);
        assertEquals(0D, HeroicEconomy.monsterMesoRate(WorldType.Reboot, 0D, 6), 0D);
        assertEquals(37.5D, HeroicEconomy.monsterMesoRate(WorldType.Reboot, 12.5D, 3), 0D);
    }
    @Test public void crystalFactorPreservesInputAndCannotWrap() {
        assertEquals(5_000_000L, HeroicEconomy.crystalPrice(WorldType.Reboot, 1_000_000L, 5));
        assertEquals(1_000_000L, HeroicEconomy.crystalPrice(WorldType.Normal, 1_000_000L, 5));
        assertEquals(Long.MAX_VALUE, HeroicEconomy.crystalPrice(WorldType.Reboot, Long.MAX_VALUE, 5));
        assertEquals(0, HeroicEconomy.crystalPrice(WorldType.Reboot, 0, 5));
    }
    @Test public void groundMesoAmountsStayWithinTheirPacketRange() {
        assertEquals(12000, HeroicEconomy.dropMesoAmount(100, 12000D));
        assertEquals(Integer.MAX_VALUE, HeroicEconomy.dropMesoAmount(100000,
                HeroicEconomy.monsterMesoRate(WorldType.Reboot, 1_000_000D, Integer.MAX_VALUE)));
        assertEquals(0, HeroicEconomy.dropMesoAmount(100, 0));
    }
}
