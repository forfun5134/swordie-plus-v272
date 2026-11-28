package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import org.junit.Assert;
import org.junit.Test;

import java.util.HexFormat;

import static org.mockito.Mockito.mock;

/** Freestyle Coupon: the equip becomes unisex and carries item state bit 26 in its packet. */
public class FreestyleCouponTest {

    private static final int CAT_SUIT_F = 1051002;
    private static final int UNISEX_HAT = 1002186;

    private static Equip equip(int itemId) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        return equip;
    }

    private static byte[] encode(Equip equip) {
        OutPacket out = new OutPacket();
        equip.encode(out);
        return out.getData();
    }

    @Test
    public void aGenderedEquipBecomesUnisex() {
        Equip suit = equip(CAT_SUIT_F);
        FreestyleCoupon.UseResult result = FreestyleCoupon.apply(suit, CAT_SUIT_F);
        Assert.assertTrue(result.isApplied());
        Assert.assertSame(suit, result.equip());
        Assert.assertTrue(suit.isUnisex());
    }

    @Test
    public void theWrongItemOrAnUnisexOneIsRefused() {
        Assert.assertEquals(FreestyleCoupon.Refusal.NO_ITEM, FreestyleCoupon.apply(null, CAT_SUIT_F).refusal());
        Assert.assertEquals(FreestyleCoupon.Refusal.NO_ITEM,
                FreestyleCoupon.apply(equip(CAT_SUIT_F), CAT_SUIT_F + 1).refusal());
        Equip done = equip(CAT_SUIT_F);
        done.setUnisex(true);
        Assert.assertEquals(FreestyleCoupon.Refusal.ALREADY_UNISEX, FreestyleCoupon.apply(done, CAT_SUIT_F).refusal());
        Assert.assertEquals(FreestyleCoupon.Refusal.ALREADY_UNISEX,
                FreestyleCoupon.apply(equip(UNISEX_HAT), UNISEX_HAT).refusal());
        Item bundle = new Item();
        bundle.setItemId(5150040);
        Assert.assertEquals(FreestyleCoupon.Refusal.NOT_EQUIP, FreestyleCoupon.apply(bundle, 5150040).refusal());
    }

    @Test
    public void anInventoryTheCharacterHasNotIsNoItem() {
        Char chr = mock(Char.class);
        Assert.assertEquals(FreestyleCoupon.Refusal.NO_ITEM,
                FreestyleCoupon.use(chr, InvType.DEC.getVal(), 1, CAT_SUIT_F).refusal());
        Assert.assertEquals(FreestyleCoupon.Refusal.NO_ITEM,
                FreestyleCoupon.use(chr, InvType.EQUIPPED.getVal(), 1, CAT_SUIT_F).refusal());
        Assert.assertEquals(FreestyleCoupon.Refusal.NO_ITEM, FreestyleCoupon.use(chr, 0, 1, CAT_SUIT_F).refusal());
    }

    @Test
    public void theMarkTravelsAsStateBit26() {
        Equip plain = equip(CAT_SUIT_F);
        Equip unisex = equip(CAT_SUIT_F);
        unisex.setUnisex(true);
        byte[] a = encode(plain);
        byte[] b = encode(unisex);
        // the state int joins the other stats: 4 more bytes, 00 00 00 04
        Assert.assertEquals(a.length + 4, b.length);
        Assert.assertTrue(HexFormat.of().formatHex(b).contains("00000004"));
    }
}
