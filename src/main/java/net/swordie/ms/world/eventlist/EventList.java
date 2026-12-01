package net.swordie.ms.world.eventlist;

import net.swordie.ms.client.character.challenger.ChallengerSeason;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * GMS v272's Event List (NEW_EVENT_LIST): resources/data/event-list-groups-272.tsv, event-list-272.tsv and
 * event-list-reset-272.tsv, written as the client reads them (0x145f65350).
 */
public final class EventList {

    private static final Logger log = LogManager.getLogger(EventList.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final String CHALLENGER_SEASON = "challenger";
    private static final int[] STATE_KEYS = {1, 2, 3};

    private static final Supplier<List<Group>> GROUPS = DataTable.cached("event-list-groups-272", EventList::groups);
    private static final Supplier<Map<Integer, List<Entry>>> ENTRIES = DataTable.cached("event-list-272", EventList::entries);
    private static final Supplier<Reset> RESET = DataTable.cached("event-list-reset-272", EventList::reset);

    private EventList() {
    }

    /** What a click's action names: nothing, a quest or a server script; the ordinal is the client's value. */
    public enum ActionKind {NONE, QUEST, SCRIPT}

    public record Action(ActionKind kind, String value) {
        static final Action NONE = new Action(ActionKind.NONE, "");

        static Action parse(String cell) {
            if (cell.isBlank()) {
                return NONE;
            }
            int colon = cell.indexOf(':');
            return new Action(ActionKind.valueOf(cell.substring(0, colon).toUpperCase()), cell.substring(colon + 1));
        }

        void encode(OutPacket out) {
            out.encodeInt(kind.ordinal());
            out.encodeString(value);
        }
    }

    /** What the server does for a click (from GMS v272). */
    public enum ClickKind {NONE, BURNING, UI, NPC, SCRIPT}

    public record Click(ClickKind kind, int value) {
        static Click parse(String cell) {
            if (cell.isBlank()) {
                return new Click(ClickKind.NONE, 0);
            }
            int colon = cell.indexOf(':');
            return colon < 0 ? new Click(ClickKind.valueOf(cell.toUpperCase()), 0)
                    : new Click(ClickKind.valueOf(cell.substring(0, colon).toUpperCase()),
                    Integer.parseInt(cell.substring(colon + 1)));
        }
    }

    public record Group(int category, String tab, String title, String subtitle, boolean shown, int section) {
        void encode(OutPacket out, List<Entry> entries, ChallengerSeason season) {
            out.encodeString(tab);
            out.encodeString(title);
            out.encodeString(subtitle);
            out.encodeByte(shown);
            out.encodeInt(category);
            out.encodeInt(section);
            out.encodeInt(entries.size());
            entries.forEach(e -> e.encode(out, this, season));
        }
    }

    public record Entry(int category, int id, String title, String description, String eligibility, String period,
                        String start, String end, String shownFrom, String season, Action action, Action openAction,
                        boolean[] coverFlags, int ui, String icon, String background, String tag, int minLevel,
                        int[] jobs, int[] ranks, int[] worlds, byte[] shownIf, byte[][] states, byte[] alertIf,
                        int[] rewards, boolean[] endFlags, int stateMode, Click click) {

        void encode(OutPacket out, Group group, ChallengerSeason challenger) {
            boolean seasonal = challenger != null && CHALLENGER_SEASON.equals(season);
            String from = seasonal ? DATE.format(challenger.start()) : start;
            out.encodeString(title);
            out.encodeString(description);
            out.encodeString(eligibility);
            out.encodeString(period);
            out.encodeString(from);
            out.encodeString(seasonal ? DATE.format(challenger.end()) : end);
            out.encodeString(seasonal ? from : shownFrom);
            action.encode(out);
            openAction.encode(out);
            for (boolean flag : coverFlags) {
                out.encodeByte(flag);
            }
            out.encodeInt(id);
            out.encodeInt(ui);
            out.encodeInt(group.category());
            out.encodeInt(group.section());
            out.encodeString(group.tab());
            out.encodeByte(group.shown());
            out.encodeString(icon);
            out.encodeString(background);
            out.encodeString(tag);
            out.encodeInt(minLevel);
            ints(out, jobs);
            ints(out, ranks);
            ints(out, worlds);
            out.encodeArr(shownIf);
            out.encodeInt(STATE_KEYS.length);
            for (int i = 0; i < STATE_KEYS.length; i++) {
                out.encodeInt(STATE_KEYS[i]);
                out.encodeString("");
                out.encodeString("");
                out.encodeInt(0);
                out.encodeArr(states[i]);
            }
            out.encodeArr(alertIf);
            ints(out, rewards);
            out.encodeByte(endFlags[0]);
            out.encodeByte(endFlags[1]);
            out.encodeInt(stateMode);
        }
    }

    public record Reset(String date, int quest, String timeKey, String openedKey, int[] values) {
        static final Reset NONE = new Reset("", 0, "", "", new int[0]);

        public void encode(OutPacket out) {
            out.encodeString(date);
            out.encodeInt(quest);
            out.encodeString(timeKey);
            out.encodeString(openedKey);
            ints(out, values);
        }
    }

    public static List<Group> groups() {
        return GROUPS.get();
    }

    public static List<Entry> entries(int category) {
        return ENTRIES.get().getOrDefault(category, List.of());
    }

    public static Reset reset() {
        return RESET.get();
    }

    /** @return the entry a click names, or null */
    public static Entry find(int category, int id) {
        for (Entry e : entries(category)) {
            if (e.id() == id) {
                return e;
            }
        }
        return null;
    }

    /** Writes the groups and their entries; season dates the challenger entries (null: the data's dates). */
    public static void encodeGroups(OutPacket out, ChallengerSeason season) {
        encodeGroups(out, season, UnaryOperator.identity());
    }

    /** {@link #encodeGroups(OutPacket, ChallengerSeason)} with each entry as the overlay returns it (null: left out). */
    public static void encodeGroups(OutPacket out, ChallengerSeason season, UnaryOperator<Entry> overlay) {
        encodeGroups(out, season, overlay, c -> List.of());
    }

    /**
     * {@link #encodeGroups(OutPacket, ChallengerSeason, UnaryOperator)} with dynamic entries appended to each category.
     */
    public static void encodeGroups(OutPacket out, ChallengerSeason season, UnaryOperator<Entry> overlay,
                                    IntFunction<List<Entry>> extraForCategory) {
        for (Group g : groups()) {
            List<Entry> base = entries(g.category()).stream().map(overlay).filter(Objects::nonNull).toList();
            List<Entry> extra = extraForCategory == null ? List.of() : extraForCategory.apply(g.category());
            if (extra == null || extra.isEmpty()) {
                g.encode(out, base, season);
            } else {
                List<Entry> combined = new ArrayList<>(base.size() + extra.size());
                combined.addAll(base);
                combined.addAll(extra);
                Group group = g.shown() ? g
                        : new Group(g.category(), g.tab(), g.title(), g.subtitle(), true, g.section());
                group.encode(out, combined, season);
            }
        }
    }

    private static void ints(OutPacket out, int[] values) {
        out.encodeInt(values.length);
        for (int v : values) {
            out.encodeInt(v);
        }
    }

    private static List<Group> groups(DataTable t) {
        List<Group> list = new ArrayList<>();
        for (var r : t.rows()) {
            list.add(new Group(r.i("category"), text(r.str("tab")), text(r.str("title")), text(r.str("subtitle")),
                    r.b("shown"), r.i("section")));
        }
        return List.copyOf(list);
    }

    private static Map<Integer, List<Entry>> entries(DataTable t) {
        Map<Integer, List<Entry>> map = new LinkedHashMap<>();
        for (var r : t.rows()) {
            try {
                byte[][] states = {EventListConditions.encode(r.str("state_1")),
                        EventListConditions.encode(r.str("state_2")), EventListConditions.encode(r.str("state_3"))};
                var e = new Entry(r.i("category"), r.i("id"), text(r.str("title")), text(r.str("description")),
                        text(r.str("eligibility")), text(r.str("period")), r.str("start"), r.str("end"),
                        r.str("shown_from"), r.str("season"), Action.parse(r.str("action")),
                        Action.parse(r.str("open_action")), flags(r.ints("cover_flags"), 3), r.i("ui"), r.str("icon"),
                        r.str("background"), r.str("tag"), r.i("min_level"), r.ints("jobs"), r.ints("ranks"),
                        r.ints("worlds"), EventListConditions.encode(r.str("shown_if")), states,
                        EventListConditions.encode(r.str("alert_if")), r.ints("rewards"), flags(r.ints("end_flags"), 2),
                        r.i("state_mode"), Click.parse(r.str("click")));
                map.computeIfAbsent(e.category(), k -> new ArrayList<>()).add(e);
            } catch (RuntimeException ex) {
                log.error("event-list-272.tsv line " + r.line() + " skipped: " + ex.getMessage());
            }
        }
        return map;
    }

    private static Reset reset(DataTable t) {
        if (t.rows().isEmpty()) {
            return Reset.NONE;
        }
        var r = t.rows().getFirst();
        return new Reset(r.str("date"), r.i("quest"), r.str("time_key"), r.str("opened_key"), r.ints("values"));
    }

    private static boolean[] flags(int[] values, int count) {
        if (values.length != count) {
            throw new IllegalArgumentException("expected " + count + " flags, got " + values.length);
        }
        boolean[] flags = new boolean[count];
        for (int i = 0; i < count; i++) {
            flags[i] = values[i] != 0;
        }
        return flags;
    }

    /** The data's text: \xHH is the byte HH (bytes outside printable ASCII). */
    static String text(String cell) {
        if (cell.indexOf("\\x") < 0) {
            return cell;
        }
        var sb = new StringBuilder(cell.length());
        for (int i = 0; i < cell.length(); i++) {
            char c = cell.charAt(i);
            if (c == '\\' && i + 3 < cell.length() &&cell.charAt(i + 1) == 'x') {
                sb.append((char) Integer.parseInt(cell.substring(i + 2, i + 4), 16));
                i += 3;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
