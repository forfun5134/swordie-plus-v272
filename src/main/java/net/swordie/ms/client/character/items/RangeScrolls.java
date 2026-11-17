package net.swordie.ms.client.character.items;

import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/**
 * Scrolls that add a random amount from a small range (X, V, Miracle, Magical, Premium, anniversary scrolls, ...).
 * Their WZ info doesn't hold that stat (only {@code success} and any fixed bonus); the range is only written in their
 * String.wz description, so it is listed in resources/data/range-scrolls.tsv. GMS rolls the lowest value most often:
 * 85/10/5% for three values, 85/15% for two; a scroll can list its own odds, and wider ranges roll every value
 * equally. See docs/range-scrolls.md.
 */
public final class RangeScrolls {

    /**
     * A stat a range scroll adds and its range (both ends included).
     *
     * @param chances this scroll's chance (out of {@link #CHANCE_TOTAL}) of each value, lowest first; empty for the
     *                usual odds of its size
     */
    public record Range(EquipBaseStat stat, int min, int max, List<Integer> chances) {
        public Range(EquipBaseStat stat, int min, int max) {
            this(stat, min, max, List.of());
        }
    }

    /** Chance (out of {@link #CHANCE_TOTAL}) of each value of a three-value range, lowest first. */
    static final int[] THREE_VALUE_CHANCES = {85, 10, 5}; // GMS range scroll odds
    /** Chance of each value of a two-value range, lowest first. */
    static final int[] TWO_VALUE_CHANCES = {85, 15}; // GMS range scroll odds
    static final int CHANCE_TOTAL = 100;

    private static final Supplier<Map<Integer, List<Range>>> RANGES = DataTable.cached("range-scrolls", t -> {
        Map<Integer, List<Range>> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            List<Integer> chances = Arrays.stream(r.ints("chances")).boxed().toList();
            Range range = new Range(EquipBaseStat.valueOf(r.str("stat").trim()), r.i("min"), r.i("max"), chances);
            if (!chances.isEmpty() && (chances.size() != range.max() - range.min() + 1
                    || chances.stream().mapToInt(Integer::intValue).sum() != CHANCE_TOTAL)) {
                throw new IllegalStateException("range-scrolls.tsv line " + r.line() + ": chances must have one value"
                        + " per amount and add up to " + CHANCE_TOTAL);
            }
            m.computeIfAbsent(r.i("item"), k -> new ArrayList<>()).add(range);
        }
        m.replaceAll((k, v) -> List.copyOf(v));
        return m;
    });

    private RangeScrolls() {
    }

    /**
     * @return the ranges this scroll adds, empty when it isn't a range scroll
     */
    public static List<Range> getRanges(int scrollId) {
        return RANGES.get().getOrDefault(scrollId, List.of());
    }

    /**
     * Rolls a value of the range.
     *
     * @param roll gives a number from 0 up to (not including) its argument
     */
    public static int roll(Range range, IntUnaryOperator roll) {
        int values = range.max() - range.min() + 1;
        int[] chances = !range.chances().isEmpty()
                ? range.chances().stream().mapToInt(Integer::intValue).toArray()
                : values == THREE_VALUE_CHANCES.length ? THREE_VALUE_CHANCES
                : values == TWO_VALUE_CHANCES.length ? TWO_VALUE_CHANCES : null;
        if (chances == null) {
            return range.min() + roll.applyAsInt(values); // no GMS odds known: every value equally likely
        }
        int pick = roll.applyAsInt(CHANCE_TOTAL);
        for (int i = 0; i < chances.length; i++) {
            pick -= chances[i];
            if (pick < 0) {
                return range.min() + i;
            }
        }
        return range.max();
    }
}
