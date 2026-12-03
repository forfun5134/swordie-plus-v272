package net.swordie.ms.eventlist

import net.swordie.ms.client.character.BurningGifts
import net.swordie.ms.client.character.BurningModule
import net.swordie.ms.client.character.BurningRewards.Reward
import net.swordie.ms.client.character.BurningWindows.Kind
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.CharacterMutation
import net.swordie.ms.client.character.challenger.ChallengerWorld
import net.swordie.ms.loaders.BurningEventData
import net.swordie.ms.loaders.RewardDisplayData
import net.swordie.ms.loaders.RewardDisplayData.Anchor
import net.swordie.ms.loaders.RewardDisplayData.DateNode
import net.swordie.ms.loaders.RewardDisplayData.Slot
import net.swordie.ms.loaders.RewardDisplayData.SlotKind
import net.swordie.ms.util.FileTime
import net.swordie.ms.world.events.BurningEventService
import net.swordie.ms.world.events.EventContext
import net.swordie.ms.world.events.EventSettings
import net.swordie.ms.world.events.RunBurns
import net.swordie.ms.world.events.RunRewards
import net.swordie.ms.world.events.RunRewards.RewardValue
import net.swordie.ms.world.events.Track
import org.apache.logging.log4j.LogManager
import java.sql.SQLException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.Optional

/**
 * What the client is told to draw in its event reward windows in place of its own UI.wz values: only where the run's
 * or the world's value differs from the client's. Dates are numbers on the client's clock ([DisplayClock]).
 *
 * The nested [Entry]/[DisplayList] keep the record accessors (`path()`, `kind()`, `number()`, `text()`, `revision()`,
 * `entries()`) the packet and the tests call, and the record's `equals`/`hashCode`/`toString`.
 */
object RewardDisplay {

    private val log = LogManager.getLogger()

    enum class EntryKind { NUMBER, TEXT }

    /** @param number the value of a NUMBER entry @param text the value of a TEXT entry, "" for a NUMBER */
    class Entry constructor(
        private val entryPath: String,
        private val entryKind: EntryKind,
        private val entryNumber: Long,
        private val entryText: String,
    ) {
        fun path(): String = entryPath

        fun kind(): EntryKind = entryKind

        fun number(): Long = entryNumber

        fun text(): String = entryText

        override fun equals(other: Any?): Boolean =
            other is Entry && other.entryPath == entryPath && other.entryKind == entryKind &&
                other.entryNumber == entryNumber && other.entryText == entryText

        override fun hashCode(): Int = listOf<Any>(entryPath, entryKind, entryNumber, entryText).hashCode()

        override fun toString(): String =
            "Entry[path=$entryPath, kind=$entryKind, number=$entryNumber, text=$entryText]"

        companion object {
            @JvmStatic
            fun number(path: String, value: Long): Entry = Entry(path, EntryKind.NUMBER, value, "")

            @JvmStatic
            fun text(path: String, value: String): Entry = Entry(path, EntryKind.TEXT, 0, value)
        }
    }

    /** @param revision a hash of the entries: equal lists have equal revisions */
    class DisplayList constructor(private val listRevision: Int, private val listEntries: List<Entry>) {
        fun revision(): Int = listRevision

        fun entries(): List<Entry> = listEntries

        override fun equals(other: Any?): Boolean =
            other is DisplayList && other.listRevision == listRevision && other.listEntries == listEntries

        override fun hashCode(): Int = 31 * listRevision + listEntries.hashCode()

        override fun toString(): String = "DisplayList[revision=$listRevision, entries=$listEntries]"
    }

    const val REWARD_ID = "rewardID"
    const val REWARD_STR = "rewardStr"
    const val ITEM_ID = "itemID"
    const val ITEM_COUNT = "itemCount"
    const val TOOLTIP_ITEM_ID = "tooltipItemID"
    private const val ITEM_ID_REBOOT = "itemID_Reboot"
    private const val ITEM_COUNT_REBOOT = "itemCount_Reboot"
    private const val SEPARATOR = "/"

    /** a Hyper step's qrexKey is its gift's key base (a multiple of this) plus the slot */
    const val HYPER_KEY_BLOCK = 50

    /** a Beyond step's qrexKey ends with its slot */
    const val BEYOND_KEY_BLOCK = 10

    private const val HASH_BASE = 31
    private val FIRST_MINUTE: LocalTime = LocalTime.MIN
    private val LAST_MINUTE: LocalTime = LocalTime.of(23, 59)
    private const val WINDOW_ITEM_ELEVEN = "2606ItemBurningPlus"
    private const val WINDOW_ITEM_EIGHT = "itemBurningPlus"
    private const val ITEM_ELEVEN_LABELS = "UI/UIWindowEvent4.img/2606ItemBurningPlus/labels/"
    private val ITEM_DATE_LABELS: List<String> = listOf(
        ITEM_ELEVEN_LABELS + "label:levelDesc/text",
        ITEM_ELEVEN_LABELS + "label:bossDesc/text",
        ITEM_ELEVEN_LABELS + "label:crestDesc/text",
    )
    private const val ITEM_LABEL_DEFAULT = "2026 .02 .12 ~ 2026 .04 .15"
    private val ITEM_LABEL_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy .MM .dd", Locale.ROOT)
    private const val ITEM_KEY_SLOT = "item:key"
    private const val ITEM_KEY_ITEM_RULE = "item.key_item"
    private const val ITEM_KEYS_PER_STAGE_RULE = "item.keys_per_stage"
    private const val DEFAULT_KEY_ITEM = 2340001
    private const val DEFAULT_KEYS_PER_STAGE = 2
    private const val CHALLENGER_SLOT_PREFIX = "challenger:"
    private const val CHALLENGER_KEY_SEPARATOR = ":"
    private const val CHALLENGER_NORMAL = "normal"
    private const val CHALLENGER_EXP = "exp"
    private const val CHALLENGER_PREMIUM = "premium"
    private const val CHALLENGER_HEROIC_CUBE_LEVEL = 29
    private const val CHALLENGER_HEROIC_CUBE_ITEM = 2710054
    private const val EXPRESS_SLOT_PREFIX = "express:"
    private const val EXPRESS_GENERAL = "general"
    private const val EXPRESS_SPECIAL = "special"
    private const val SHINE_SLOT_PREFIX = "shine:"
    private const val SHINE_NORMAL = "normal"
    private const val SHINE_PREMIUM = "premium"
    private const val SHINE_COMPLETE = "complete"
    private const val SHINE_FASHION = "fashion"
    private const val SHINE_TIME = "time"

    /** @return the list for the character: its run's rewards and its world's Winter Countdown when that is on */
    @JvmStatic
    fun forCharacter(chr: Char): DisplayList {
        val hyperRun = BurningGifts.run(chr)
        val beyondRun = beyondRun(chr)
        val itemRun = itemRun(chr)
        val challengerRun = challengerRun(chr)
        val expressRun = expressRun(chr)
        val shineRun = shineRun(chr)
        val heroic = CharacterMutation.guards(chr)
        val settings = if (chr.account == null) null else WinterCountdown.settingsOf(chr)
        var winterOn = settings != null && settings.on() && settings.schedule() != null
        var winter: Map<Int, RewardValue> = emptyMap()
        if (winterOn) {
            try {
                winter = WinterCountdown.rewards(chr.account!!.worldId)
            } catch (e: SQLException) {
                log.error(
                    "the Winter Countdown rewards of world " + chr.account!!.worldId +
                        " couldn't be read, so the client keeps its own",
                    e,
                )
                winterOn = false
            }
        }
        return build(
            hyperRun, beyondRun, itemRun, challengerRun, expressRun, shineRun, heroic, winter,
            if (winterOn) settings!!.schedule() else null, winterOn,
        )
    }

    /** @return the Beyond run that governs the character's world, else one still taking its claims */
    private fun beyondRun(chr: Char): Optional<EventContext> {
        if (chr.account == null) {
            return Optional.empty()
        }
        val now = BurningModule.now()
        val governing = RunBurns.governing(chr, Track.BEYOND, now)
        return if (governing.isPresent) {
            governing
        } else {
            BurningEventService.get().held(chr, Track.BEYOND, now).stream().findFirst()
        }
    }

    private fun itemRun(chr: Char): Optional<EventContext> {
        if (chr.account == null) {
            return Optional.empty()
        }
        val worldId = chr.account!!.worldId
        val now = BurningModule.now()
        val service = BurningEventService.get()
        return service.itemRunIn(worldId, now)
            .filter { r ->
                EventSettings.worldScope(service.profile(r)) == EventSettings.WorldScope.ANY ||
                    ChallengerWorld.isChallenger(chr)
            }
            .map { r -> EventContext(r, service.profile(r), Track.ITEM_BURNING_PLUS, chr.userId, chr.id, worldId, now) }
    }

    private fun challengerRun(chr: Char): Optional<EventContext> {
        if (chr.account == null) {
            return Optional.empty()
        }
        val worldId = chr.account!!.worldId
        val now = BurningModule.now()
        val service = BurningEventService.get()
        return service.openIn(worldId, Track.CHALLENGER_PASS, now)
            .filter { r ->
                EventSettings.challengerWorldScope(service.profile(r)) == EventSettings.WorldScope.ANY ||
                    ChallengerWorld.isChallenger(chr)
            }
            .map { r -> EventContext(r, service.profile(r), Track.CHALLENGER_PASS, chr.userId, chr.id, worldId, now) }
    }

    private fun expressRun(chr: Char): Optional<EventContext> {
        if (chr.account == null) {
            return Optional.empty()
        }
        val worldId = chr.account!!.worldId
        val now = BurningModule.now()
        val service = BurningEventService.get()
        return service.openIn(worldId, Track.BURNING_EXPRESS, now)
            .map { r -> EventContext(r, service.profile(r), Track.BURNING_EXPRESS, chr.userId, chr.id, worldId, now) }
    }

    private fun shineRun(chr: Char): Optional<EventContext> {
        if (chr.account == null) {
            return Optional.empty()
        }
        val worldId = chr.account!!.worldId
        val now = BurningModule.now()
        val service = BurningEventService.get()
        return service.openIn(worldId, Track.SHINE_PASS, now)
            .map { r -> EventContext(r, service.profile(r), Track.SHINE_PASS, chr.userId, chr.id, worldId, now) }
    }

    /** One run that offers any subset of Hyper, Beyond, Item Burning Plus, Challenger Pass, Burning Express, and Shine Pass. */
    @JvmStatic
    fun build(
        run: Optional<EventContext>,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList = build(
        run, run, run.filter { c -> c.run().offers(Track.ITEM_BURNING_PLUS) },
        run.filter { c -> c.run().offers(Track.CHALLENGER_PASS) },
        run.filter { c -> c.run().offers(Track.BURNING_EXPRESS) },
        run.filter { c -> c.run().offers(Track.SHINE_PASS) }, false, winter, worldDates, winterOn,
    )

    /** The Hyper windows follow the Hyper track's run and the Beyond window the Beyond track's. */
    @JvmStatic
    fun build(
        hyperRun: Optional<EventContext>,
        beyondRun: Optional<EventContext>,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList = build(
        hyperRun, beyondRun, Optional.empty<EventContext>(), Optional.empty<EventContext>(),
        Optional.empty<EventContext>(), Optional.empty<EventContext>(), false, winter, worldDates, winterOn,
    )

    /** Hyper, Beyond, and Item Burning Plus windows each follow their respective open run in the world. */
    @JvmStatic
    fun build(
        hyperRun: Optional<EventContext>,
        beyondRun: Optional<EventContext>,
        itemRun: Optional<EventContext>,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList = build(
        hyperRun, beyondRun, itemRun, Optional.empty<EventContext>(), Optional.empty<EventContext>(),
        Optional.empty<EventContext>(), false, winter, worldDates, winterOn,
    )

    /** Hyper, Beyond, Item Burning Plus, and Challenger Pass windows each follow their respective open run in the world. */
    @JvmStatic
    fun build(
        hyperRun: Optional<EventContext>,
        beyondRun: Optional<EventContext>,
        itemRun: Optional<EventContext>,
        challengerRun: Optional<EventContext>,
        heroic: Boolean,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList = build(
        hyperRun, beyondRun, itemRun, challengerRun, Optional.empty<EventContext>(), Optional.empty<EventContext>(),
        heroic, winter, worldDates, winterOn,
    )

    /** Hyper, Beyond, Item Burning Plus, Challenger Pass, and Burning Express windows each follow their open run. */
    @JvmStatic
    fun build(
        hyperRun: Optional<EventContext>,
        beyondRun: Optional<EventContext>,
        itemRun: Optional<EventContext>,
        challengerRun: Optional<EventContext>,
        expressRun: Optional<EventContext>,
        heroic: Boolean,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList = build(
        hyperRun, beyondRun, itemRun, challengerRun, expressRun, Optional.empty<EventContext>(), heroic, winter,
        worldDates, winterOn,
    )

    /** Hyper, Beyond, Item Burning Plus, Challenger Pass, Burning Express, and Shine Pass windows each follow their open run. */
    @JvmStatic
    fun build(
        hyperRun: Optional<EventContext>,
        beyondRun: Optional<EventContext>,
        itemRun: Optional<EventContext>,
        challengerRun: Optional<EventContext>,
        expressRun: Optional<EventContext>,
        shineRun: Optional<EventContext>,
        heroic: Boolean,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList = build(
        RewardDisplayData.slots(), RewardDisplayData.dates(), hyperRun, beyondRun, itemRun,
        challengerRun, expressRun, shineRun, heroic, winter, worldDates, winterOn,
    )

    @JvmStatic
    fun build(
        slots: List<Slot>,
        dates: List<DateNode>,
        hyperRun: Optional<EventContext>,
        beyondRun: Optional<EventContext>,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList = build(
        slots, dates, hyperRun, beyondRun, Optional.empty<EventContext>(), Optional.empty<EventContext>(),
        Optional.empty<EventContext>(), Optional.empty<EventContext>(), false, winter, worldDates, winterOn,
    )

    @JvmStatic
    fun build(
        slots: List<Slot>,
        dates: List<DateNode>,
        hyperRun: Optional<EventContext>,
        beyondRun: Optional<EventContext>,
        itemRun: Optional<EventContext>,
        challengerRun: Optional<EventContext>,
        expressRun: Optional<EventContext>,
        shineRun: Optional<EventContext>,
        heroic: Boolean,
        winter: Map<Int, RewardValue>,
        worldDates: WinterSchedule?,
        winterOn: Boolean,
    ): DisplayList {
        val entries = ArrayList<Entry>()
        val hyperRewards = RunRewards.all(hyperRun)
        val beyondRewards = RunRewards.all(beyondRun)
        val beyondWindows = HashSet<String>()
        for (slot in slots) {
            if (slot.kind() == SlotKind.BEYOND) {
                beyondWindows.add(slot.window())
            }
        }
        for (slot in slots) {
            when (slot.kind()) {
                SlotKind.HYPER -> stepEntries(entries, slot, hyperRewards)
                SlotKind.BEYOND -> stepEntries(entries, slot, beyondRewards)
                SlotKind.WINTER, SlotKind.WINTER_TOOLTIP -> {
                    if (winterOn) {
                        winterEntries(entries, slot, winter[slot.level()])
                    }
                }
                SlotKind.ITEM_KEY -> itemKeyEntries(entries, slot, itemRun)
                SlotKind.CHALLENGER_NORMAL, SlotKind.CHALLENGER_EXP, SlotKind.CHALLENGER_PREMIUM ->
                    challengerEntries(entries, slot, challengerRun, heroic)
                SlotKind.EXPRESS_GENERAL, SlotKind.EXPRESS_SPECIAL -> expressEntries(entries, slot, expressRun)
                SlotKind.SHINE_NORMAL, SlotKind.SHINE_PREMIUM, SlotKind.SHINE_COMPLETE, SlotKind.SHINE_FASHION,
                SlotKind.SHINE_TIME -> shineEntries(entries, slot, shineRun)
                SlotKind.ICON -> {}
            }
        }
        for (node in dates) {
            dateEntry(node, if (beyondWindows.contains(node.window())) beyondRun else hyperRun, worldDates, winterOn)
                .ifPresent { e -> entries.add(e) }
        }
        itemDateLabels(entries, itemRun)
        return DisplayList(revision(entries), java.util.List.copyOf(entries))
    }

    /** @return the shipped or run-changed reward a step slot of the client's window shows, null when it has none */
    @JvmStatic
    fun rewardOf(rewards: List<Reward>, slot: Slot): Reward? {
        if (slot.qrexKey() == RewardDisplayData.NO_KEY) {
            return null
        }
        val beyond = slot.kind() == SlotKind.BEYOND
        val kind = if (beyond) Kind.BEYOND else Kind.HYPER
        val number = slot.qrexKey() % (if (beyond) BEYOND_KEY_BLOCK else HYPER_KEY_BLOCK)
        for (r in rewards) {
            if (r.kind() == kind && r.level() == slot.level() && r.slot() == number) {
                return r
            }
        }
        return null
    }

    private fun stepEntries(entries: MutableList<Entry>, slot: Slot, rewards: List<Reward>) {
        val reward = rewardOf(rewards, slot) ?: return
        val item = if (reward.isSolErda()) RewardDisplayData.solErdaIcon() else reward.item()
        val text = RunRewards.countText(RunRewards.valueOf(reward))
        if (item != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + REWARD_ID, item.toLong()))
        }
        if (text != slot.clientText()) {
            entries.add(Entry.text(slot.path() + SEPARATOR + REWARD_STR, text))
        }
    }

    private fun winterEntries(entries: MutableList<Entry>, slot: Slot, value: RewardValue?) {
        if (value == null) {
            return
        }
        if (slot.kind() == SlotKind.WINTER_TOOLTIP) {
            if (value.item() != slot.clientItem()) {
                entries.add(Entry.number(slot.path() + SEPARATOR + TOOLTIP_ITEM_ID, value.item().toLong()))
            }
            return
        }
        if (value.item() != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID, value.item().toLong()))
        }
        if (slot.countShown() && value.count().toString() != slot.clientText()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT, value.count().toLong()))
        }
    }

    private fun itemKeyEntries(entries: MutableList<Entry>, slot: Slot, itemRun: Optional<EventContext>) {
        if (itemRun.isEmpty) {
            return
        }
        val eightStages = EventSettings.stageProfile(itemRun.get().profile()) == EventSettings.StageProfile.EIGHT
        val targetWindow = if (eightStages) WINDOW_ITEM_EIGHT else WINDOW_ITEM_ELEVEN
        if (slot.window() != targetWindow) {
            return
        }
        val key = effectiveItemKey(itemRun.get().profile())
        if (key.item() != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID, key.item().toLong()))
        }
        val clientCount = if (slot.clientText().isEmpty()) 0 else slot.clientText().toInt()
        if (slot.countShown() && key.count() != clientCount) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT, key.count().toLong()))
        }
    }

    private fun challengerEntries(
        entries: MutableList<Entry>,
        slot: Slot,
        challengerRun: Optional<EventContext>,
        heroic: Boolean,
    ) {
        if (challengerRun.isEmpty) {
            return
        }
        val track = when (slot.kind()) {
            SlotKind.CHALLENGER_EXP -> CHALLENGER_EXP
            SlotKind.CHALLENGER_PREMIUM -> CHALLENGER_PREMIUM
            else -> CHALLENGER_NORMAL
        }
        val key = CHALLENGER_SLOT_PREFIX + track + CHALLENGER_KEY_SEPARATOR + slot.level()
        val override = challengerRun.get().profile().overrides().rewards().get(key) ?: return
        val clientCount = overrideItemEntries(entries, slot, override)
        if (heroic && slot.kind() == SlotKind.CHALLENGER_PREMIUM && slot.level() == CHALLENGER_HEROIC_CUBE_LEVEL) {
            if (override.item() != CHALLENGER_HEROIC_CUBE_ITEM) {
                entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID_REBOOT, override.item().toLong()))
            }
            if (slot.countShown() && override.count() != clientCount) {
                entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT_REBOOT, override.count().toLong()))
            }
        }
    }

    private fun expressEntries(entries: MutableList<Entry>, slot: Slot, expressRun: Optional<EventContext>) {
        if (expressRun.isEmpty) {
            return
        }
        val track = if (slot.kind() == SlotKind.EXPRESS_SPECIAL) EXPRESS_SPECIAL else EXPRESS_GENERAL
        val key = EXPRESS_SLOT_PREFIX + track + CHALLENGER_KEY_SEPARATOR + slot.level()
        val override = expressRun.get().profile().overrides().rewards().get(key)
        if (override != null) {
            overrideItemEntries(entries, slot, override)
        }
    }

    private fun shineEntries(entries: MutableList<Entry>, slot: Slot, shineRun: Optional<EventContext>) {
        if (shineRun.isEmpty) {
            return
        }
        val track = when (slot.kind()) {
            SlotKind.SHINE_PREMIUM -> SHINE_PREMIUM
            SlotKind.SHINE_COMPLETE -> SHINE_COMPLETE
            SlotKind.SHINE_FASHION -> SHINE_FASHION
            SlotKind.SHINE_TIME -> SHINE_TIME
            else -> SHINE_NORMAL
        }
        val key = SHINE_SLOT_PREFIX + track + CHALLENGER_KEY_SEPARATOR + slot.level()
        val override = shineRun.get().profile().overrides().rewards().get(key)
        if (override != null) {
            overrideItemEntries(entries, slot, override)
        }
    }

    private fun overrideItemEntries(entries: MutableList<Entry>, slot: Slot, override: RewardValue): Int {
        val clientCount = if (slot.clientText().isEmpty()) 0 else slot.clientText().toInt()
        if (override.item() != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID, override.item().toLong()))
        }
        if (slot.countShown() && override.count() != clientCount) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT, override.count().toLong()))
        }
        return clientCount
    }

    private fun effectiveItemKey(profile: BurningEventData?): RewardValue {
        val override = profile!!.overrides().reward(ITEM_KEY_SLOT)
        if (override.isPresent) {
            return override.get()
        }
        val itemId = ruleInt(profile, ITEM_KEY_ITEM_RULE, DEFAULT_KEY_ITEM)
        val count = ruleInt(profile, ITEM_KEYS_PER_STAGE_RULE, DEFAULT_KEYS_PER_STAGE)
        return RewardValue(itemId, count, 0)
    }

    private fun ruleInt(profile: BurningEventData?, key: String, fallback: Int): Int {
        if (profile == null) {
            return fallback
        }
        var raw = profile.overrides().rule(key)
        if (raw.isEmpty) {
            raw = try {
                profile.optionalRule(key)
            } catch (e: IllegalStateException) {
                return fallback
            }
        }
        if (raw.isEmpty) {
            return fallback
        }
        return try {
            raw.get().trim().toInt()
        } catch (e: NumberFormatException) {
            fallback
        }
    }

    private fun itemDateLabels(entries: MutableList<Entry>, itemRun: Optional<EventContext>) {
        if (itemRun.isEmpty || EventSettings.stageProfile(itemRun.get().profile()) == EventSettings.StageProfile.EIGHT) {
            return
        }
        val fmt = ITEM_LABEL_DATE.withZone(FileTime.clientZone())
        val range = fmt.format(itemRun.get().run().config().start()) + " ~ " +
            fmt.format(itemRun.get().run().progressionEnd())
        if (range == ITEM_LABEL_DEFAULT) {
            return
        }
        for (path in ITEM_DATE_LABELS) {
            entries.add(Entry.text(path, range))
        }
    }

    private fun dateEntry(
        node: DateNode,
        run: Optional<EventContext>,
        world: WinterSchedule?,
        winterOn: Boolean,
    ): Optional<Entry> {
        val anchor = node.anchor()
        val value: Long
        if (anchor == Anchor.RUN_END_START || anchor == Anchor.RUN_END_END) {
            if (run.isEmpty) {
                return Optional.empty()
            }
            val end = run.get().run().progressionEnd()
            val lastDay = LocalDateTime.ofInstant(end, FileTime.clientZone()).toLocalDate()
            value = DisplayClock.toClient(lastDay.atTime(if (anchor == Anchor.RUN_END_START) FIRST_MINUTE else LAST_MINUTE))
        } else {
            if (!winterOn || world == null) {
                return Optional.empty()
            }
            val from = winterDay(WinterSchedule.CLIENT, anchor)
            val to = winterDay(world, anchor)
            value = DisplayClock.toClient(
                DisplayClock.wall(node.clientValue()).plusDays(ChronoUnit.DAYS.between(from, to)),
            )
        }
        return if (value == node.clientValue()) Optional.empty() else Optional.of(Entry.number(node.path(), value))
    }

    private fun winterDay(schedule: WinterSchedule, anchor: Anchor): LocalDate = when (anchor) {
        Anchor.WINTER_START -> schedule.start()
        Anchor.WINTER_DDAY -> schedule.dday()
        Anchor.WINTER_END -> schedule.end()
        else -> throw IllegalArgumentException("$anchor isn't a Winter date")
    }

    /** @return a hash of the entries that doesn't change from one run of the server to the next */
    private fun revision(entries: List<Entry>): Int {
        var hash = 1
        for (e in entries) {
            hash = HASH_BASE * hash + java.util.Objects.hash(e.path(), e.kind().name, e.number(), e.text())
        }
        return hash
    }
}
