package net.swordie.ms.handlers;

import net.swordie.ms.client.character.HeroicNxShop;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CCashShop;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public class HeroicNxFailReasonTest {

    private static final int BUY_FAILED = 15;
    private static final int GIFT_COUPON_TEXT = 24;

    private static int reason(HeroicNxShop.Result result) {
        InPacket packet = new InPacket(CCashShop.message(CashShopHandler.heroicNxFailReason(result)).getData());
        packet.decodeShort();
        assertEquals(BUY_FAILED, packet.decodeByte());
        int reason = packet.decodeByte() & 0xFF;
        assertEquals(0, packet.getUnreadAmount());
        return reason;
    }

    @Test
    public void aFullStorageSaysTooManyCashItemsNotTheGiftCouponText() {
        int reason = reason(HeroicNxShop.Result.NO_SPACE);
        assertEquals(63, reason);
        assertNotEquals(GIFT_COUPON_TEXT, reason);
    }

    @Test
    public void eachFailureUsesItsOwnText() {
        assertEquals(3, reason(HeroicNxShop.Result.INSUFFICIENT_NX));
        assertEquals(77, reason(HeroicNxShop.Result.INSUFFICIENT_POINTS));
        assertEquals(100, reason(HeroicNxShop.Result.LIMIT_REACHED));
        assertEquals(64, reason(HeroicNxShop.Result.RETRY));
    }
}
