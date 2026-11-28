package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A summoned pet stays out of trades, parcels and the Auction House until it is put away. */
public class SummonedPetTest {

    private static final int PET = 5000000;

    private static PetItem petItem(long id) {
        PetItem item = new PetItem();
        item.setItemId(PET);
        item.setInvType(InvType.CASH);
        item.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        item.setId(id);
        return item;
    }

    @Test
    public void onlyTheSummonedPetIsHeldBack() {
        Char chr = new Char();
        PetItem summoned = petItem(11);
        PetItem resting = petItem(12);
        Pet pet = new Pet(PET, 1);
        pet.setItem(summoned);
        chr.addPet(pet);

        assertTrue(PetItem.isSummoned(chr, summoned));
        assertTrue(PetItem.isSummoned(chr, petItem(11))); // the same row, loaded again
        assertFalse(PetItem.isSummoned(chr, resting));
        assertFalse(PetItem.isSummoned(chr, new Item(4000000, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME),
                InvType.ETC, false, Item.Type.ITEM)));
    }
}
