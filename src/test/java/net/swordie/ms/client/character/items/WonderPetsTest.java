package net.swordie.ms.client.character.items;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WonderPetsTest {
    @Test
    public void bothWonderberriesAreBoxes() {
        assertTrue(WonderPets.isWonderberry(WonderPets.WONDERBERRY));
        assertTrue(WonderPets.isWonderberry(WonderPets.WONDERBERRY_2));
        assertFalse(WonderPets.isWonderberry(WonderPets.LUNA_CRYSTAL));
    }
}
