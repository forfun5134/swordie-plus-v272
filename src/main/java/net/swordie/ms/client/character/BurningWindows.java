package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** The burning events of the client's data (resources/data/burning-events.tsv, Etc.wz EventCharacterBurning.img). */
public final class BurningWindows {

    public enum Kind {
        TERA, HYPER, HYPER_EXISTING, HYPER_CHALLENGER, BEYOND, HYPER_BLINK
    }

    public record Window(Kind kind, int clientType, int minLevel, int zeroMinLevel, int maxLevel, int extraLevels,
                         int startMin, int startMax, int maxChars, LocalDateTime start, LocalDateTime end,
                         int startRecord, String startRecordKey, boolean challengerOnly, int skill,
                         Set<Integer> allowWorlds, String season, LocalDateTime giftsUseBy) {

        public boolean hasStartRange() {
            return startMin > 0 && startMax > 0;
        }

        /** The table's times are minutes: the end minute (23:59) is in the window to its last second. */
        public boolean contains(LocalDateTime time) {
            return !time.isBefore(start) && !time.truncatedTo(ChronoUnit.MINUTES).isAfter(end);
        }
    }

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private static final Supplier<Map<Kind, Window>> WINDOWS = DataTable.cached("burning-events", t -> {
        Map<Kind, Window> m = new EnumMap<>(Kind.class);
        for (DataTable.Row r : t.rows()) {
            Kind kind = Kind.valueOf(r.str("kind").trim().toUpperCase(Locale.ROOT));
            m.put(kind, new Window(kind, r.i("client_type", 0), r.i("min_level"), r.i("zero_min_level", 0),
                    r.i("max_level"), r.i("extra_levels", 0), r.i("start_min", 0), r.i("start_max", 0),
                    r.i("max_chars", 0), parse(r.str("start")), parse(r.str("end")), r.i("start_record", 0),
                    r.str("start_record_key").trim(), r.b("challenger_only"), r.i("skill", 0),
                    worlds(r.str("allow_worlds")), r.str("season").trim(),
                    r.has("gifts_use_by") ? parse(r.str("gifts_use_by")) : parse(r.str("end"))));
        }
        return m;
    });

    private BurningWindows() {
    }

    private static Set<Integer> worlds(String cell) {
        return Arrays.stream(cell.split(",")).map(String::trim).filter(w -> !w.isEmpty()).map(Integer::valueOf)
                .collect(Collectors.toUnmodifiableSet());
    }

    static LocalDateTime parse(String stamp) {
        return LocalDateTime.parse(stamp.trim(), STAMP);
    }

    /** @return the event of this kind, or null when the table has no row for it */
    public static Window of(Kind kind) {
        return WINDOWS.get().get(kind);
    }

    public static Window byClientType(int clientType) {
        for (Window w : WINDOWS.get().values()) {
            if (w.clientType() == clientType && w.clientType() != 0) {
                return w;
            }
        }
        return null;
    }
}
