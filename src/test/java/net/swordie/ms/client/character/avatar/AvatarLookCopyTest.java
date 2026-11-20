package net.swordie.ms.client.character.avatar;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

/** A copied look keeps its hidden equips and its pets, each in its own list. */
public class AvatarLookCopyTest {
    private static final List<Integer> HIDDEN = List.of(1003000, 1052000);
    private static final List<Integer> PETS = List.of(5000000, 5000001, 5000002);

    @Test
    public void theCopyKeepsTheHiddenEquipsAndThePets() {
        AvatarLook look = new AvatarLook(true);
        look.setUnseenEquips(new ArrayList<>(HIDDEN));
        look.setPetIDs(new ArrayList<>(PETS));

        AvatarLook copy = look.deepCopy();

        assertEquals(HIDDEN, copy.getUnseenEquips());
        assertEquals(PETS, copy.getPetIDs());
        assertNotSame(look.getPetIDs(), copy.getPetIDs());
    }
}
