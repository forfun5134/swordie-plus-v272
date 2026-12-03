package net.swordie.ms.eventlist

import net.swordie.ms.client.User
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.CharacterMutation
import net.swordie.ms.client.character.HeroicItemReward
import net.swordie.ms.client.character.MenuModule
import net.swordie.ms.client.character.items.Equip
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.client.character.quest.Quest
import net.swordie.ms.client.character.quest.QuestManager
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.connection.packet.field.FieldPacket
import net.swordie.ms.connection.packet.model.MessagePacket
import net.swordie.ms.constants.FeatureValues
import net.swordie.ms.constants.GameConstants
import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.constants.ServerFeatures
import net.swordie.ms.constants.ServerFeatures.Feature
import net.swordie.ms.enums.QuestStatus
import net.swordie.ms.eventlist.WinterAccounts.Decision
import net.swordie.ms.eventlist.WinterAccounts.Done
import net.swordie.ms.eventlist.WinterSchedule.Phase
import net.swordie.ms.life.mob.Mob
import net.swordie.ms.loaders.QuestData
import net.swordie.ms.scripts.ScriptManagerImpl
import net.swordie.ms.scripts.ScriptType
import net.swordie.ms.util.ResetClock
import net.swordie.ms.world.events.RunRewards.RewardValue
import net.swordie.ms.world.eventlist.EventList
import net.swordie.ms.world.eventlist.EventList.Entry
import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.sql.Connection
import java.sql.SQLException
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Supplier
import java.util.stream.Collectors

/**
 * The GMS Winter Countdown: window 1695 (UI.wz UIWindowEvent4.img/2511WinterCountDown), Cassandra, quest 102601. Each
 * world has its own switch, dates and numbers (its settings); progress belongs to the account, in its row
 * (WinterCountdownStore), and the acting character's quest records are written from it for the window. Days are the
 * server's own dates. The rewards are per world (WinterRewardStore): the client's own unless the world's admin changed
 * a slot.
 *
 * The members the Java tests and the web API reach (the button ids, `Hooks`/`Ctx`/`View`/`Pass`, `context`, `use`, …)
 * are public here, and the nested classes keep the accessors (`on()`, `schedule()`, `progress()`, `written()`, …) the
 * Java record versions had.
 */
object WinterCountdown {

    private val log = LogManager.getLogger()

    const val WINDOW: Int = 1695

    /** Cassandra */
    const val NPC: Int = 9010010

    const val SCRIPT = "eventlist/winterCountdown"
    const val TITLE = "Winter Countdown"
    const val MIN_LEVEL: Int = 101
    const val QUEST = 102601
    const val COUNTDOWN = 600180
    const val GIFTS = 600181
    const val HUNT = 600182
    const val SPECIAL = 600183
    const val DAYS: Int = WinterProgress.GIFTS
    const val MAX_FILLS: Int = 15
    const val FILLS_PER_GIFT: Int = 5

    /** kills an account counts in memory before they are written to its row */
    const val FLUSH_KILLS = 100

    /** a symbol a gift makes starts with this much experience */
    private const val SYMBOL_START_EXP = 1

    /** the script's start for a character that doesn't take part yet (not a button) */
    const val JOIN = 0

    // the window's button ids (UI.wz "id")
    const val BUTTON_HELP = 1001
    const val BUTTON_PARTICIPATE = 2022
    const val BUTTON_PASS = 2023
    const val BUTTON_COUNTDOWN_GIFT = 2024
    const val BUTTON_COUNTDOWN_ALL = 2100
    const val BUTTON_WINTER_GIFT = 2044
    const val BUTTON_WINTER_ALL = 2101
    const val BUTTON_COLLECT = 1100
    const val BUTTON_COUPON_3X = 4055
    const val BUTTON_COUPON_4X = 4056
    const val BUTTON_SPECIAL_GIFT = 2099

    /** the Special Power gauge is a percent */
    const val GAUGE_FULL = 100

    // the choices of Cassandra's Special Mission menu
    private const val MISSION_FILL = 1
    private const val MISSION_COUPONS_3X = 2
    private const val MISSION_COUPONS_4X = 3
    private const val MISSION_SPECIAL_GIFT = 4
    private const val MISSION_HELP = 5

    // reward slots: 1-15 Countdown Gifts, 16-30 Winter Gifts (the window's item slots), then these
    const val REWARD_COUPON_3X = 31
    const val REWARD_COUPON_4X = 32
    const val REWARD_SPECIAL_GIFT = 33

    const val NO_REWARD = "This gift's rewards couldn't be found, so nothing was claimed. Please tell a GM."
    const val NO_ROOM = "Please make room in your inventory for all of this gift's items first."
    const val LAST_GIFT = "\r\nYou completed every date, so #bWinter Gift $DAYS#k is yours too!"
    const val NOT_SAVED = "Winter Countdown couldn't be saved just now. Nothing changed: please try again."

    /** the Event List's entry for this window (event-list-272.tsv, category 3) */
    const val ENTRY_CATEGORY = 3
    const val ENTRY_ID = 7
    private val ENTRY_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ROOT)
    private const val ENTRY_DAY_START = "0000"
    private const val ENTRY_DAY_END = "2359"
    private val LAST_MINUTE_OF_DAY: LocalTime = LocalTime.of(23, 59)
    private val UNTIL: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd/yyyy (EEE) hh:mm a", Locale.US)

    private val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d", Locale.ROOT)

    /** A claim's items made ready: written in the claim's own transaction, shown to the character after the commit. */
    interface Delivery {
        @Throws(SQLException::class)
        fun write(con: Connection)

        fun publish()
    }

    /** Makes a claim's items, every one of them at once. */
    fun interface Giver {
        /** @return the items ready to write, or null when they don't all fit */
        fun prepare(chr: Char, items: List<RewardValue>): Delivery?
    }

    /** Writes the acting character's quest records from its account's progress. */
    interface Display {
        fun show(chr: Char, progress: WinterProgress, ctx: Ctx)

        /** Between writes: the week's kill count alone. */
        fun kills(chr: Char, kills: Int)
    }

    @JvmField
    val QUEST_RECORDS: Display = object : Display {
        override fun show(chr: Char, progress: WinterProgress, ctx: Ctx) {
            writeRecords(chr, progress, ctx)
        }

        override fun kills(chr: Char, kills: Int) {
            val qm = chr.questManager
            synchronized(qm) {
                val hunt = record(chr, HUNT)
                hunt.setProperty("m0", kills.toString())
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(hunt)))
            }
        }
    }

    /** @param clock the event's clock @param accounts the account rows @param giver the claim items @param display the records */
    class Hooks constructor(
        private val eventClock: Clock,
        private val rows: WinterAccounts,
        private val rewardGiver: Giver,
        private val records: Display,
    ) {
        fun clock(): Clock = eventClock

        fun accounts(): WinterAccounts = rows

        fun giver(): Giver = rewardGiver

        fun display(): Display = records
    }

    /** the reset clock's wall time: the event's days turn with the server's resets, in the client's clock zone */
    @JvmField
    val RESET_ZONE: Clock = object : Clock() {
        override fun getZone(): ZoneId = ResetClock.zone()

        override fun withZone(zone: ZoneId): Clock = system(zone)

        override fun instant(): Instant = Instant.ofEpochMilli(ResetClock.millis())
    }

    @JvmField
    val SERVER: Hooks = Hooks(
        RESET_ZONE,
        WinterAccounts(WinterAccounts.Connections { HikariCPDataSource.getConnection() }),
        Giver { chr, items -> itemDelivery(chr, items) },
        QUEST_RECORDS,
    )

    /** The server's items: new item rows the claim's transaction writes, as the burning-event claims do. */
    @JvmStatic
    fun itemDelivery(chr: Char, items: List<RewardValue>): Delivery? {
        val grants = ArrayList<HeroicItemReward.Grant>()
        for (item in items) {
            grants.add(
                if (item.symbolLevel() > 0) {
                    HeroicItemReward.Grant(item.item(), 1, 0, 0, symbolAt(item.item(), item.symbolLevel(), chr.job))
                } else {
                    HeroicItemReward.Grant(item.item(), item.count(), 0)
                },
            )
        }
        val plans = HeroicItemReward.prepareGrants(chr, grants, CharacterMutation.guards(chr)) ?: return null
        return object : Delivery {
            override fun write(con: Connection) {
                for (plan in plans) {
                    plan.write(con)
                }
            }

            override fun publish() {
                plans.forEach { it.publish() }
                for (item in items) {
                    HeroicItemReward.receipt(chr, item.item(), if (item.symbolLevel() > 0) 1 else item.count())
                }
            }
        }
    }

    /** @return what makes a new symbol of that level, as a gift gives it */
    @JvmStatic
    fun symbolAt(itemId: Int, level: Int, job: Short): Consumer<Item> {
        if (!ItemConstants.isSymbol(itemId) || level > ItemConstants.getMaxSymbolLevel(itemId)) {
            throw IllegalArgumentException("$itemId can't be a level $level symbol")
        }
        return Consumer { item ->
            if (item !is Equip) {
                throw IllegalStateException("$itemId is no symbol equip")
            }
            item.initSymbolStats(level, SYMBOL_START_EXP, job)
        }
    }

    // static like the API the scripts and handlers call; an instance seam would make the class a singleton
    @Volatile
    private var hooks: Hooks = SERVER

    /** Tests only: another clock, database, giver or display. */
    @JvmStatic
    fun use(replacement: Hooks?) {
        hooks = replacement ?: SERVER
        KILLS.clear()
    }

    /** A world's settings for the event. @param schedule null when its dates are out of order */
    class Settings constructor(
        private val enabled: Boolean,
        private val worldSchedule: WinterSchedule?,
        private val price: Int,
        private val killsEachFill: Int,
        private val fillsEachWeek: Int,
    ) {
        fun on(): Boolean = enabled

        fun schedule(): WinterSchedule? = worldSchedule

        fun passPrice(): Int = price

        fun killsPerFill(): Int = killsEachFill

        fun fillsPerWeek(): Int = fillsEachWeek

        fun weeklyKills(): Int = fillsEachWeek * killsEachFill

        companion object {
            @JvmStatic
            fun of(v: FeatureValues): Settings = Settings(
                v.on(Feature.WINTER_COUNTDOWN),
                WinterSchedule.of(v),
                v.getInt(Feature.WINTER_PASS_PRICE),
                v.getInt(Feature.WINTER_KILLS_PER_FILL),
                v.getInt(Feature.WINTER_FILLS_PER_WEEK),
            )
        }
    }

    /** @return the character's world's own settings, or null when they can't be read (never a stand-in) */
    @JvmStatic
    fun settingsOf(chr: Char): Settings? {
        val own = ServerFeatures.ownWorldValues(chr)
        return if (own == null) null else Settings.of(own)
    }

    /** One action's character, world settings and moment; only ever made with the world's own valid schedule. */
    class Ctx constructor(private val character: Char, private val worldSettings: Settings, private val at: LocalDateTime) {
        init {
            if (worldSettings.schedule() == null) {
                throw IllegalArgumentException("Winter Countdown acts only on a world's own dates")
            }
        }

        fun chr(): Char = character

        fun settings(): Settings = worldSettings

        fun now(): LocalDateTime = at

        fun schedule(): WinterSchedule = worldSettings.schedule()!!

        fun today(): LocalDate = at.toLocalDate()

        fun phase(): Phase = schedule().phase(at)

        fun accountId(): Int = character.account!!.id
    }

    @JvmStatic
    fun now(): LocalDateTime = LocalDateTime.now(hooks.clock())

    // the switch

    /** @return whether the character can use the event now: see [context] */
    @JvmStatic
    fun running(chr: Char?): Boolean = context(chr) != null

    /**
     * @return the action's context when the event runs for the character: its Event List entry is enabled, its world
     * has it on and is inside its dates, and the character has the level; otherwise null
     */
    @JvmStatic
    fun context(chr: Char?): Ctx? {
        if (chr == null || chr.account == null) {
            return null
        }
        val entry = entry()
        if (entry == null || chr.level < minLevel(entry)) {
            return null
        }
        val settings = settingsOf(chr)
        val now = now()
        if (settings == null || !settings.on() || settings.schedule() == null || !settings.schedule()!!.inside(now)) {
            return null
        }
        return Ctx(chr, settings, now)
    }

    /**
     * @return the GM tools' context: the target's world settings, whether the event runs or not; null when the world's
     * own dates can't be read, so nothing is stamped, started over or joined from a stand-in
     */
    @JvmStatic
    fun gmContext(target: Char?): Ctx? {
        val settings = if (target == null || target.account == null) null else settingsOf(target)
        return if (settings == null || settings.schedule() == null) null else Ctx(target!!, settings, now())
    }

    /** @return the Event List entry that opens this window, or null; its dates aren't read */
    @JvmStatic
    fun entry(): Entry? = EventList.find(ENTRY_CATEGORY, ENTRY_ID)

    /** @return the level the event takes: the event's own floor, or the entry's when that is higher */
    @JvmStatic
    fun minLevel(entry: Entry?): Int = maxOf(MIN_LEVEL, if (entry == null) 0 else entry.minLevel())

    /** @return the floor of the entry, the event's own floor without one */
    @JvmStatic
    fun minLevel(): Int = minLevel(entry())

    /** @return the Event List entry as the character's world runs it (its dates), or null when it isn't listed there */
    @JvmStatic
    fun listEntry(chr: Char?): Entry? {
        val e = entry()
        if (e == null || chr == null || chr.account == null) {
            return null
        }
        val s = settingsOf(chr)
        if (s == null || !s.on() || s.schedule() == null || !s.schedule()!!.inside(now())) {
            return null
        }
        val start = s.schedule()!!.start()
        val end = s.schedule()!!.end()
        val from = start.format(ENTRY_DATE) + ENTRY_DAY_START
        return Entry(
            e.category(), e.id(), e.title(), e.description(), e.eligibility(),
            "Until " + end.atTime(LAST_MINUTE_OF_DAY).format(UNTIL), from, end.format(ENTRY_DATE) + ENTRY_DAY_END,
            from, e.season(), e.action(), e.openAction(), e.coverFlags(), e.ui(), e.icon(), e.background(), e.tag(),
            minLevel(e), e.jobs(), e.ranks(), e.worlds(), e.shownIf(), e.states(), e.alertIf(), e.rewards(),
            e.endFlags(), e.stateMode(), e.click(),
        )
    }

    /** @return the event's state in the character's world: ON running, SET before its dates, ENDED, or OFF */
    @JvmStatic
    fun state(chr: Char?): String {
        if (listEntry(chr) != null) {
            return "ON"
        }
        val s = if (chr == null) null else settingsOf(chr)
        if (entry() == null || s == null || !s.on() || s.schedule() == null) {
            return "OFF"
        }
        return if (s.schedule()!!.phase(now()) == Phase.ENDED) "ENDED" else "SET"
    }

    // the window

    /** The event's Participate (event list): the records for today, then the window. */
    @JvmStatic
    fun open(chr: Char) {
        val c = context(chr) ?: return
        val p = progress(c)
        if (p == null) {
            if (!MenuModule.isBusy(chr)) {
                chr.scriptManager.startScript(NPC, SCRIPT, ScriptType.Npc, mapOf<String, Any>("winterButton" to JOIN))
            }
            return
        }
        hooks.display().show(chr, p, c)
        chr.write(FieldPacket.openUI(WINDOW))
    }

    /** At channel entry: the window's records from the account's progress. */
    @JvmStatic
    fun onEnter(chr: Char) {
        val c = context(chr) ?: return
        val p = progress(c)
        if (p != null) {
            hooks.display().show(chr, p, c)
        }
    }

    /** At logout: the kills counted in memory go to the account's row. */
    @JvmStatic
    fun onLogout(chr: Char?) {
        flushKills(chr)
        if (chr != null && chr.account != null) {
            KILLS.remove(chr.account!!.id)
        }
    }

    /** Writes the kills the account counted in memory (logout, the channel's shutdown save); none, nothing is read. */
    @JvmStatic
    fun flushKills(chr: Char?) {
        if (chr == null || chr.account == null) {
            return
        }
        val k = KILLS[chr.account!!.id] ?: return
        synchronized(k) {
            if (!k.joined || k.pending == 0) {
                return
            }
        }
        val c = gmContext(chr)
        if (c == null) {
            log.warn(
                "[Winter Countdown] account {}: its world's dates can't be read, so its pending kills aren't written",
                chr.account!!.id,
            )
            return
        }
        act(c) { Decision.keep<Void?>(null) }
    }

    /** @return the account's progress after a restart for everyone was applied, or null when it doesn't take part */
    private fun progress(c: Ctx): WinterProgress? {
        try {
            var p = hooks.accounts().load(c.accountId())
            val reset = EventResets.of(TITLE)
            if (p != null && reset > 0 && p.joinedAtMs < reset) {
                hooks.accounts().delete(c.accountId())
                clearRecords(c.chr())
                p = null
            }
            remember(c, p)
            if (p != null && p.scheduleStamp != c.schedule().stamp()) {
                val fresh = act(c) { Decision.keep<Void?>(null) } // starts over under the row's lock
                return if (fresh == null) null else fresh.progress()
            }
            return p
        } catch (e: SQLException) {
            log.error("[Winter Countdown] couldn't read account " + c.accountId(), e)
            c.chr().chatMessage(NOT_SAVED)
            return null
        }
    }

    /**
     * A button of a window (UI_BUTTON_REQUEST); only window 1695's are Winter Countdown's.
     * @return whether the window is this event's, so no other window's handler sees the button
     */
    @JvmStatic
    fun onButton(chr: Char, ui: Int, button: Int): Boolean {
        if (ui != WINDOW) {
            return false
        }
        press(chr, button)
        return true
    }

    private fun press(chr: Char, button: Int) {
        val c = context(chr) ?: return
        if (button == BUTTON_HELP || button == BUTTON_PASS || button == BUTTON_PARTICIPATE) {
            if (!MenuModule.isBusy(chr)) {
                chr.scriptManager.startScript(NPC, SCRIPT, ScriptType.Npc, mapOf<String, Any>("winterButton" to button))
            }
            return
        }
        var message: String?
        if (button >= BUTTON_COUNTDOWN_GIFT && button < BUTTON_COUNTDOWN_GIFT + DAYS) {
            message = claimGifts(c, true, listOf(button - BUTTON_COUNTDOWN_GIFT + 1))
        } else if (button == BUTTON_COUNTDOWN_ALL) {
            message = claimGifts(c, true, allDays())
        } else if (button >= BUTTON_WINTER_GIFT && button < BUTTON_WINTER_GIFT + DAYS) {
            message = claimGifts(c, false, listOf(button - BUTTON_WINTER_GIFT + 1))
        } else if (button == BUTTON_WINTER_ALL) {
            message = claimGifts(c, false, allDays())
        } else if (button == BUTTON_COLLECT) {
            message = collect(c)
        } else if (button == BUTTON_COUPON_3X || button == BUTTON_COUPON_4X) {
            message = claimCoupons(c, button == BUTTON_COUPON_3X)
        } else if (button == BUTTON_SPECIAL_GIFT) {
            message = claimSpecialGift(c)
        } else {
            return // the window's own buttons (close, tooltips, locked slots)
        }
        if (message != null && message.isNotEmpty()) {
            chr.boxMessage(message)
        }
    }

    private fun allDays(): List<Int> {
        val days = ArrayList<Int>()
        for (i in 1..DAYS) {
            days.add(i)
        }
        return days
    }

    // the rules, on the account's progress

    /** What the window shows besides the row's own values. */
    class View constructor(
        private val shownDay: Int,
        private val finishedToday: Boolean,
        private val usablePasses: Int,
        private val daysToDday: Long,
        private val giftsOpen: Boolean,
        private val specialStarted: Boolean,
        private val powerGauge: Int,
        private val specialAvailable: Int,
        private val canFill: Boolean,
        private val killsThisWeek: Int,
        private val fillsThisWeek: Int,
    ) {
        fun day(): Int = shownDay

        fun doneToday(): Boolean = finishedToday

        fun passCount(): Int = usablePasses

        fun dDay(): Long = daysToDday

        fun winterGiftsOpen(): Boolean = giftsOpen

        fun specialSet(): Boolean = specialStarted

        fun gauge(): Int = powerGauge

        fun specialCan(): Int = specialAvailable

        fun collect(): Boolean = canFill

        fun weekKills(): Int = killsThisWeek

        fun weekFills(): Int = fillsThisWeek
    }

    @JvmStatic
    fun weekNumber(today: LocalDate): Int =
        WinterSchedule.number(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.THURSDAY)))

    /** A new week (Thursday): the week's kills and fills start over. */
    @JvmStatic
    fun rollWeek(p: WinterProgress, today: LocalDate) {
        val weekNow = weekNumber(today)
        if (p.missionWeek != weekNow) {
            p.missionWeek = weekNow
            p.killsThisWeek = 0
            p.fillsThisWeek = 0
        }
    }

    @JvmStatic
    fun view(p: WinterProgress, c: Ctx): View {
        val s = c.schedule()
        val today = c.today()
        val thisWeek = p.missionWeek == weekNumber(today)
        val kills = (if (thisWeek) p.killsThisWeek else 0) + pendingKills(p.accountId, today)
        val fills = if (thisWeek) p.fillsThisWeek else 0
        val shownDay: Int
        val finishedToday: Boolean
        val usablePasses: Int
        val phase = c.phase()
        if (phase == Phase.WINTER_GIFTS || phase == Phase.ENDED) {
            val slot = s.giftDay(today)
            shownDay = p.unlockedWinterGifts()
            finishedToday = p.gift(false, slot) >= WinterProgress.CAN_CLAIM
            usablePasses = if (phase == Phase.ENDED) 0 else missedSlots(p, slot).size
        } else {
            shownDay = p.daysCounted
            finishedToday = p.lastCheckIn == WinterSchedule.number(today)
            usablePasses = missedDays(p, c, finishedToday)
        }
        val all = p.fillsTotal
        val gauge = if (all == 0) {
            0
        } else if (all % FILLS_PER_GIFT == 0) {
            GAUGE_FULL
        } else {
            all % FILLS_PER_GIFT * (GAUGE_FULL / FILLS_PER_GIFT)
        }
        val collect = fills < c.settings().fillsPerWeek() && all < MAX_FILLS &&
            kills >= (fills + 1) * c.settings().killsPerFill() && s.missionOpen(c.now())
        return View(
            shownDay, finishedToday, usablePasses, s.daysToDday(today), !c.now().isBefore(s.winterGiftsFrom()),
            !c.now().isBefore(s.specialGiftsFrom()), gauge, maxOf(0, all / FILLS_PER_GIFT - p.specialGiftCount),
            collect, kills, fills,
        )
    }

    /** @return the calendar's earlier Winter Gifts (before today's) that weren't unlocked */
    @JvmStatic
    fun missedSlots(p: WinterProgress, todaySlot: Int): List<Int> {
        val missed = ArrayList<Int>()
        for (i in 1 until todaySlot) {
            if (p.gift(false, i) < WinterProgress.CAN_CLAIM) {
                missed.add(i)
            }
        }
        return missed
    }

    /** @return the days the countdown could have been done before today, minus the days it was */
    @JvmStatic
    fun missedDays(p: WinterProgress, c: Ctx, doneToday: Boolean): Int {
        if (c.now().isBefore(c.schedule().startsAt())) {
            return 0
        }
        val before = ChronoUnit.DAYS.between(c.schedule().start(), c.today())
        val doneBefore = p.daysCounted - (if (doneToday) 1 else 0)
        return maxOf(0L, minOf(DAYS - p.daysCounted.toLong(), before - doneBefore)).toInt()
    }

    /** @return the gift a check-in unlocked (the countdown's day, or the calendar's Winter Gift), or a refusal */
    class CheckIn constructor(
        private val unlocked: Int,
        private val why: String?,
        private val completesAll: Boolean,
    ) {
        constructor(unlocked: Int, why: String?) : this(unlocked, why, false)

        fun gift(): Int = unlocked

        fun refusal(): String? = why

        fun lastGift(): Boolean = completesAll
    }

    /** Today's countdown, or with the Winter Pass a missed date's; changes p only when it unlocks something. */
    @JvmStatic
    fun checkIn(p: WinterProgress, c: Ctx, pass: Boolean): CheckIn {
        val phase = c.phase()
        if (phase == Phase.ENDED) {
            return CheckIn(0, "Winter Countdown has ended.")
        }
        if (phase == Phase.BEFORE) {
            return CheckIn(0, "Winter Countdown hasn't started yet.")
        }
        if (phase == Phase.WINTER_GIFTS) {
            var slot = c.schedule().giftDay(c.today())
            if (pass) {
                val missed = missedSlots(p, slot)
                if (missed.isEmpty()) {
                    return CheckIn(0, "You have no missed dates to complete.")
                }
                slot = missed[0]
            } else if (p.gift(false, slot) >= WinterProgress.CAN_CLAIM) {
                return CheckIn(0, "You completed today's countdown.")
            }
            p.setGift(false, slot, WinterProgress.CAN_CLAIM)
            val last = p.gift(false, DAYS) < WinterProgress.CAN_CLAIM &&
                p.unlockedWinterGifts() >= WinterSchedule.WINTER_DAYS
            if (last) {
                p.setGift(false, DAYS, WinterProgress.CAN_CLAIM) // every date done: the last gift too
            }
            return CheckIn(slot, null, last)
        }
        if (p.daysCounted >= DAYS) {
            return CheckIn(0, "You completed every available date countdown.")
        }
        val today = WinterSchedule.number(c.today())
        if (if (pass) missedDays(p, c, p.lastCheckIn == today) < 1 else p.lastCheckIn == today) {
            return CheckIn(
                0,
                if (pass) "You have no missed dates to complete." else "You completed today's countdown.",
            )
        }
        p.daysCounted = p.daysCounted + 1
        val day = p.daysCounted
        if (!pass) {
            p.lastCheckIn = today
        }
        for (countdown in booleanArrayOf(true, false)) {
            if (p.gift(countdown, day) == WinterProgress.LOCKED) {
                p.setGift(countdown, day, WinterProgress.CAN_CLAIM)
            }
        }
        return CheckIn(day, null)
    }

    // the actions: decided and written on the account's row, then given

    /** A change's own decision, apart from the kills and the start-over it carries into the same write. */
    private class Decided<T> constructor(private val changed: Boolean, private val payloadValue: T) {
        fun shouldWrite(): Boolean = changed

        fun payload(): T = payloadValue
    }

    /**
     * Runs one change on the account's locked row: a start-over for another schedule, the new week and the pending
     * kills go with it. @return null when the account doesn't take part or nothing could be saved
     */
    private fun <T> act(c: Ctx, decide: Function<WinterProgress, Decision<T>>): Done<T>? =
        act(c, decide) { _ -> null }

    /** @param delivery the items a written decision gives, written in its transaction; null for none */
    private fun <T> act(
        c: Ctx,
        decide: Function<WinterProgress, Decision<T>>,
        delivery: Function<T, Delivery?>,
    ): Done<T>? {
        val account = c.accountId()
        val kills = takeKills(account, c.today())
        val cap = c.settings().weeklyKills()
        val stamp = c.schedule().stamp()
        val raw: Done<Decided<T>>
        try {
            raw = hooks.accounts().change(account, System.currentTimeMillis(), Function<WinterProgress, Decision<Decided<T>>> { p ->
                val fresh = p.startOverFor(stamp)
                rollWeek(p, c.today())
                p.killsThisWeek = Math.min(cap, p.killsThisWeek + kills)
                val d = decide.apply(p)
                Decision(d.write() || kills > 0 || fresh, Decided(d.write(), d.result()))
            }, WinterAccounts.AlsoWrite<Decided<T>> { con, decided ->
                val items = if (decided.shouldWrite()) delivery.apply(decided.payload()) else null
                items?.write(con)
            }) ?: return null
        } catch (e: SQLException) {
            returnKills(account, kills)
            log.error("[Winter Countdown] couldn't save account $account", e)
            c.chr().chatMessage(NOT_SAVED)
            return null
        } catch (e: RuntimeException) {
            returnKills(account, kills)
            log.error("[Winter Countdown] couldn't save account $account", e)
            c.chr().chatMessage(NOT_SAVED)
            return null
        }
        val done = Done(raw.progress(), raw.written() && raw.result().shouldWrite(), raw.result().payload())
        try {
            remember(c, done.progress())
            hooks.display().show(c.chr(), done.progress(), c)
        } catch (e: RuntimeException) {
            log.error("[Winter Countdown] account $account was saved but its records couldn't be shown", e)
        }
        return done
    }

    /**
     * Shows the items of a committed claim. They are in the database already: when they can't reach the character,
     * it is quarantined and closed, so its next login loads them and nothing stale is saved over them.
     */
    private fun deliver(c: Ctx, items: Delivery, what: String) {
        try {
            items.publish()
        } catch (e: RuntimeException) {
            log.error(
                String.format(
                    "[Winter Countdown] %s (%d) claimed %s; the items are saved and reach the " +
                        "character at its next login",
                    c.chr().name, c.chr().id, what,
                ),
                e,
            )
            CharacterMutation.quarantine(c.chr())
            c.chr().client?.close()
        }
    }

    /** A claim's items ready to write, or why it is refused. */
    private class Prepared constructor(private val items: Delivery?, private val why: String?) {
        fun delivery(): Delivery? = items

        fun refusal(): String? = why
    }

    /** @return the claim's items ready to write, or the refusal when a step gives nothing or they don't fit */
    private fun prepare(c: Ctx, steps: List<List<RewardValue>>): Prepared {
        val all = ArrayList<RewardValue>()
        for (step in steps) {
            if (step.isEmpty()) {
                return Prepared(null, NO_REWARD)
            }
            all.addAll(step)
        }
        val ready: Delivery?
        try {
            ready = hooks.giver().prepare(c.chr(), all)
        } catch (e: RuntimeException) {
            log.error("[Winter Countdown] a reward of account " + c.accountId() + " can't be made", e)
            return Prepared(null, NO_REWARD)
        }
        return if (ready == null) Prepared(null, NO_ROOM) else Prepared(ready, null)
    }

    /** Runs a claim under the character lock, unless an earlier claim left the character waiting for its reload. */
    private fun <T> claiming(c: Ctx, claim: Supplier<T>): T? {
        CharacterMutation.LOCK.lock()
        try {
            if (CharacterMutation.isQuarantined(c.chr())) {
                return null
            }
            return claim.get()
        } finally {
            CharacterMutation.LOCK.unlock()
        }
    }

    /** Participate: today's check-in. @return what to tell the player */
    @JvmStatic
    fun participate(c: Ctx): String {
        val done = act(c) { p ->
            val r = checkIn(p, c, false)
            if (r.refusal() == null) Decision.write(r) else Decision.keep(r)
        } ?: return "Talk to me first to join the Winter Countdown!"
        val r = done.result()
        if (r.refusal() != null) {
            return r.refusal()!!
        }
        return if (c.phase() == Phase.WINTER_GIFTS) {
            "You've checked-in for today's countdown! #bWinter Gift " + r.gift() + "#k is ready to claim!" +
                (if (r.lastGift()) LAST_GIFT else "")
        } else {
            "You've checked-in for today's countdown! You should have some new gifts you can claim!"
        }
    }

    /** The Winter Pass. @return the gifts it unlocked, or a refusal */
    class Pass constructor(private val unlocked: List<Int>, private val why: String?) {
        fun gifts(): List<Int> = unlocked

        fun refusal(): String? = why
    }

    /** Uses the Winter Pass count times: the Maple Points are taken first, and nothing unlocks without them. */
    @JvmStatic
    fun usePass(c: Ctx, count: Int, shownPrice: Int): Pass {
        val user: User? = c.chr().user
        val price = c.settings().passPrice()
        if (price != shownPrice) {
            return Pass(
                emptyList(),
                "The Winter Pass's price just changed to #r" + mp(price.toLong()) +
                    " Maple Points#k. Nothing was used: please try again.",
            )
        }
        val taken = longArrayOf(0)
        val done = act(c) { p ->
            if (count < 1 || view(p, c).passCount() < count) {
                return@act Decision.keep(Pass(emptyList(), "You do not have that many usable Winter Passes."))
            }
            val total = count.toLong() * price
            if (user == null || !user.takeMaplePoints(total)) {
                return@act Decision.keep(Pass(emptyList(), "You need #r" + mp(total) + " Maple Points#k."))
            }
            taken[0] = total
            val gifts = ArrayList<Int>()
            for (i in 0 until count) {
                val r = checkIn(p, c, true)
                if (r.gift() < 1) {
                    break
                }
                gifts.add(r.gift())
            }
            val refund = (count - gifts.size).toLong() * price
            user.returnMaplePoints(refund)
            taken[0] -= refund
            if (gifts.isEmpty()) {
                Decision.keep(Pass(gifts, "You have no missed dates to complete."))
            } else {
                Decision.write(Pass(gifts, null))
            }
        }
        if (done == null || !done.written() && taken[0] > 0) {
            if (taken[0] > 0 && user != null) {
                user.returnMaplePoints(taken[0])
            }
            if (done == null) {
                return Pass(emptyList(), NOT_SAVED)
            }
        }
        if (user != null) {
            c.chr().write(WvsContext.setMaplePoints(user.maplePoints))
        }
        val result = done!!.result()
        if (result.refusal() == null) {
            log.info(
                String.format(
                    "[Winter Countdown] %s (%d), account %d, used the Winter Pass %d time(s) for %,d Maple Points: %s",
                    c.chr().name, c.chr().id, c.accountId(), result.gifts().size, taken[0], result.gifts(),
                ),
            )
        }
        return result
    }

    /** @param days the gifts claimed; delivery what they give */
    private class Claim constructor(private val claimed: List<Int>, private val items: Delivery?) {
        fun days(): List<Int> = claimed

        fun delivery(): Delivery? = items
    }

    /** Countdown Gifts until the day before the D-day, Winter Gifts from the D-day to the end. */
    @JvmStatic
    fun claimGifts(c: Ctx, countdown: Boolean, days: List<Int>): String? {
        val s = c.schedule()
        if (if (countdown) !s.countdownOpen(c.now()) else c.now().isBefore(s.winterGiftsFrom()) ||
            !c.now().isBefore(s.endsBefore())
        ) {
            return if (countdown) {
                "The Countdown Gifts could be claimed until " + s.lastCountdownDay().format(MONTH_DAY) + "."
            } else if (!c.now().isBefore(s.endsBefore())) {
                "Winter Countdown has ended."
            } else {
                "The Winter Gifts can be claimed from " + s.dday().format(MONTH_DAY) + "."
            }
        }
        return claiming(c) { claimGiftsLocked(c, countdown, days) }
    }

    private fun claimGiftsLocked(c: Ctx, countdown: Boolean, days: List<Int>): String? {
        val worldRewards = rewardsOf(c)
        val done = act(c, Function { p ->
            val claim = ArrayList<Int>()
            val steps = ArrayList<List<RewardValue>>()
            for (d in days) {
                if (p.gift(countdown, d) == WinterProgress.CAN_CLAIM) {
                    claim.add(d)
                    steps.add(reward(worldRewards, if (countdown) d else DAYS + d))
                }
            }
            if (claim.isEmpty()) {
                return@Function if (days.size > 1) Decision.keep(Claim(emptyList(), null)) else Decision.keep<Claim?>(null)
            }
            val prepared = prepare(c, steps)
            if (prepared.refusal() != null) {
                c.chr().boxMessage(prepared.refusal()!!)
                return@Function Decision.keep<Claim?>(null)
            }
            claim.forEach { d -> p.setGift(countdown, d, WinterProgress.CLAIMED) }
            Decision.write(Claim(claim, prepared.delivery()))
        }, Function { claim -> claim.delivery() })
        if (done == null || done.result() == null) {
            return null
        }
        if (!done.written()) {
            return "There are no gifts to claim right now." // Claim All: the window keeps it enabled
        }
        log.info(
            "[Winter Countdown] {} ({}), account {}, claimed {} Gift(s) {}", c.chr().name,
            c.chr().id, c.accountId(), if (countdown) "Countdown" else "Winter", done.result()!!.days(),
        )
        deliver(c, done.result()!!.delivery()!!, (if (countdown) "Countdown" else "Winter") + " Gifts")
        return null
    }

    /** Fill: a Special Power fill, for every kills-per-fill enemies near your level this week. */
    @JvmStatic
    fun collect(c: Ctx): String? {
        val done = act(c) { p ->
            if (!view(p, c).collect()) {
                return@act Decision.keep(false)
            }
            p.fillsThisWeek++
            p.fillsTotal++
            if (p.fillsThisWeek < c.settings().fillsPerWeek()) {
                p.coupon3Count++
            } else {
                p.coupon4Count++
            }
            Decision.write(true)
        }
        return if (done == null || done.result()) null else "Special Power can't be filled right now."
    }

    /** The EXP coupons the fills earned, until the day before the D-day. */
    @JvmStatic
    fun claimCoupons(c: Ctx, threeX: Boolean): String? {
        if (!c.schedule().countdownOpen(c.now())) {
            return "The EXP Coupons could be claimed until " + c.schedule().lastCountdownDay().format(MONTH_DAY) + "."
        }
        return claiming(c) { claimCouponsLocked(c, threeX) }
    }

    private fun claimCouponsLocked(c: Ctx, threeX: Boolean): String? {
        val worldRewards = rewardsOf(c)
        val done = act(c, Function { p ->
            val count = if (threeX) p.coupon3Count else p.coupon4Count
            if (count < 1) {
                return@Function Decision.keep<Delivery?>(null)
            }
            val items = ArrayList<RewardValue>()
            val each = reward(worldRewards, if (threeX) REWARD_COUPON_3X else REWARD_COUPON_4X)
            for (r in each) {
                items.add(RewardValue(r.item(), r.count() * count, r.symbolLevel()))
            }
            val prepared = prepare(c, listOf(items))
            if (prepared.refusal() != null) {
                c.chr().boxMessage(prepared.refusal()!!)
                return@Function Decision.keep<Delivery?>(null)
            }
            if (threeX) {
                p.coupon3Count = 0
            } else {
                p.coupon4Count = 0
            }
            Decision.write(prepared.delivery())
        }, Function.identity())
        if (done != null && done.written() && done.result() != null) {
            deliver(c, done.result()!!, "EXP Coupons")
        }
        return null
    }

    /** A Special Gift for every full gauge, from four days before the D-day to the day before. */
    @JvmStatic
    fun claimSpecialGift(c: Ctx): String? {
        val s = c.schedule()
        if (c.now().isBefore(s.specialGiftsFrom()) || !s.countdownOpen(c.now())) {
            return "The Special Gifts can be claimed from " + s.specialGiftsFrom().format(MONTH_DAY) + " to " +
                s.lastCountdownDay().format(MONTH_DAY) + "."
        }
        return claiming(c) { claimSpecialGiftLocked(c) }
    }

    private fun claimSpecialGiftLocked(c: Ctx): String? {
        val worldRewards = rewardsOf(c)
        val done = act(c, Function { p ->
            if (view(p, c).specialCan() < 1) {
                return@Function Decision.keep<Delivery?>(null)
            }
            val prepared = prepare(c, listOf(reward(worldRewards, REWARD_SPECIAL_GIFT)))
            if (prepared.refusal() != null) {
                c.chr().boxMessage(prepared.refusal()!!)
                return@Function Decision.keep<Delivery?>(null)
            }
            p.specialGiftCount++
            Decision.write(prepared.delivery())
        }, Function.identity())
        if (done != null && done.written() && done.result() != null) {
            deliver(c, done.result()!!, "a Special Gift")
        }
        return null
    }

    // the hunting: kills are counted per account in memory and written in batches

    private class Kills {
        var week: Int = 0
        var pending: Int = 0
        var joined: Boolean = false
        var stored: Int = 0
    }

    private val KILLS = ConcurrentHashMap<Int, Kills>()

    private fun remember(c: Ctx, p: WinterProgress?) {
        val k = KILLS.computeIfAbsent(c.accountId()) { Kills() }
        synchronized(k) {
            k.joined = p != null
            if (p != null) {
                val weekNow = weekNumber(c.today())
                if (k.week != weekNow) {
                    k.week = weekNow
                    k.pending = 0
                }
                k.stored = if (p.missionWeek == weekNow) p.killsThisWeek else 0
            }
        }
    }

    private fun pendingKills(accountId: Int, today: LocalDate): Int {
        val k = KILLS[accountId] ?: return 0
        synchronized(k) {
            return if (k.week == weekNumber(today)) k.pending else 0
        }
    }

    private fun takeKills(accountId: Int, today: LocalDate): Int {
        val k = KILLS[accountId] ?: return 0
        synchronized(k) {
            val n = if (k.week == weekNumber(today)) k.pending else 0
            k.pending = 0
            return n
        }
    }

    private fun returnKills(accountId: Int, n: Int) {
        val k = KILLS[accountId]
        if (k != null && n > 0) {
            synchronized(k) {
                k.pending += n
            }
        }
    }

    /** Mob death: an enemy near the killer's level counts for its account's Special Mission this week. */
    @JvmStatic
    fun onMobKilled(chr: Char, mob: Mob) {
        val c = context(chr) ?: return
        if (mob.isBoss || mob.field == null || chr.field !== mob.field ||
            mob.field!!.info!!.isTown || !c.schedule().missionOpen(c.now()) ||
            Math.abs(mob.level - chr.level.toInt()) >= GameConstants.MOBS_NEAR_YOUR_LEVEL_RANGE
        ) {
            return
        }
        var k = KILLS[c.accountId()]
        if (k == null) {
            if (progress(c) == null) {
                return
            }
            k = KILLS[c.accountId()]
        }
        val tracked = k ?: return
        val weekNow = weekNumber(c.today())
        val decision = synchronized(tracked) {
            if (!tracked.joined) {
                return
            }
            if (tracked.week != weekNow) {
                tracked.week = weekNow
                tracked.pending = 0
                tracked.stored = 0
            }
            if (tracked.stored + tracked.pending >= c.settings().weeklyKills()) {
                return
            }
            tracked.pending++
            val count = tracked.stored + tracked.pending
            intArrayOf(count, if (tracked.pending >= FLUSH_KILLS || count % c.settings().killsPerFill() == 0) 1 else 0)
        }
        val count = decision[0]
        val flush = decision[1] == 1
        if (flush) {
            act(c) { Decision.keep<Void?>(null) }
        } else {
            hooks.display().kills(chr, count)
        }
    }

    // the dialogs

    /** scripts/npc/eventlist/winterCountdown.py: the join, the ? button, Participate and the Winter Pass. */
    @JvmStatic
    fun talk(sm: ScriptManagerImpl, chr: Char, button: Int) {
        val c = context(chr) ?: return
        sm.setSpeakerID(NPC)
        sm.flipSpeaker() // GMS: Cassandra on the right
        if (button == JOIN) {
            introduce(sm, chr)
            return
        }
        if (button == BUTTON_PARTICIPATE) {
            val said = participate(c)
            if (said != null) {
                sm.sendSayOkay(said)
            }
            missionMenu(sm, chr, false)
            return
        }
        if (button == BUTTON_PASS) {
            winterPass(sm, chr)
            return
        }
        if (!missionMenu(sm, chr, true)) {
            help(sm, c)
        }
    }

    private fun help(sm: ScriptManagerImpl, c: Ctx) {
        val s = c.schedule()
        val worldRewards = rewardsOf(c)
        val lastCountdownDay = s.lastCountdownDay().format(MONTH_DAY)
        val dday = s.dday().format(MONTH_DAY)
        val end = s.end().format(MONTH_DAY)
        sm.sendNext(
            "#e#b<Winter Countdown>#k#n\r\n\r\n" +
                "Winter is almost here! Count down with me until the #bWinter Update#k.\r\n\r\n" +
                "#eCountdown#n\r\nSimply log in each day and click #bParticipate#k, up to #b$DAYS days#k.\r\n" +
                "Every day unlocks a #bCountdown Gift#k (claim it by #r$lastCountdownDay#k)\r\nand a " +
                "#bWinter Gift#k (claim it from #r$dday to $end#k).",
        )
        sm.sendSay(
            "#eWinter Pass#n\r\nMissed a day? Use #b" + mp(c.settings().passPrice().toLong()) +
                " Maple Points#k to complete the countdown\r\nfor a date you weren't able to complete.\r\n" +
                "From #r$dday#k, every date is a #bWinter Gift#k: $dday is Gift 1, " +
                s.dday().plusDays(1).format(MONTH_DAY) + " Gift 2...\r\n" +
                "Participate for today's, the Winter Pass for the dates you missed.\r\n\r\n" +
                "#eSpecial Mission#n (until #r" + s.lastMissionDay().format(MONTH_DAY) + "#k)\r\nFill #bSpecial " +
                "Power#k every time your account defeats #b" + mp(c.settings().killsPerFill().toLong()) +
                " enemies near your level#k,\r\nup to " + c.settings().fillsPerWeek() + " times a week. Each " +
                "fill gives a\r\n" + icon(worldRewards, REWARD_COUPON_3X) + " #b3x EXP Coupon#k, the week's last one a " +
                icon(worldRewards, REWARD_COUPON_4X) + " #b4x EXP Coupon#k.",
        )
        sm.sendSayOkay(
            "#eSpecial Gift#n\r\nEvery time #bSpecial Power#k reaches #b100%#k, you can claim an\r\n" +
                "additional #bSpecial Gift#k, from #r" + s.specialGiftsFrom().format(MONTH_DAY) + " to " +
                lastCountdownDay + "#k.\r\n\r\nThe Special Gifts and EXP Coupons can be claimed until #r" +
                lastCountdownDay + " 23:59#k.\r\n\r\nYour gifts and the Special Mission belong to your account: " +
                "every character of it shares them.",
        )
    }

    /**
     * When the world's dates aren't the window's own, the window hides its Special Mission buttons: Cassandra offers
     * what they would, with the same rules; with help, her explanation is one of the choices. @return whether she
     * offered something
     */
    @JvmStatic
    fun missionMenu(sm: ScriptManagerImpl, chr: Char, withHelp: Boolean): Boolean {
        val c = context(chr) ?: return false
        if (!c.schedule().differsFromClient()) {
            return false
        }
        val p = progress(c) ?: return false
        val s = c.schedule()
        val v = view(p, c)
        val claims = s.countdownOpen(c.now())
        val special = claims && !c.now().isBefore(s.specialGiftsFrom()) && v.specialCan() > 0
        val menu = StringBuilder(
            "#e#b<Special Mission>#k#n\r\nThis week: #b" + mp(v.weekKills().toLong()) + "#k / " +
                mp(c.settings().weeklyKills().toLong()) + " enemies, #b" + v.weekFills() + "#k / " +
                c.settings().fillsPerWeek() + " fills. Special Power: #b" + v.gauge() + "%#k\r\n",
        )
        var offered = 0
        if (v.collect()) {
            menu.append("\r\n#L$MISSION_FILL##bFill Special Power#k#l")
            offered++
        }
        if (claims && p.coupon3Count > 0) {
            menu.append("\r\n#L$MISSION_COUPONS_3X##bClaim ").append(p.coupon3Count).append(" 3x EXP Coupon(s)#k#l")
            offered++
        }
        if (claims && p.coupon4Count > 0) {
            menu.append("\r\n#L$MISSION_COUPONS_4X##bClaim ").append(p.coupon4Count).append(" 4x EXP Coupon(s)#k#l")
            offered++
        }
        if (special) {
            menu.append("\r\n#L$MISSION_SPECIAL_GIFT##bClaim a Special Gift#k#l")
            offered++
        }
        if (offered == 0) {
            return false
        }
        if (withHelp) {
            menu.append("\r\n#L$MISSION_HELP##bHear about Winter Countdown#k#l")
        }
        menu.append("\r\n#L0#Not now#l")
        val sel = sm.sendNext(menu.toString())
        val now = context(chr) // the dialog waited: the event, its phase and the rules are read again
        if (now == null) {
            return true
        }
        val said = when (sel) {
            MISSION_FILL -> collect(now)
            MISSION_COUPONS_3X -> claimCoupons(now, true)
            MISSION_COUPONS_4X -> claimCoupons(now, false)
            MISSION_SPECIAL_GIFT -> claimSpecialGift(now)
            MISSION_HELP -> {
                help(sm, now)
                null
            }
            else -> null
        }
        if (said != null && said.isNotEmpty()) {
            sm.sendSayOkay(said)
        }
        return true
    }

    /** GMS's start of the event (quest 102601), then the window. */
    private fun introduce(sm: ScriptManagerImpl, chr: Char) {
        sm.sendNext(
            "You're feeling it too, right? The chill of the approaching winter! Haha, I'm looking forward to " +
                "cooling down!",
        )
        sm.sendSay(
            "Since we're so excited for winter, why don't we do a #bwinter countdown#k? Each day you check-in " +
                "for the #bcountdown#k, you'll get a special gift designed to make your winter even better!",
        )
        if (!sm.sendAskYesNo(
                "So, what do you think? It's an awesome idea, am I right? In fact, why don't we start the " +
                    "#bWinter Countdown#k right now?!",
            )
        ) {
            sm.sendSayOkay("Aww... Come find me if you change your mind! Winter won't wait, you know!")
            return
        }
        var c = context(chr) ?: return
        sm.sendNext(
            "Alright! Then let's GOOOOOO--oh, wait, what was I thinking?! I haven't explained how to " +
                "participate yet!",
        )
        sm.sendSay(
            "It's simple! Just log in each day and click #bParticipate#k in the #bWinter Countdown#k window. " +
                "Every check-in unlocks a #bCountdown Gift#k you can claim right away, and a #bWinter Gift#k you can " +
                "claim once winter arrives on #r" + c.schedule().dday().format(MONTH_DAY) + "#k!",
        )
        sm.sendSay(
            "Missed a day? Use the #bWinter Pass#k to complete the countdown for a date you weren't able to " +
                "complete. And don't forget the #bSpecial Mission#k! Now, let's count down to winter together!",
        )
        c = context(chr) ?: return
        val p = join(c)
        if (p != null) {
            hooks.display().show(chr, p, c)
            chr.write(FieldPacket.openUI(WINDOW))
        }
    }

    /** @return the account's row, added now unless it had one; null when it couldn't be saved */
    @JvmStatic
    fun join(c: Ctx): WinterProgress? {
        try {
            val p = hooks.accounts().join(c.accountId(), c.schedule().stamp(), System.currentTimeMillis())
            remember(c, p)
            if (p != null && p.scheduleStamp != c.schedule().stamp()) {
                val fresh = act(c) { Decision.keep<Void?>(null) } // a row of another run starts over first
                return if (fresh == null) null else fresh.progress()
            }
            return p
        } catch (e: SQLException) {
            log.error("[Winter Countdown] couldn't add account " + c.accountId(), e)
            c.chr().chatMessage(NOT_SAVED)
            return null
        }
    }

    private fun winterPass(sm: ScriptManagerImpl, chr: Char) {
        var c = context(chr)
        val p = if (c == null) null else progress(c)
        if (p == null || c == null) {
            return
        }
        val uses = view(p, c).passCount()
        val price = c.settings().passPrice()
        if (uses < 1) {
            sm.sendSayOkay("You do not have a usable #bWinter Pass#k.")
            return
        }
        val points = if (chr.user == null) 0 else chr.user!!.maplePoints
        if (points < price) {
            sm.sendSayOkay(
                "You need #r" + mp(price.toLong()) + " Maple Points#k to complete a missed countdown.\r\n" +
                    "You have #b" + mp(points.toLong()) + "#k.",
            )
            return
        }
        val affordable = if (price == 0) uses else Math.min(uses, points / price)
        val count = sm.sendAskNumber(
            "How many times do you want to use the #bWinter Pass#k?\r\n\r\n" +
                "Winter Pass uses: #b$uses#k\r\n" +
                "Cost: #r" + mp(price.toLong()) + " Maple Points#k each\r\n" +
                "Your Maple Points: #b" + mp(points.toLong()) + "#k (enough for #b$affordable#k)",
            affordable, 1, uses,
        )
        if (count < 1 || count > uses) {
            return
        }
        val total = count.toLong() * price
        if (total > points) {
            sm.sendSayOkay(
                "You need #r" + mp(total) + " Maple Points#k for $count uses.\r\n" +
                    "You have #b" + mp(points.toLong()) + "#k, enough for #b$affordable#k.",
            )
            return
        }
        val text = StringBuilder(
            "Do you want to use the #bWinter Pass#k #b$count#k time(s) for #r" + mp(total) +
                " Maple Points#k?\r\n\r\nIt completes:\r\n",
        )
        for (o in passTargets(p, c, count)) {
            text.append(o).append("\r\n")
        }
        text.append("\r\nYour Maple Points: #b").append(mp(points.toLong())).append("#k -> #b")
            .append(mp(points - total)).append("#k")
        if (!sm.sendAskYesNo(text.toString())) {
            return
        }
        c = context(chr) ?: return
        val pass = usePass(c, count, price)
        if (pass.refusal() != null) {
            sm.sendSayOkay(pass.refusal()!!)
            return
        }
        val list = pass.gifts().stream().map { it.toString() }.collect(Collectors.joining(", "))
        sm.sendSayOkay(
            if (c.phase() == Phase.WINTER_GIFTS) {
                "Countdown complete! #bWinter Gift $list#k " + (if (pass.gifts().size == 1) "is" else "are") +
                    " ready to claim."
            } else {
                "Countdown complete! The gifts of day #b$list#k are ready."
            },
        )
    }

    /** @return what each of the next uses of the Winter Pass completes, for its confirmation */
    private fun passTargets(p: WinterProgress, c: Ctx, count: Int): List<String> {
        val out = ArrayList<String>()
        if (c.phase() == Phase.WINTER_GIFTS) {
            for (slot in missedSlots(p, c.schedule().giftDay(c.today()))) {
                if (out.size == count) {
                    break
                }
                out.add(
                    "#bWinter Gift $slot#k (" + c.schedule().dday().plusDays((slot - 1).toLong()).format(MONTH_DAY) +
                        ")",
                )
            }
        } else {
            for (i in 1..count) {
                val day = p.daysCounted + i
                out.add("#bCountdown day $day#k (Countdown Gift and Winter Gift $day)")
            }
        }
        return out
    }

    private fun mp(points: Long): String = String.format(Locale.ROOT, "%,d", points)

    // GM tools (!events): they act on the target's account, whether the event runs or not

    private val RECORDS = intArrayOf(QUEST, COUNTDOWN, GIFTS, SPECIAL, HUNT)

    /** The account starts over: no row, and the character's records are cleared. */
    @JvmStatic
    fun restart(chr: Char) {
        try {
            hooks.accounts().delete(chr.account!!.id)
        } catch (e: SQLException) {
            log.error("[Winter Countdown] couldn't restart account " + chr.account!!.id, e)
            return
        }
        KILLS.remove(chr.account!!.id)
        clearRecords(chr)
    }

    private fun clearRecords(chr: Char) {
        val qm = chr.questManager
        synchronized(qm) {
            for (id in RECORDS) {
                val q = qm.getQuestById(id) ?: continue
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(id, "")))
                if (id == QUEST) {
                    q.setStatus(QuestStatus.NotStarted)
                    chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)))
                }
                qm.removeQuest(id)
            }
        }
    }

    /** A restart for everyone (EventResets): an online character's account that joined before it starts over. */
    @JvmStatic
    fun checkReset(chr: Char) {
        val c = gmContext(chr)
        if (c != null) {
            progress(c)
        }
    }

    // rewards

    /** Tests only: these rewards for every world, instead of the database's. */
    @Volatile
    private var testRewards: Map<Int, List<RewardValue>>? = null

    /** @return the rewards of every slot in the character's world; none when they can't be read, so claims refuse */
    private fun rewardsOf(c: Ctx): Map<Int, List<RewardValue>> {
        val replacement = testRewards
        if (replacement != null) {
            return replacement
        }
        val res = HashMap<Int, List<RewardValue>>()
        try {
            rewards(c.chr().account!!.worldId).forEach { (slot, value) -> res[slot] = listOf(value) }
        } catch (e: SQLException) {
            log.error(
                "[Winter Countdown] the rewards of world " + c.chr().account!!.worldId + " couldn't be read",
                e,
            )
        }
        return res
    }

    private fun reward(rewards: Map<Int, List<RewardValue>>, slot: Int): List<RewardValue> =
        rewards.getOrDefault(slot, emptyList())

    private fun icon(rewards: Map<Int, List<RewardValue>>, slot: Int): String {
        val items = reward(rewards, slot)
        return if (items.isEmpty()) "" else "#i" + items[0].item() + "#"
    }

    /** @return the reward of every slot 1-33 in the world: the client's, each changed slot with the world's value */
    @JvmStatic
    @Throws(SQLException::class)
    fun rewards(worldId: Int): Map<Int, RewardValue> = hooks.accounts().rewards(worldId)

    /** @return what the launcher calls the slot */
    @JvmStatic
    fun slotName(slot: Int): String = when (slot) {
        REWARD_COUPON_3X -> "Special Power fill (each)"
        REWARD_COUPON_4X -> "The week's last fill (each)"
        REWARD_SPECIAL_GIFT -> "Special Gift"
        else -> if (slot <= DAYS) "Countdown Gift $slot" else "Winter Gift " + (slot - DAYS)
    }

    /** Tests only: these rewards instead of the database's. */
    @JvmStatic
    @JvmStatic
    @Synchronized
    fun useRewards(replacement: Map<Int, List<RewardValue>>?) {
        testRewards = replacement
    }

    // the character's records, written from the account's progress

    /** A record the window reads (not a quest in the quest log). */
    private fun record(chr: Char, id: Int): Quest {
        val qm = chr.questManager
        var q = qm.getQuestById(id)
        if (q == null) {
            q = QuestData.createQuestFromId(id)
            q.setStatus(QuestStatus.NotStarted)
            qm.addCustomQuest(q)
        }
        q.convertQRValueToProperties() // a saved or edited record: its keys first, so a change keeps the others
        return q
    }

    /**
     * Rewrites every record from the progress and sends them. Writers hold the character's quest manager, and each
     * write is the whole state, so the last one leaves the records consistent.
     */
    @JvmStatic
    fun writeRecords(chr: Char, p: WinterProgress, c: Ctx) {
        val v = view(p, c)
        val qm = chr.questManager
        synchronized(qm) {
            var quest = qm.getQuestById(QUEST)
            if (quest == null) {
                quest = QuestData.createQuestFromId(QUEST)
                quest.setStatus(QuestStatus.Started)
                qm.addQuest(quest)
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)))
            } else if (quest.getStatus() != QuestStatus.Started) {
                quest.setStatus(QuestStatus.Started)
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)))
            }
            quest.convertQRValueToProperties()
            quest.setProperty("g", v.gauge().toString())
            val cd = record(chr, COUNTDOWN)
            val gifts = record(chr, GIFTS)
            for (q in listOf(cd, gifts)) { // the window reads these from both records
                q.setProperty("day", v.day().toString())
                q.setProperty("finish", if (v.doneToday()) "1" else "0")
                q.setProperty("passCount", v.passCount().toString())
            }
            cd.setProperty("date", if (p.lastCheckIn == 0) "" else p.lastCheckIn.toString())
            cd.setProperty("dDayCnt", v.dDay().toString())
            for (i in 1..DAYS) {
                gifts.setProperty("a$i", p.gift(true, i).toString())
                gifts.setProperty("b$i", p.gift(false, i).toString())
            }
            gifts.setProperty("start", if (v.winterGiftsOpen()) "2" else "1")
            gifts.setProperty("specialSet", if (v.specialSet()) "1" else "0")
            val hunt = record(chr, HUNT)
            hunt.setProperty("m0", v.weekKills().toString())
            val sp = record(chr, SPECIAL)
            sp.setProperty("week", p.missionWeek.toString())
            sp.setProperty("power", v.weekFills().toString())
            sp.setProperty("allPower", p.fillsTotal.toString())
            sp.setProperty("c3", p.coupon3Count.toString())
            sp.setProperty("c4", p.coupon4Count.toString())
            sp.setProperty("special", p.specialGiftCount.toString())
            sp.setProperty("specialCan", v.specialCan().toString())
            sp.setProperty("collect", if (v.collect()) "1" else "0")
            for (q in listOf(cd, gifts, sp, hunt, quest)) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)))
            }
        }
    }
}
