package net.swordie.ms.life.pet;

import org.junit.Assert;
import org.junit.Test;

public class PetSkillSettingsTest {

    /** The flags the pet window sends (272 0x144aee1c0) and the record keys the client reads back (0x1407d4400). */
    @Test
    public void flagsMapToTheKeysTheClientReads() {
        Assert.assertEquals("autoEat", PetSkillSettings.key(0x100));
        Assert.assertEquals("preventAutoBuff", PetSkillSettings.key(0x80));
        Assert.assertNull(PetSkillSettings.key(0x40));
    }
}
