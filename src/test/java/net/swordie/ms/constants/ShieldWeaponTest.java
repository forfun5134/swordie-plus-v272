package net.swordie.ms.constants;

import net.swordie.ms.enums.WeaponType;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Which weapons a shield can be worn with. A claw takes one (a Night Lord with a Dragon Khanjar, 1092049): the client
 * lets the shield into the slot, and the server refused it as an invalid position. From knightranger (MR !19).
 */
public class ShieldWeaponTest {

    @Test
    public void aClawTakesAShield() {
        assertTrue(ItemConstants.canWearShield(WeaponType.Claw));
    }

    @Test
    public void oneHandedWeaponsStillTakeAShield() {
        assertTrue(ItemConstants.canWearShield(WeaponType.Dagger));
        assertTrue(ItemConstants.canWearShield(WeaponType.OneHandedSword));
        assertTrue(ItemConstants.canWearShield(WeaponType.None));
    }

    @Test
    public void twoHandedWeaponsStillDoNot() {
        assertFalse(ItemConstants.canWearShield(WeaponType.TwoHandedSword));
        assertFalse(ItemConstants.canWearShield(WeaponType.Bow));
    }
}
