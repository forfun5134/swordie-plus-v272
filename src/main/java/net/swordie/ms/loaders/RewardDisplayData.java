package net.swordie.ms.loaders;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** The client's own values for its event reward windows, written from UI.wz by tools/reward-display/extract.jsh. */
public final class RewardDisplayData {
    public enum SlotKind {
        HYPER, BEYOND, WINTER, WINTER_TOOLTIP, ICON, ITEM_KEY,
        CHALLENGER_NORMAL, CHALLENGER_EXP, CHALLENGER_PREMIUM,
        EXPRESS_GENERAL, EXPRESS_SPECIAL,
        SHINE_NORMAL, SHINE_PREMIUM, SHINE_COMPLETE, SHINE_FASHION, SHINE_TIME
    }

    public enum Anchor { WINTER_START, WINTER_DDAY, WINTER_END, RUN_END_START, RUN_END_END }

    /** @param qrexKey the step reward's key, or {@link #NO_KEY} when the node has none */
    public record Slot(String window, SlotKind kind, String path, int level, int qrexKey, int clientItem,
                       String clientText, boolean countShown) {
    }

    public record DateNode(String window, String path, Anchor anchor, long clientValue) {
    }

    public static final int NO_KEY = -1;

    private static final Supplier<List<Slot>> SLOTS = DataTable.cached("reward-display-slots", t -> {
        List<Slot> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            list.add(new Slot(r.str("window").trim(), SlotKind.valueOf(r.str("kind").trim().toUpperCase(Locale.ROOT)),
                    r.str("path").trim(), r.i("level"), r.i("qrex_key", NO_KEY),
                    r.i("client_item"), r.str("client_text").trim(), r.b("count_shown")));
        }
        return List.copyOf(list);
    });

    private static final Supplier<Map<String, Slot>> BY_PATH = DataTable.cached("reward-display-slots", t -> {
        Map<String, Slot> map = new HashMap<>();
        for (Slot s : SLOTS.get()) {
            map.put(s.path(), s);
        }
        return Map.copyOf(map);
    });

    private static final Supplier<List<DateNode>> DATES = DataTable.cached("reward-display-dates", t -> {
        List<DateNode> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            list.add(new DateNode(r.str("window").trim(), r.str("path").trim(),
                    Anchor.valueOf(r.str("anchor").trim().toUpperCase(Locale.ROOT)), r.l("client_value")));
        }
        return List.copyOf(list);
    });

    private static final Supplier<Map<String, Set<String>>> COUNTS = DataTable.cached("reward-display-counts", t -> {
        Map<String, Set<String>> map = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            map.computeIfAbsent(r.str("window").trim(), k -> new HashSet<>()).add(r.str("name").trim());
        }
        return Map.copyOf(map);
    });

    private RewardDisplayData() {
    }

    public static List<Slot> slots() {
        return SLOTS.get();
    }

    public static List<DateNode> dates() {
        return DATES.get();
    }

    /** The one Sol Erda picture's item. */
    public static int solErdaIcon() {
        for (Slot s : SLOTS.get()) {
            if (s.kind() == SlotKind.ICON) {
                return s.clientItem();
            }
        }
        return 0;
    }

    /** The counts a step window has a picture for (its rewardLayer names). */
    public static Set<String> shownCounts(String window) {
        return COUNTS.get().getOrDefault(window, Set.of());
    }

    /** The counts every window of the kind's event that the display list writes to draws: what a reward can show in all of them. */
    public static Set<String> sharedCounts(SlotKind kind) {
        Set<String> shared = null;
        // Only a window the display list writes to (it has a keyed slot) can show a count; the others are never opened.
        for (String window : SLOTS.get().stream().filter(s -> s.kind() == kind && s.qrexKey() != NO_KEY)
                .map(Slot::window).distinct().toList()) {
            Set<String> counts = shownCounts(window);
            if (shared == null) {
                shared = new HashSet<>(counts);
            } else {
                shared.retainAll(counts);
            }
        }
        return shared == null ? Set.of() : Set.copyOf(shared);
    }

    /** Whether the slot at this path draws a count; true for a path the table doesn't know. */
    public static boolean countShown(String path) {
        Slot s = BY_PATH.get().get(path);
        return s == null || s.countShown();
    }
}
