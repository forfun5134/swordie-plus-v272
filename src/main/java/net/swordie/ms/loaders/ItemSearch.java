package net.swordie.ms.loaders;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Finds items by name for the launcher's reward editor: exact name, then names starting with the text, then a word starting with it, then names containing it. */
public final class ItemSearch {
    /** the fewest characters a text search needs; a query of digits only is an id and always searches */
    public static final int MIN_QUERY = 2;

    private static final Pattern DIGITS = Pattern.compile("[0-9]+");

    private enum Tier {
        ID, EXACT, PREFIX, WORD, CONTAINS
    }

    private record Hit(int id, int nameLength, Tier tier) {
    }

    private ItemSearch() {
    }

    /** @return the ids of the names that match the query, best match first; nothing for a query that is too short */
    public static List<Integer> ranked(Map<Integer, String> names, String query) {
        String text = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        boolean digits = DIGITS.matcher(text).matches();
        if (text.length() < MIN_QUERY && !digits) {
            return List.of();
        }
        Integer idMatch = digits ? asId(text) : null;
        List<Hit> hits = new ArrayList<>();
        for (Map.Entry<Integer, String> entry : names.entrySet()) {
            String name = entry.getValue();
            if (name == null) {
                continue;
            }
            Tier tier = entry.getKey().equals(idMatch) ? Tier.ID : tierOf(name.toLowerCase(Locale.ROOT), text);
            if (tier != null) {
                hits.add(new Hit(entry.getKey(), name.length(), tier));
            }
        }
        hits.sort(Comparator.comparing(Hit::tier).thenComparingInt(Hit::nameLength).thenComparingInt(Hit::id));
        return hits.stream().map(Hit::id).toList();
    }

    private static Integer asId(String digits) {
        try {
            return Integer.valueOf(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Tier tierOf(String name, String text) {
        if (name.equals(text)) {
            return Tier.EXACT;
        }
        if (name.startsWith(text)) {
            return Tier.PREFIX;
        }
        for (int at = name.indexOf(text); at >= 0; at = name.indexOf(text, at + 1)) {
            if (at == 0 || !Character.isLetterOrDigit(name.charAt(at - 1))) {
                return Tier.WORD;
            }
        }
        return name.contains(text) ? Tier.CONTAINS : null;
    }
}
