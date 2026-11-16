package net.swordie.ms.client.character;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CharStateTest {

    private static final CharState.Key<String> NAME = CharState.key();
    private static final CharState.Key<Integer> COUNT = CharState.key();

    @Test
    public void aKeyHoldsItsOwnValue() {
        CharState state = new CharState();
        state.put(NAME, "Guild");
        assertTrue(state.has(NAME));
        assertFalse(state.has(COUNT));
        assertEquals("Guild", state.remove(NAME));
        assertNull(state.remove(NAME));
    }

    @Test
    public void mergeAndComputeWorkPerKey() {
        CharState state = new CharState();
        assertEquals(1, (int) state.merge(COUNT, 1, Integer::sum));
        assertEquals(2, (int) state.merge(COUNT, 1, Integer::sum));
        assertEquals("a", state.computeIfAbsent(NAME, () -> "a"));
        assertEquals("a", state.computeIfAbsent(NAME, () -> "b"));
        assertFalse(state.remove(NAME, "b"));
        assertTrue(state.remove(NAME, "a"));
    }

    @Test
    public void aNewLoginStartsWithANewSession() {
        Char before = new Char();
        before.getSession().put(NAME, "pending");
        assertNull(new Char().getSession().get(NAME));
    }

    private static final CharState.Key<Long> LAST_NOTICE = CharState.key();

    @Test
    public void aThrottleOutlastsTheLoginLikeTheMapsBeforeIt() {
        int charId = 777001;
        Char first = new Char();
        first.setId(charId);
        CharState.kept(first.getId()).put(LAST_NOTICE, 1234L);
        Char relogged = new Char();
        relogged.setId(charId);
        assertEquals(1234L, (long) CharState.kept(relogged.getId()).get(LAST_NOTICE));
        assertNull(CharState.kept(charId + 1).get(LAST_NOTICE));
        assertEquals(1234L, (long) CharState.kept(charId).replace(LAST_NOTICE, 99L));
        assertEquals(7L, (long) CharState.kept(charId + 1).getOrDefault(LAST_NOTICE, 7L));
    }
}
