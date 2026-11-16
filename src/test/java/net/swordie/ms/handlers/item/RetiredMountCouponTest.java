package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.SkillStringInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/**
 * Buffalo Coupon 2430321 names ridingSkillID 80001123 (Item.wz Consume/0243.img), a skill v272 Skill.wz and
 * String.wz no longer have: the coupon is kept and the player told the mount is gone.
 */
public class RetiredMountCouponTest {

    private static final int BUFFALO_COUPON = 2430321;
    private static final int BUFFALO = 80001123;

    private Char use(SkillStringInfo name) {
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).chatMessage(any(String.class));
        doNothing().when(chr).dispose();
        ItemInfo ii = new ItemInfo();
        ii.setRidingSkillId(BUFFALO);
        Item coupon = new Item();
        coupon.setItemId(BUFFALO_COUPON);
        coupon.setQuantity(1);
        try (var skills = mockStatic(SkillData.class); var strings = mockStatic(StringData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(BUFFALO)).thenReturn(null);
            strings.when(() -> StringData.getSkillStringById(BUFFALO)).thenReturn(name);
            strings.when(() -> StringData.getItemStringById(BUFFALO_COUPON)).thenReturn("Buffalo Coupon");
            assertTrue(ItemHandlerModule.handleScriptlessItem(chr, ii, coupon));
        }
        verify(chr, never()).consumeItem(any(Item.class), anyInt());
        verify(chr, never()).addSkill(anyInt(), anyInt(), anyInt());
        return chr;
    }

    @Test
    public void aMountTheClientDataDroppedIsRefusedAsRetired() {
        verify(use(null)).chatMessage("This mount is no longer available.");
    }

    @Test
    public void aNamedMountMissingFromOurSkillTableStaysAServerGap() {
        SkillStringInfo name = new SkillStringInfo();
        name.setName("Buffalo");
        verify(use(name)).chatMessage("This mount can't be added right now.");
    }
}
