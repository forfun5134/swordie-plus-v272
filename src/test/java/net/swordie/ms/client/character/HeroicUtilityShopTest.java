package net.swordie.ms.client.character;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.enums.CashItemType;
import org.junit.Test;
import static org.junit.Assert.*;

public class HeroicUtilityShopTest {
    @Test public void verifiedCurrentCatalogAndEntryLimits() {
        var offer=HeroicUtilityShop.offer(87000122);
        assertEquals(5252030,offer.itemId());assertEquals(1,offer.quantity());
        assertEquals(7_000_000L,offer.price());assertEquals(1_209_600_000L,offer.durationMillis());
        assertEquals(0,offer.limit());assertEquals("NONE",offer.limitPeriod());
        assertNull(HeroicUtilityShop.offer(87000046));
        assertEquals(2,MonsterPark.WORLD_FREE_CLEARS);assertEquals(7,MonsterPark.CHAR_CLEARS);assertEquals(14,MonsterPark.WORLD_CLEARS);
    }
    @Test public void kronosMesoOffersUseTheirCommodityRows() {
        var apReset=HeroicUtilityShop.offer(87000002);
        assertEquals(5050100,apReset.itemId());assertEquals(98_000_000L,apReset.price());assertEquals(0,apReset.durationMillis());
        var safetyCharm=HeroicUtilityShop.offer(87000021);
        assertEquals(5130000,safetyCharm.itemId());assertEquals(5,safetyCharm.quantity());assertEquals(30L*86_400_000,safetyCharm.durationMillis());
        assertEquals(5L*86_400_000,HeroicUtilityShop.offer(87000006).durationMillis());
        for(int sn:new int[]{87000003,87000004,87000005,87000020,87000022,87000024,87000028,87000029,87000030,87000092})assertNotNull(sn+" missing",HeroicUtilityShop.offer(sn));
    }
    @Test public void nativeMesoResultHasVerifiedShape() {
        var result=new InPacket(CCashShop.buyNormalDone().getData());result.decodeShort();
        assertEquals(84,result.decodeByte());assertEquals(0,result.decodeInt());assertEquals(0,result.getUnreadAmount());
        var failed=new InPacket(CCashShop.buyNormalFailed(CashItemType.FailReason_NoRemainMeso).getData());failed.decodeShort();
        assertEquals(85,failed.decodeByte());assertEquals(34,failed.decodeByte());assertEquals(0,failed.getUnreadAmount());
    }
}
