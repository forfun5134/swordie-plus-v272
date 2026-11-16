package net.swordie.ms.client.character.items;

import org.junit.Assert;
import org.junit.Test;

/** The special ring slot (63), where GMS wears a skill ring next to the four ring slots. */
public class SpecialRingSlotTest {

    @Test
    public void slot63IsTheSpecialRingSlot() {
        Assert.assertEquals(BodyPart.SpecialRing, BodyPart.getByVal(63));
    }

    @Test
    public void aRingWithoutASkillDoesNotGoThere() {
        Equip ring = new Equip();
        ring.setItemId(1113149);
        Assert.assertFalse(BodyPart.SpecialRing.matches(ring));
        Assert.assertTrue(BodyPart.Ring1.matches(ring));
    }
}
