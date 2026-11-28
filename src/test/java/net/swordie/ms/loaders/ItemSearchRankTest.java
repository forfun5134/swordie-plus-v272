package net.swordie.ms.loaders;

import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/** The order an item name search lists its matches in. */
public class ItemSearchRankTest {
    private static List<Integer> ranked(Map<Integer, String> names, String query) {
        return ItemSearch.ranked(names, query);
    }

    @Test
    public void exactBeforePrefixBeforeWordBeforeContains() {
        Map<Integer, String> names = Map.of(1, "Elixir", 2, "Elixir Plus", 3, "Power Elixir", 4, "Superelixirs");
        assertEquals(List.of(1, 2, 3, 4), ranked(names, "elixir"));
    }

    @Test
    public void shorterNameThenLowerIdWithinARank() {
        Map<Integer, String> names = Map.of(5, "Red Potion", 3, "Red Potion", 4, "Red Pot", 9, "Red Potion Box");
        assertEquals(List.of(4, 3, 5, 9), ranked(names, "red po"));
    }

    @Test
    public void caseIgnored() {
        assertEquals(List.of(1), ranked(Map.of(1, "Mitra's Rage"), "MITRA'S RAGE"));
    }

    @Test
    public void queryTrimmed() {
        assertEquals(List.of(1), ranked(Map.of(1, "Power Elixir"), "  elixir  "));
    }

    @Test
    public void allDigitQueryPutsThatIdFirst() {
        Map<Integer, String> names = Map.of(2000005, "Power Elixir", 7, "Scroll 2000005 Box", 8, "Scroll 2000005");
        assertEquals(List.of(2000005, 8, 7), ranked(names, "2000005"));
    }

    @Test
    public void queryIsMatchedLiterally() {
        Map<Integer, String> names = Map.of(1, "Mitra's Rage", 2, "Rage (Red)", 3, "50% Scroll", 4, "Anything");
        assertEquals(List.of(1), ranked(names, "mitra's"));
        assertEquals(List.of(2), ranked(names, "(r"));
        assertEquals(List.of(3), ranked(names, "0%"));
        assertEquals(List.of(), ranked(names, ".*"));
    }

    @Test
    public void hugeDigitQueryIsJustText() {
        assertEquals(List.of(), ranked(Map.of(1, "Power Elixir"), "99999999999"));
        assertEquals(List.of(1), ranked(Map.of(1, "Pack 99999999999"), "99999999999"));
    }

    @Test
    public void shortQueryGivesNothing() {
        Map<Integer, String> names = Map.of(1, "Apple", 5, "Box 5");
        assertEquals(List.of(), ranked(names, "a"));
        assertEquals(List.of(), ranked(names, " "));
        assertEquals(List.of(5), ranked(names, "5"));
    }

    @Test
    public void duplicateNamesAllKept() {
        assertEquals(List.of(1, 2, 3), ranked(Map.of(2, "Arcane Symbol", 1, "Arcane Symbol", 3, "Arcane Symbol"), "arcane symbol"));
    }
}
