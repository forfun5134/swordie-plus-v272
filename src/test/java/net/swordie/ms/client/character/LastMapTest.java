package net.swordie.ms.client.character;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LastMapTest {

    private static final int HENESYS = 100000000, ELLINIA = 101000000, BOSS_ROOM = 350060300;

    @Test
    public void aWarpRemembersTheMapItLeft() {
        assertEquals(HENESYS, LastMap.after(0, HENESYS, true, ELLINIA));
    }

    @Test
    public void anInstanceIsNotRemembered() {
        assertEquals(HENESYS, LastMap.after(HENESYS, BOSS_ROOM, false, ELLINIA));
    }

    @Test
    public void aWarpWithinTheSameMapChangesNothing() {
        assertEquals(HENESYS, LastMap.after(HENESYS, ELLINIA, true, ELLINIA));
    }

    @Test
    public void theFirstMapOfALoginHasNothingBefore() {
        assertEquals(0, LastMap.after(0, 0, true, HENESYS));
    }
}
