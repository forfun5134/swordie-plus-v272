package net.swordie.ms.client.character.items;

import org.junit.Assert;
import org.junit.Test;

public class PetItemPickUpTest {

    @Test
    public void pickUpOffSetsOnlyItsBit() {
        PetItem pet = new PetItem();
        pet.setAttribute((short) 0x5);
        Assert.assertTrue(pet.isPickUpOn());

        pet.setPickUpOn(false);
        Assert.assertFalse(pet.isPickUpOn());
        Assert.assertEquals(0x7, pet.getAttribute());

        pet.setPickUpOn(true);
        Assert.assertTrue(pet.isPickUpOn());
        Assert.assertEquals(0x5, pet.getAttribute());
    }
}
