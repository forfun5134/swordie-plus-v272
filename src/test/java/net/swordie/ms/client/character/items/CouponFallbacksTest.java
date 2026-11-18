package net.swordie.ms.client.character.items;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** Which style picker part a script-less beauty coupon opens, from its name. */
public class CouponFallbacksTest {

    @Test
    public void beautyCouponsOpenTheirPart() {
        assertEquals("hair", CouponFallbacks.beautyPart("Master Flora Hair Coupon"));
        assertEquals("hair", CouponFallbacks.beautyPart("Random Beauty Coupon"));
        assertEquals("dye", CouponFallbacks.beautyPart("Hair Color Coupon (VIP) Voucher"));
        assertEquals("dye", CouponFallbacks.beautyPart("Custom Mix Dye Coupon"));
        assertEquals("face", CouponFallbacks.beautyPart("Nexon Star Face Coupon (M)"));
        assertEquals("lens", CouponFallbacks.beautyPart("One-Time Eye Color Coupon"));
        assertEquals("skin", CouponFallbacks.beautyPart("Skin Coupon Voucher"));
    }

    @Test
    public void lookalikesAreNotBeautyCoupons() {
        assertNull(CouponFallbacks.beautyPart("Damage Skin Slot Expansion Coupon"));
        assertNull(CouponFallbacks.beautyPart("Cyan & Black Hayato SS Coupon"));
        assertNull(CouponFallbacks.beautyPart("Froggie Water Slide Chair Coupon"));
        assertNull(CouponFallbacks.beautyPart("Spell Trace x10 Coupon"));
    }
}
