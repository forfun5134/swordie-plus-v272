package net.swordie.ms.client.character;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CCashShop;
import org.junit.Test;
import static org.junit.Assert.*;

public class RewardPointShopTest {
    @Test public void catalogSeparatesItemExpiryFromPetLife() {
        var water=RewardPointShop.offer(110300069);
        assertEquals(5689000,water.itemId());assertEquals(2400,water.price());assertEquals(604800000L,water.durationMillis());assertEquals(0,water.limit());
        var pet=RewardPointShop.offer(110300093);
        assertEquals(5002713,pet.itemId());assertEquals(4900,pet.price());assertEquals(1,pet.limit());assertEquals(90,pet.petLifeDays());assertEquals(0,pet.durationMillis());
        assertEquals(20,RewardPointShop.offer(110300099).limit());assertNull(RewardPointShop.offer(87000122));
    }
    @Test public void heroicMapleRewardsOffersUseTheirOfficialCommodityRows() {
        var glowing=RewardPointShop.offer(110300067);
        assertEquals(5062028,glowing.itemId());assertEquals(1200,glowing.price());assertEquals(5,glowing.limit());assertEquals("MONTHLY",glowing.period());assertEquals(7L*86400000,glowing.durationMillis());
        assertEquals(2200,RewardPointShop.offer(110300068).price());
        var hairSlot=RewardPointShop.offer(110300035);
        assertEquals(5553000,hairSlot.itemId());assertEquals(1000,hairSlot.price());assertEquals(2,hairSlot.limit());assertEquals(90L*86400000,hairSlot.durationMillis());
        var cape=RewardPointShop.offer(110300084);
        assertEquals(1102039,cape.itemId());assertEquals(1800,cape.price());assertEquals(0,cape.limit());assertEquals("NONE",cape.period());assertEquals(90L*86400000,cape.durationMillis());
        for(int sn:new int[]{110300036,110300085,110300086,110300087,110300088,110300089,110300090,110300091,110300092,110300100})assertNotNull(sn+" missing",RewardPointShop.offer(sn));
        assertNull("Interactive-only offers stay out of the Heroic shop",RewardPointShop.offer(110300074));
        for(int sn:new int[]{110300096,110300097,110300098})assertNull("The 6,400 RP pets are Interactive-only",RewardPointShop.offer(sn));
    }
    @Test public void v271FailureReasonsUseTheCurrentClientTable() {
        var packet=new InPacket(CCashShop.rewardPointPurchaseFailed(RewardPointShop.Result.INSUFFICIENT_POINTS).getData());
        assertEquals(2753,packet.decodeShort());assertEquals(15,packet.decodeByte());assertEquals(77,packet.decodeByte());assertEquals(0,packet.getUnreadAmount());
    }
}
