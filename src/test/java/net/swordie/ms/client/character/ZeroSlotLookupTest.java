package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ItemConstants;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Zero's other weapon slot and what is in it, as the item handlers looked it up inline, against the shared helpers:
 * Alpha's Lazuli (slot 11) and Beta's Lapis (slot 10), an empty partner slot, something that isn't an equip, and
 * slots of either sign.
 */
public class ZeroSlotLookupTest {

    private static final int LAZULI = 1572000;
    private static final int LAPIS = 1562000;
    private static final int LAZULI_SLOT = 11;
    private static final int LAPIS_SLOT = 10;
    private static final int[] SLOTS = {LAPIS_SLOT, LAZULI_SLOT, -LAPIS_SLOT, -LAZULI_SLOT, 0, 1, -1, 5, 12, -12, 21};

    private static Equip equip(int itemId, int slot) {
        Equip equip = Mockito.mock(Equip.class);
        Mockito.when(equip.getItemId()).thenReturn(itemId);
        Mockito.when(equip.getBagIndex()).thenReturn(slot);
        return equip;
    }

    private static Char zero(Item inLapisSlot, Item inLazuliSlot) {
        Char chr = Mockito.mock(Char.class);
        Inventory equipped = Mockito.mock(Inventory.class);
        Mockito.when(chr.getEquippedInventory()).thenReturn(equipped);
        Mockito.when(equipped.getItemBySlot(Mockito.anyInt())).thenAnswer(a -> {
            int slot = Math.abs((int) a.getArgument(0));
            return slot == LAPIS_SLOT ? inLapisSlot : slot == LAZULI_SLOT ? inLazuliSlot : null;
        });
        return chr;
    }

    private static List<Char> characters() {
        Item notAnEquip = Mockito.mock(Item.class);
        List<Char> chars = new ArrayList<>();
        Item[] contents = {equip(LAPIS, LAPIS_SLOT), equip(LAZULI, LAZULI_SLOT), null, notAnEquip};
        for (Item lapis : contents) {
            for (Item lazuli : contents) {
                chars.add(zero(lapis, lazuli));
            }
        }
        return chars;
    }

    private static String outcome(Supplier<Object> lookup) {
        try {
            return "value " + System.identityHashCode(lookup.get());
        } catch (RuntimeException e) {
            return e.getClass().getName();
        }
    }

    @Test
    public void theOtherSlotIsTheSameForEverySlot() {
        for (int slot = -40; slot <= 40; slot++) {
            Assert.assertEquals("slot " + slot, Math.abs(slot) == 10 ? 11 : 10, ZeroWeaponModule.otherWeaponSlot(slot));
        }
    }

    @Test
    public void whatIsInTheOtherSlotIsTheSameAsTheInlineLookup() {
        for (Char chr : characters()) {
            for (int slot : SLOTS) {
                Supplier<Object> inline = () -> (Equip) chr.getEquippedInventory()
                        .getItemBySlot(Math.abs(slot) == 10 ? 11 : 10);
                Supplier<Object> helper = () -> ZeroWeaponModule.equipInOtherSlot(chr, slot);
                Assert.assertEquals("slot " + slot, outcome(inline), outcome(helper));
            }
        }
    }

    @Test
    public void thePartnerIsTheSameAsBefore() {
        for (Char chr : characters()) {
            for (int slot : SLOTS) {
                for (int itemId : Arrays.asList(LAPIS, LAZULI)) {
                    Equip equip = equip(itemId, slot);
                    Supplier<Object> inline = () -> {
                        Item other = chr.getEquippedInventory()
                                .getItemBySlot(Math.abs(equip.getBagIndex()) == 10 ? 11 : 10);
                        return other instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId()) ? e : null;
                    };
                    Assert.assertEquals("slot " + slot, outcome(inline),
                            outcome(() -> ZeroWeaponModule.getPartner(chr, equip)));
                }
            }
        }
    }
}
