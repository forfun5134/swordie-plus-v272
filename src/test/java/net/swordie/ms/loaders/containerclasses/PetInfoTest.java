package net.swordie.ms.loaders.containerclasses;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** A pet's skills from its Item.wz info, as GMS sends them in the pet item. */
public class PetInfoTest {

    @Test public void dazzlingHatHasAutoPotionAndBuff() {
        var info = new PetInfo();
        info.setPickupItem(true);
        info.setSweepForDrop(true);
        info.setLongRange(true);
        info.setAutoBuff(true);
        info.setConsumeHP(true);
        info.setConsumeMP(true);
        assertEquals(0xE7, info.getBuiltInSkills());
    }

    @Test public void petWithoutConsumeHasNoAutoPotion() {
        var info = new PetInfo();
        info.setPickupItem(true);
        info.setSweepForDrop(true);
        info.setLongRange(true);
        info.setAutoBuff(true);
        assertEquals(0x87, info.getBuiltInSkills());
    }

    @Test public void puffram() {
        var info = new PetInfo();
        info.setPickupItem(true);
        info.setConsumeHP(true);
        info.setConsumeMP(true);
        assertEquals(0x61, info.getBuiltInSkills());
    }
}
