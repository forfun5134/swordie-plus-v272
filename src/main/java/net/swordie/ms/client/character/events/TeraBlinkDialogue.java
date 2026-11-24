package net.swordie.ms.client.character.events;

import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * What Spiegelmann says for each Tera Blink mission (resources/data/tera-blink-dialogue.tsv): GMS sends these lines
 * from its server, so no game data holds them.
 */
public final class TeraBlinkDialogue {
    static final String TABLE = "tera-blink-dialogue";
    private static final String LINE_BREAK = "\\r\\n";
    private static final String KEY_SEPARATOR = ":";

    private static final Supplier<Map<String, List<String>>> LINES = DataTable.cached(TABLE, table -> {
        Map<String, List<String>> res = new LinkedHashMap<>();
        for (DataTable.Row row : table.rows()) {
            res.computeIfAbsent(key(row.i("mission"), row.str("moment").trim()), k -> new ArrayList<>())
                    .add(unescaped(row.str("text")));
        }
        return res;
    });

    /** One moment of a mission's dialogue; the moment may hold a colon itself (remind:<record key>). */
    public record Moment(int mission, String name) {
    }

    private TeraBlinkDialogue() {
    }

    /** @return every moment the table ships, in the table's order */
    public static List<Moment> moments() {
        return LINES.get().keySet().stream().map(key -> {
            int at = key.indexOf(KEY_SEPARATOR);
            return new Moment(Integer.parseInt(key.substring(0, at)), key.substring(at + 1));
        }).toList();
    }

    /** @return the lines of a mission's moment, in order (a run's own replace them whole); empty when none */
    public static List<String> lines(BurningEventData profile, int mission, String moment) {
        return profile.overrides().dialogue(mission, moment)
                .orElseGet(() -> LINES.get().getOrDefault(key(mission, moment), List.of()));
    }

    /**
     * @return the shipped lines of a mission's moment as the table writes them (a line break as the two escapes
     * {@value #LINE_BREAK}); empty when the mission ships no such moment
     */
    public static Optional<List<String>> shipped(int mission, String moment) {
        List<String> lines = LINES.get().get(key(mission, moment));
        return lines == null ? Optional.empty()
                : Optional.of(lines.stream().map(TeraBlinkDialogue::escaped).toList());
    }

    /** @return a line as the table writes it: its line breaks as the two escapes {@value #LINE_BREAK} */
    public static String escaped(String line) {
        return line.replace("\r\n", LINE_BREAK);
    }

    /** @return a line as the table writes it, as it is said: its {@value #LINE_BREAK} escapes as line breaks */
    public static String unescaped(String line) {
        return line.replace(LINE_BREAK, "\r\n");
    }

    private static String key(int mission, String moment) {
        return mission + KEY_SEPARATOR + moment;
    }
}
