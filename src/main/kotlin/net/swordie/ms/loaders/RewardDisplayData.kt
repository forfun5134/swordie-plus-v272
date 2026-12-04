package net.swordie.ms.loaders

import java.util.HashSet
import java.util.Locale
import java.util.function.Supplier

/** The client's own values for its event reward windows, written from UI.wz by tools/reward-display/extract.jsh. */
object RewardDisplayData {

    enum class SlotKind {
        HYPER, BEYOND, WINTER, WINTER_TOOLTIP, ICON, ITEM_KEY,
        CHALLENGER_NORMAL, CHALLENGER_EXP, CHALLENGER_PREMIUM,
        EXPRESS_GENERAL, EXPRESS_SPECIAL,
        SHINE_NORMAL, SHINE_PREMIUM, SHINE_COMPLETE, SHINE_FASHION, SHINE_TIME
    }

    enum class Anchor {
        WINTER_START, WINTER_DDAY, WINTER_END, RUN_END_START, RUN_END_END
    }

    /** @param qrexKey the step reward's key, or [NO_KEY] when the node has none */
    @JvmRecord
    data class Slot(
        val window: String,
        val kind: SlotKind,
        val path: String,
        val level: Int,
        val qrexKey: Int,
        val clientItem: Int,
        val clientText: String,
        val countShown: Boolean,
    )

    @JvmRecord
    data class DateNode(val window: String, val path: String, val anchor: Anchor, val clientValue: Long)

    const val NO_KEY: Int = -1

    private val SLOTS: Supplier<List<Slot>> = DataTable.cached("reward-display-slots") { t: DataTable ->
        val list = ArrayList<Slot>()
        for (r in t.rows()) {
            list.add(
                Slot(
                    r.str("window").trim(), SlotKind.valueOf(r.str("kind").trim().uppercase(Locale.ROOT)),
                    r.str("path").trim(), r.i("level"), r.i("qrex_key", NO_KEY),
                    r.i("client_item"), r.str("client_text").trim(), r.b("count_shown")
                )
            )
        }
        java.util.List.copyOf(list)
    }

    private val BY_PATH: Supplier<Map<String, Slot>> = DataTable.cached("reward-display-slots") { _: DataTable ->
        val map = HashMap<String, Slot>()
        for (s in SLOTS.get()) {
            map[s.path] = s
        }
        java.util.Map.copyOf(map)
    }

    private val DATES: Supplier<List<DateNode>> = DataTable.cached("reward-display-dates") { t: DataTable ->
        val list = ArrayList<DateNode>()
        for (r in t.rows()) {
            list.add(
                DateNode(
                    r.str("window").trim(), r.str("path").trim(),
                    Anchor.valueOf(r.str("anchor").trim().uppercase(Locale.ROOT)), r.l("client_value")
                )
            )
        }
        java.util.List.copyOf(list)
    }

    private val COUNTS: Supplier<Map<String, Set<String>>> = DataTable.cached("reward-display-counts") { t: DataTable ->
        val map = HashMap<String, MutableSet<String>>()
        for (r in t.rows()) {
            map.computeIfAbsent(r.str("window").trim()) { HashSet() }.add(r.str("name").trim())
        }
        @Suppress("UNCHECKED_CAST")
        java.util.Map.copyOf(map) as Map<String, Set<String>>
    }

    @JvmStatic
    fun slots(): List<Slot> = SLOTS.get()

    @JvmStatic
    fun dates(): List<DateNode> = DATES.get()

    /** The one Sol Erda picture's item. */
    @JvmStatic
    fun solErdaIcon(): Int {
        for (s in SLOTS.get()) {
            if (s.kind == SlotKind.ICON) {
                return s.clientItem
            }
        }
        return 0
    }

    /** The counts a step window has a picture for (its rewardLayer names). */
    @JvmStatic
    fun shownCounts(window: String): Set<String> = COUNTS.get().getOrDefault(window, emptySet())

    /** The counts every window of the kind's event that the display list writes to draws: what a reward can show in all of them. */
    @JvmStatic
    fun sharedCounts(kind: SlotKind): Set<String> {
        var shared: MutableSet<String>? = null
        // Only a window the display list writes to (it has a keyed slot) can show a count; the others are never opened.
        for (window in SLOTS.get().stream().filter { s -> s.kind == kind && s.qrexKey != NO_KEY }
            .map { it.window }.distinct().toList()) {
            val counts = shownCounts(window)
            if (shared == null) {
                shared = HashSet(counts)
            } else {
                shared.retainAll(counts)
            }
        }
        return if (shared == null) emptySet() else java.util.Set.copyOf(shared)
    }

    /** Whether the slot at this path draws a count; true for a path the table doesn't know. */
    @JvmStatic
    fun countShown(path: String): Boolean {
        val s = BY_PATH.get().get(path)
        return s == null || s.countShown
    }
}
