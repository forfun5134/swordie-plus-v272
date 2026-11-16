package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.constants.JobConstants.JobEnum;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

public class ZeroOtherWeaponTest {

    private static final int LAZULI = 1572000;
    private static final int LAPIS = 1562000;
    private static final int SWORD = 1302000;
    private static final int LAZULI_SLOT = 11;
    private static final int LAPIS_SLOT = 10;

    private static Equip equip(int itemId, int slot) {
        Equip equip = Mockito.mock(Equip.class);
        Mockito.when(equip.getItemId()).thenReturn(itemId);
        Mockito.when(equip.getBagIndex()).thenReturn(slot);
        return equip;
    }

    private static Char zero(int job, Equip lazuli, Equip lapis) {
        Char chr = Mockito.mock(Char.class);
        Inventory equipped = Mockito.mock(Inventory.class);
        Mockito.when(chr.getJob()).thenReturn((short) job);
        Mockito.when(chr.getEquippedInventory()).thenReturn(equipped);
        Mockito.when(equipped.getItemBySlot(LAZULI_SLOT)).thenReturn(lazuli);
        Mockito.when(equipped.getItemBySlot(LAPIS_SLOT)).thenReturn(lapis);
        return chr;
    }

    @Test
    public void eachZeroWeaponFindsTheOther() {
        Equip lazuli = equip(LAZULI, LAZULI_SLOT);
        Equip lapis = equip(LAPIS, LAPIS_SLOT);
        Char chr = zero(JobEnum.ZERO_4.getJobId(), lazuli, lapis);
        Assert.assertSame(lapis, ZeroWeaponModule.getOtherWeapon(chr, lazuli));
        Assert.assertSame(lazuli, ZeroWeaponModule.getOtherWeapon(chr, lapis));
    }

    @Test
    public void noneForOtherClassesOrWeapons() {
        Equip lazuli = equip(LAZULI, LAZULI_SLOT);
        Equip lapis = equip(LAPIS, LAPIS_SLOT);
        Assert.assertNull(ZeroWeaponModule.getOtherWeapon(zero(JobEnum.HERO.getJobId(), lazuli, lapis), lazuli));
        Char chr = zero(JobEnum.ZERO_4.getJobId(), lazuli, lapis);
        Assert.assertNull(ZeroWeaponModule.getOtherWeapon(chr, equip(SWORD, LAZULI_SLOT)));
        Assert.assertNull(ZeroWeaponModule.getOtherWeapon(zero(JobEnum.ZERO_4.getJobId(), lazuli, null), lazuli));
    }
}
