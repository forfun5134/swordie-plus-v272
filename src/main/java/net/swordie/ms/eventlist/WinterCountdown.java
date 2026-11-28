package net.swordie.ms.eventlist;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.HeroicItemReward;
import net.swordie.ms.client.character.MenuModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.eventlist.WinterAccounts.Decision;
import net.swordie.ms.eventlist.WinterAccounts.Done;
import net.swordie.ms.eventlist.WinterSchedule.Phase;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The GMS Winter Countdown: window 1695 (UI.wz UIWindowEvent4.img/2511WinterCountDown), Cassandra, quest 102601. Each
 * world has its own switch, dates and numbers (its settings); progress belongs to the account, in its row
 * (WinterCountdownStore), and the acting character's quest records are written from it for the window. Days are the
 * server's own dates. The rewards are per world (WinterRewardStore): the client's own
 * unless the world's admin changed a slot.
 */
public final class WinterCountdown {
    private static final Logger log = LogManager.getLogger(WinterCountdown.class);

    public static final int WINDOW = 1695;
    public static final int NPC = 9010010; // Cassandra
    static final String SCRIPT = "eventlist/winterCountdown", TITLE = "Winter Countdown";
    public static final int MIN_LEVEL = 101;
    static final int QUEST = 102601, COUNTDOWN = 600180, GIFTS = 600181, HUNT = 600182, SPECIAL = 600183;
    public static final int DAYS = WinterProgress.GIFTS, MAX_FILLS = 15, FILLS_PER_GIFT = 5;
    /** kills an account counts in memory before they are written to its row */
    static final int FLUSH_KILLS = 100;
    /** a symbol a gift makes starts with this much experience */
    private static final int SYMBOL_START_EXP = 1;

    /** the script's start for a character that doesn't take part yet (not a button) */
    static final int JOIN = 0;
    // the window's button ids (UI.wz "id")
    static final int BUTTON_HELP = 1001;
    static final int BUTTON_PARTICIPATE = 2022;
    static final int BUTTON_PASS = 2023;
    static final int BUTTON_COUNTDOWN_GIFT = 2024;
    static final int BUTTON_COUNTDOWN_ALL = 2100;
    static final int BUTTON_WINTER_GIFT = 2044;
    static final int BUTTON_WINTER_ALL = 2101;
    static final int BUTTON_COLLECT = 1100;
    static final int BUTTON_COUPON_3X = 4055;
    static final int BUTTON_COUPON_4X = 4056;
    static final int BUTTON_SPECIAL_GIFT = 2099;
    /** the Special Power gauge is a percent */
    static final int GAUGE_FULL = 100;
    // the choices of Cassandra's Special Mission menu
    private static final int MISSION_FILL = 1, MISSION_COUPONS_3X = 2, MISSION_COUPONS_4X = 3, MISSION_SPECIAL_GIFT = 4,
            MISSION_HELP = 5;

    // reward slots: 1-15 Countdown Gifts, 16-30 Winter Gifts (the window's item slots), then these
    static final int REWARD_COUPON_3X = 31, REWARD_COUPON_4X = 32, REWARD_SPECIAL_GIFT = 33;

    static final String NO_REWARD = "This gift's rewards couldn't be found, so nothing was claimed. Please tell a GM.";
    static final String NO_ROOM = "Please make room in your inventory for all of this gift's items first.";
    static final String LAST_GIFT = "\r\nYou completed every date, so #bWinter Gift " + DAYS + "#k is yours too!";
    static final String NOT_SAVED = "Winter Countdown couldn't be saved just now. Nothing changed: please try again.";

    /** the Event List's entry for this window (event-list-272.tsv, category 3) */
    static final int ENTRY_CATEGORY = 3, ENTRY_ID = 7;
    private static final DateTimeFormatter ENTRY_DATE = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ROOT);
    private static final String ENTRY_DAY_START = "0000", ENTRY_DAY_END = "2359";
    private static final LocalTime LAST_MINUTE_OF_DAY = LocalTime.of(23, 59);
    private static final DateTimeFormatter UNTIL = DateTimeFormatter.ofPattern("MM/dd/yyyy (EEE) hh:mm a", Locale.US);

    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("M/d", Locale.ROOT);

    /** A claim's items made ready: written in the claim's own transaction, shown to the character after the commit. */
    interface Delivery {
        void write(Connection con) throws SQLException;

        void publish();
    }

    /** Makes a claim's items, every one of them at once. */
    interface Giver {
        /** @return the items ready to write, or null when they don't all fit */
        Delivery prepare(Char chr, List<RewardValue> items);
    }

    /** Writes the acting character's quest records from its account's progress. */
    interface Display {
        void show(Char chr, WinterProgress progress, Ctx ctx);

        /** Between writes: the week's kill count alone. */
        void kills(Char chr, int kills);
    }


    static final Display QUEST_RECORDS = new Display() {
        @Override
        public void show(Char chr, WinterProgress progress, Ctx ctx) {
            writeRecords(chr, progress, ctx);
        }

        @Override
        public void kills(Char chr, int kills) {
            QuestManager qm = chr.getQuestManager();
            synchronized (qm) {
                Quest hunt = record(chr, HUNT);
                hunt.setProperty("m0", String.valueOf(kills));
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(hunt)));
            }
        }
    };

    record Hooks(Clock clock, WinterAccounts accounts, Giver giver, Display display) {
    }

    /** the reset clock's wall time: the event's days turn with the server's resets, in the client's clock zone */
    static final Clock RESET_ZONE = new Clock() {
        @Override
        public ZoneId getZone() {
            return ResetClock.zone();
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.system(zone);
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(ResetClock.millis());
        }
    };

    static final Hooks SERVER = new Hooks(RESET_ZONE,
            new WinterAccounts(HikariCPDataSource::getConnection),
            WinterCountdown::itemDelivery, QUEST_RECORDS);

    /** The server's items: new item rows the claim's transaction writes, as the burning-event claims do. */
    static Delivery itemDelivery(Char chr, List<RewardValue> items) {
        List<HeroicItemReward.Grant> grants = new ArrayList<>();
        for (RewardValue item : items) {
            grants.add(item.symbolLevel() > 0
                    ? new HeroicItemReward.Grant(item.item(), 1, 0, 0,
                    symbolAt(item.item(), item.symbolLevel(), chr.getJob()))
                    : new HeroicItemReward.Grant(item.item(), item.count(), 0));
        }
        List<HeroicItemReward> plans = HeroicItemReward.prepareGrants(chr, grants, CharacterMutation.guards(chr));
        if (plans == null) {
            return null;
        }
        return new Delivery() {
            @Override
            public void write(Connection con) throws SQLException {
                for (HeroicItemReward plan : plans) {
                    plan.write(con);
                }
            }

            @Override
            public void publish() {
                plans.forEach(HeroicItemReward::publish);
                for (RewardValue item : items) {
                    HeroicItemReward.receipt(chr, item.item(), item.symbolLevel() > 0 ? 1 : item.count());
                }
            }
        };
    }

    /** @return what makes a new symbol of that level, as a gift gives it */
    static Consumer<Item> symbolAt(int itemId, int level, short job) {
        if (!ItemConstants.isSymbol(itemId) || level > ItemConstants.getMaxSymbolLevel(itemId)) {
            throw new IllegalArgumentException(itemId + " can't be a level " + level + " symbol");
        }
        return item -> {
            if (!(item instanceof Equip symbol)) {
                throw new IllegalStateException(itemId + " is no symbol equip");
            }
            symbol.initSymbolStats(level, SYMBOL_START_EXP, job);
        };
    }

    // static like the API the scripts and handlers call; an instance seam would make the class a singleton
    private static volatile Hooks hooks = SERVER;

    /** Tests only: another clock, database, giver or display. */
    static void use(Hooks replacement) {
        hooks = replacement == null ? SERVER : replacement;
        KILLS.clear();
    }

    /** A world's settings for the event. @param schedule null when its dates are out of order */
    record Settings(boolean on, WinterSchedule schedule, int passPrice, int killsPerFill, int fillsPerWeek) {
        static Settings of(FeatureValues v) {
            return new Settings(v.on(Feature.WINTER_COUNTDOWN), WinterSchedule.of(v), v.getInt(Feature.WINTER_PASS_PRICE),
                    v.getInt(Feature.WINTER_KILLS_PER_FILL), v.getInt(Feature.WINTER_FILLS_PER_WEEK));
        }

        int weeklyKills() {
            return fillsPerWeek * killsPerFill;
        }
    }

    /** @return the character's world's own settings, or null when they can't be read (never a stand-in) */
    static Settings settingsOf(Char chr) {
        FeatureValues own = ServerFeatures.ownWorldValues(chr);
        return own == null ? null : Settings.of(own);
    }

    /** One action's character, world settings and moment; only ever made with the world's own valid schedule. */
    record Ctx(Char chr, Settings settings, LocalDateTime now) {
        Ctx {
            if (settings == null || settings.schedule() == null) {
                throw new IllegalArgumentException("Winter Countdown acts only on a world's own dates");
            }
        }

        WinterSchedule schedule() {
            return settings.schedule();
        }

        LocalDate today() {
            return now.toLocalDate();
        }

        Phase phase() {
            return schedule().phase(now);
        }

        int accountId() {
            return chr.getAccount().getId();
        }
    }

    private WinterCountdown() {}

    static LocalDateTime now() {
        return LocalDateTime.now(hooks.clock());
    }

    // the switch

    /** @return whether the character can use the event now: see {@link #context} */
    public static boolean running(Char chr) {
        return context(chr) != null;
    }

    /**
     * @return the action's context when the event runs for the character: its Event List entry is enabled, its world
     * has it on and is inside its dates, and the character has the level; otherwise null
     */
    static Ctx context(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return null;
        }
        EventList.Entry entry = entry();
        if (entry == null || chr.getLevel() < minLevel(entry)) {
            return null;
        }
        Settings settings = settingsOf(chr);
        LocalDateTime now = now();
        if (settings == null || !settings.on() || settings.schedule() == null || !settings.schedule().inside(now)) {
            return null;
        }
        return new Ctx(chr, settings, now);
    }

    /**
     * @return the GM tools' context: the target's world settings, whether the event runs or not; null when the world's
     * own dates can't be read, so nothing is stamped, started over or joined from a stand-in
     */
    static Ctx gmContext(Char target) {
        Settings settings = target == null || target.getAccount() == null ? null : settingsOf(target);
        return settings == null || settings.schedule() == null ? null : new Ctx(target, settings, now());
    }

    /** @return the Event List entry that opens this window, or null; its dates aren't read */
    static EventList.Entry entry() {
        return EventList.find(ENTRY_CATEGORY, ENTRY_ID);
    }

    /** @return the level the event takes: the event's own floor, or the entry's when that is higher */
    public static int minLevel(EventList.Entry entry) {
        return Math.max(MIN_LEVEL, entry == null ? 0 : entry.minLevel());
    }

    /** @return the floor of the entry, the event's own floor without one */
    public static int minLevel() {
        return minLevel(entry());
    }

    /** @return the Event List entry as the character's world runs it (its dates), or null when it isn't listed there */
    public static EventList.Entry listEntry(Char chr) {
        EventList.Entry e = entry();
        if (e == null || chr == null || chr.getAccount() == null) {
            return null;
        }
        Settings s = settingsOf(chr);
        if (s == null || !s.on() || s.schedule() == null || !s.schedule().inside(now())) {
            return null;
        }
        LocalDate start = s.schedule().start();
        LocalDate end = s.schedule().end();
        String from = start.format(ENTRY_DATE) + ENTRY_DAY_START;
        return new EventList.Entry(e.category(), e.id(), e.title(), e.description(), e.eligibility(),
                "Until " + end.atTime(LAST_MINUTE_OF_DAY).format(UNTIL), from, end.format(ENTRY_DATE) + ENTRY_DAY_END,
                from, e.season(), e.action(), e.openAction(), e.coverFlags(), e.ui(), e.icon(), e.background(), e.tag(),
                minLevel(e), e.jobs(), e.ranks(), e.worlds(), e.shownIf(), e.states(), e.alertIf(), e.rewards(),
                e.endFlags(), e.stateMode(), e.click());
    }

    /** @return the event's state in the character's world: ON running, SET before its dates, ENDED, or OFF */
    public static String state(Char chr) {
        if (listEntry(chr) != null) {
            return "ON";
        }
        Settings s = settingsOf(chr);
        if (entry() == null || s == null || !s.on() || s.schedule() == null) {
            return "OFF";
        }
        return s.schedule().phase(now()) == Phase.ENDED ? "ENDED" : "SET";
    }

    // the window

    /** The event's Participate (event list): the records for today, then the window. */
    public static void open(Char chr) {
        Ctx c = context(chr);
        if (c == null) {
            return;
        }
        WinterProgress p = progress(c);
        if (p == null) {
            if (!MenuModule.isBusy(chr)) {
                chr.getScriptManager().startScript(NPC, SCRIPT, ScriptType.Npc, Map.of("winterButton", JOIN));
            }
            return;
        }
        hooks.display().show(chr, p, c);
        chr.write(FieldPacket.openUI(WINDOW));
    }

    /** At channel entry: the window's records from the account's progress. */
    public static void onEnter(Char chr) {
        Ctx c = context(chr);
        if (c == null) {
            return;
        }
        WinterProgress p = progress(c);
        if (p != null) {
            hooks.display().show(chr, p, c);
        }
    }

    /** At logout: the kills counted in memory go to the account's row. */
    public static void onLogout(Char chr) {
        flushKills(chr);
        if (chr != null && chr.getAccount() != null) {
            KILLS.remove(chr.getAccount().getId());
        }
    }

    /** Writes the kills the account counted in memory (logout, the channel's shutdown save); none, nothing is read. */
    public static void flushKills(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return;
        }
        Kills k = KILLS.get(chr.getAccount().getId());
        if (k == null) {
            return;
        }
        synchronized (k) {
            if (!k.joined || k.pending == 0) {
                return;
            }
        }
        Ctx c = gmContext(chr);
        if (c == null) {
            log.warn("[Winter Countdown] account {}: its world's dates can't be read, so its pending kills aren't "
                    + "written", chr.getAccount().getId());
            return;
        }
        act(c, p -> Decision.keep(null));
    }

    /** @return the account's progress after a restart for everyone was applied, or null when it doesn't take part */
    private static WinterProgress progress(Ctx c) {
        try {
            WinterProgress p = hooks.accounts().load(c.accountId());
            long reset = EventResets.of(TITLE);
            if (p != null && reset > 0 && p.joinedAtMs < reset) {
                hooks.accounts().delete(c.accountId());
                clearRecords(c.chr());
                p = null;
            }
            remember(c, p);
            if (p != null && p.scheduleStamp != c.schedule().stamp()) {
                Done<Object> fresh = act(c, q -> Decision.keep(null)); // starts over under the row's lock
                return fresh == null ? null : fresh.progress();
            }
            return p;
        } catch (SQLException e) {
            log.error("[Winter Countdown] couldn't read account " + c.accountId(), e);
            c.chr().chatMessage(NOT_SAVED);
            return null;
        }
    }

    /**
     * A button of a window (UI_BUTTON_REQUEST); only window 1695's are Winter Countdown's.
     * @return whether the window is this event's, so no other window's handler sees the button
     */
    public static boolean onButton(Char chr, int ui, int button) {
        if (ui != WINDOW) {
            return false;
        }
        press(chr, button);
        return true;
    }

    private static void press(Char chr, int button) {
        Ctx c = context(chr);
        if (c == null) {
            return;
        }
        if (button == BUTTON_HELP || button == BUTTON_PASS || button == BUTTON_PARTICIPATE) {
            if (!MenuModule.isBusy(chr)) {
                chr.getScriptManager().startScript(NPC, SCRIPT, ScriptType.Npc, Map.of("winterButton", button));
            }
            return;
        }
        String message;
        if (button >= BUTTON_COUNTDOWN_GIFT && button < BUTTON_COUNTDOWN_GIFT + DAYS) {
            message = claimGifts(c, true, List.of(button - BUTTON_COUNTDOWN_GIFT + 1));
        } else if (button == BUTTON_COUNTDOWN_ALL) {
            message = claimGifts(c, true, allDays());
        } else if (button >= BUTTON_WINTER_GIFT && button < BUTTON_WINTER_GIFT + DAYS) {
            message = claimGifts(c, false, List.of(button - BUTTON_WINTER_GIFT + 1));
        } else if (button == BUTTON_WINTER_ALL) {
            message = claimGifts(c, false, allDays());
        } else if (button == BUTTON_COLLECT) {
            message = collect(c);
        } else if (button == BUTTON_COUPON_3X || button == BUTTON_COUPON_4X) {
            message = claimCoupons(c, button == BUTTON_COUPON_3X);
        } else if (button == BUTTON_SPECIAL_GIFT) {
            message = claimSpecialGift(c);
        } else {
            return; // the window's own buttons (close, tooltips, locked slots)
        }
        if (message != null && !message.isEmpty()) {
            chr.boxMessage(message);
        }
    }

    private static List<Integer> allDays() {
        List<Integer> days = new ArrayList<>();
        for (int i = 1; i <= DAYS; i++) {
            days.add(i);
        }
        return days;
    }

    // the rules, on the account's progress

    /** What the window shows besides the row's own values. */
    record View(int day, boolean doneToday, int passCount, long dDay, boolean winterGiftsOpen, boolean specialSet,
                int gauge, int specialCan, boolean collect, int weekKills, int weekFills) {
    }

    static int week(LocalDate today) {
        return WinterSchedule.number(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.THURSDAY)));
    }

    /** A new week (Thursday): the week's kills and fills start over. */
    static void rollWeek(WinterProgress p, LocalDate today) {
        int week = week(today);
        if (p.missionWeek != week) {
            p.missionWeek = week;
            p.weekKills = 0;
            p.weekFills = 0;
        }
    }

    static View view(WinterProgress p, Ctx c) {
        WinterSchedule s = c.schedule();
        LocalDate today = c.today();
        boolean thisWeek = p.missionWeek == week(today);
        int kills = (thisWeek ? p.weekKills : 0) + pendingKills(p.accountId, today);
        int fills = thisWeek ? p.weekFills : 0;
        int day;
        boolean doneToday;
        int passCount;
        Phase phase = c.phase();
        if (phase == Phase.WINTER_GIFTS || phase == Phase.ENDED) {
            int slot = s.giftDay(today);
            day = p.unlockedWinterGifts();
            doneToday = p.gift(false, slot) >= WinterProgress.CAN_CLAIM;
            passCount = phase == Phase.ENDED ? 0 : missedSlots(p, slot).size();
        } else {
            day = p.countdownDays;
            doneToday = p.lastCheckIn == WinterSchedule.number(today);
            passCount = missedDays(p, c, doneToday);
        }
        int all = p.totalFills;
        int gauge = all == 0 ? 0 : all % FILLS_PER_GIFT == 0 ? GAUGE_FULL
                : all % FILLS_PER_GIFT * (GAUGE_FULL / FILLS_PER_GIFT);
        boolean collect = fills < c.settings().fillsPerWeek() && all < MAX_FILLS
                && kills >= (fills + 1) * c.settings().killsPerFill() && s.missionOpen(c.now());
        return new View(day, doneToday, passCount, s.daysToDday(today), !c.now().isBefore(s.winterGiftsFrom()),
                !c.now().isBefore(s.specialGiftsFrom()), gauge, Math.max(0, all / FILLS_PER_GIFT - p.specialGifts),
                collect, kills, fills);
    }

    /** @return the calendar's earlier Winter Gifts (before today's) that weren't unlocked */
    static List<Integer> missedSlots(WinterProgress p, int todaySlot) {
        List<Integer> missed = new ArrayList<>();
        for (int i = 1; i < todaySlot; i++) {
            if (p.gift(false, i) < WinterProgress.CAN_CLAIM) {
                missed.add(i);
            }
        }
        return missed;
    }

    /** @return the days the countdown could have been done before today, minus the days it was */
    static int missedDays(WinterProgress p, Ctx c, boolean doneToday) {
        if (c.now().isBefore(c.schedule().startsAt())) {
            return 0;
        }
        long before = ChronoUnit.DAYS.between(c.schedule().start(), c.today());
        int doneBefore = p.countdownDays - (doneToday ? 1 : 0);
        return (int) Math.max(0, Math.min(DAYS - p.countdownDays, before - doneBefore));
    }

    /** @return the gift a check-in unlocked (the countdown's day, or the calendar's Winter Gift), or a refusal */
    record CheckIn(int gift, String refusal, boolean lastGift) {
        CheckIn(int gift, String refusal) {
            this(gift, refusal, false);
        }
    }

    /** Today's countdown, or with the Winter Pass a missed date's; changes p only when it unlocks something. */
    static CheckIn checkIn(WinterProgress p, Ctx c, boolean pass) {
        Phase phase = c.phase();
        if (phase == Phase.ENDED) {
            return new CheckIn(0, "Winter Countdown has ended.");
        }
        if (phase == Phase.BEFORE) {
            return new CheckIn(0, "Winter Countdown hasn't started yet.");
        }
        if (phase == Phase.WINTER_GIFTS) {
            int slot = c.schedule().giftDay(c.today());
            if (pass) {
                List<Integer> missed = missedSlots(p, slot);
                if (missed.isEmpty()) {
                    return new CheckIn(0, "You have no missed dates to complete.");
                }
                slot = missed.get(0);
            } else if (p.gift(false, slot) >= WinterProgress.CAN_CLAIM) {
                return new CheckIn(0, "You completed today's countdown.");
            }
            p.setGift(false, slot, WinterProgress.CAN_CLAIM);
            boolean last = p.gift(false, DAYS) < WinterProgress.CAN_CLAIM
                    && p.unlockedWinterGifts() >= WinterSchedule.WINTER_DAYS;
            if (last) {
                p.setGift(false, DAYS, WinterProgress.CAN_CLAIM); // every date done: the last gift too
            }
            return new CheckIn(slot, null, last);
        }
        if (p.countdownDays >= DAYS) {
            return new CheckIn(0, "You completed every available date countdown.");
        }
        int today = WinterSchedule.number(c.today());
        if (pass ? missedDays(p, c, p.lastCheckIn == today) < 1 : p.lastCheckIn == today) {
            return new CheckIn(0, pass ? "You have no missed dates to complete." : "You completed today's countdown.");
        }
        int day = ++p.countdownDays;
        if (!pass) {
            p.lastCheckIn = today;
        }
        for (boolean countdown : new boolean[]{true, false}) {
            if (p.gift(countdown, day) == WinterProgress.LOCKED) {
                p.setGift(countdown, day, WinterProgress.CAN_CLAIM);
            }
        }
        return new CheckIn(day, null);
    }

    // the actions: decided and written on the account's row, then given

    /** A change's own decision, apart from the kills and the start-over it carries into the same write. */
    private record Decided<T>(boolean write, T result) {
    }

    /**
     * Runs one change on the account's locked row: a start-over for another schedule, the new week and the pending
     * kills go with it. @return null when the account doesn't take part or nothing could be saved
     */
    private static <T> Done<T> act(Ctx c, Function<WinterProgress, Decision<T>> decide) {
        return act(c, decide, result -> null);
    }

    /** @param delivery the items a written decision gives, written in its transaction; null for none */
    private static <T> Done<T> act(Ctx c, Function<WinterProgress, Decision<T>> decide,
                                   Function<T, Delivery> delivery) {
        int account = c.accountId();
        int kills = takeKills(account, c.today());
        int cap = c.settings().weeklyKills();
        long stamp = c.schedule().stamp();
        Done<Decided<T>> raw;
        try {
            raw = hooks.accounts().change(account, System.currentTimeMillis(), p -> {
                boolean fresh = p.startOverFor(stamp);
                rollWeek(p, c.today());
                p.weekKills = Math.min(cap, p.weekKills + kills);
                Decision<T> d = decide.apply(p);
                return new Decision<>(d.write() || kills > 0 || fresh, new Decided<>(d.write(), d.result()));
            }, (con, decided) -> {
                Delivery items = decided.write() ? delivery.apply(decided.result()) : null;
                if (items != null) {
                    items.write(con);
                }
            });
        } catch (SQLException | RuntimeException e) {
            returnKills(account, kills);
            log.error("[Winter Countdown] couldn't save account " + account, e);
            c.chr().chatMessage(NOT_SAVED);
            return null;
        }
        if (raw == null) {
            return null;
        }
        Done<T> done = new Done<>(raw.progress(), raw.written() && raw.result().write(), raw.result().result());
        try {
            remember(c, done.progress());
            hooks.display().show(c.chr(), done.progress(), c);
        } catch (RuntimeException e) {
            log.error("[Winter Countdown] account " + account + " was saved but its records couldn't be shown", e);
        }
        return done;
    }

    /**
     * Shows the items of a committed claim. They are in the database already: when they can't reach the character,
     * it is quarantined and closed, so its next login loads them and nothing stale is saved over them.
     */
    private static void deliver(Ctx c, Delivery items, String what) {
        try {
            items.publish();
        } catch (RuntimeException e) {
            log.error(String.format("[Winter Countdown] %s (%d) claimed %s; the items are saved and reach the "
                    + "character at its next login", c.chr().getName(), c.chr().getId(), what), e);
            CharacterMutation.quarantine(c.chr());
            if (c.chr().getClient() != null) {
                c.chr().getClient().close();
            }
        }
    }

    /** A claim's items ready to write, or why it is refused. */
    private record Prepared(Delivery delivery, String refusal) {
    }

    /** @return the claim's items ready to write, or the refusal when a step gives nothing or they don't fit */
    private static Prepared prepare(Ctx c, List<List<RewardValue>> steps) {
        List<RewardValue> all = new ArrayList<>();
        for (List<RewardValue> step : steps) {
            if (step.isEmpty()) {
                return new Prepared(null, NO_REWARD);
            }
            all.addAll(step);
        }
        Delivery delivery;
        try {
            delivery = hooks.giver().prepare(c.chr(), all);
        } catch (RuntimeException e) {
            log.error("[Winter Countdown] a reward of account " + c.accountId() + " can't be made", e);
            return new Prepared(null, NO_REWARD);
        }
        return delivery == null ? new Prepared(null, NO_ROOM) : new Prepared(delivery, null);
    }

    /** Runs a claim under the character lock, unless an earlier claim left the character waiting for its reload. */
    private static <T> T claiming(Ctx c, Supplier<T> claim) {
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(c.chr())) {
                return null;
            }
            return claim.get();
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    /** Participate: today's check-in. @return what to tell the player */
    static String participate(Ctx c) {
        Done<CheckIn> done = act(c, p -> {
            CheckIn r = checkIn(p, c, false);
            return r.refusal() == null ? Decision.write(r) : Decision.keep(r);
        });
        if (done == null) {
            return "Talk to me first to join the Winter Countdown!";
        }
        CheckIn r = done.result();
        if (r.refusal() != null) {
            return r.refusal();
        }
        return c.phase() == Phase.WINTER_GIFTS
                ? "You've checked-in for today's countdown! #bWinter Gift " + r.gift() + "#k is ready to claim!"
                + (r.lastGift() ? LAST_GIFT : "")
                : "You've checked-in for today's countdown! You should have some new gifts you can claim!";
    }

    /** The Winter Pass. @return the gifts it unlocked, or a refusal */
    record Pass(List<Integer> gifts, String refusal) {
    }

    /** Uses the Winter Pass count times: the Maple Points are taken first, and nothing unlocks without them. */
    static Pass usePass(Ctx c, int count, int shownPrice) {
        User user = c.chr().getUser();
        int price = c.settings().passPrice();
        if (price != shownPrice) {
            return new Pass(List.of(), "The Winter Pass's price just changed to #r" + mp(price)
                    + " Maple Points#k. Nothing was used: please try again.");
        }
        long[] taken = {0};
        Done<Pass> done = act(c, p -> {
            if (count < 1 || view(p, c).passCount() < count) {
                return Decision.keep(new Pass(List.of(), "You do not have that many usable Winter Passes."));
            }
            long total = (long) count * price;
            if (user == null || !user.takeMaplePoints(total)) {
                return Decision.keep(new Pass(List.of(), "You need #r" + mp(total) + " Maple Points#k."));
            }
            taken[0] = total;
            List<Integer> gifts = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                CheckIn r = checkIn(p, c, true);
                if (r.gift() < 1) {
                    break;
                }
                gifts.add(r.gift());
            }
            long refund = (long) (count - gifts.size()) * price;
            user.returnMaplePoints(refund);
            taken[0] -= refund;
            return gifts.isEmpty() ? Decision.keep(new Pass(gifts, "You have no missed dates to complete."))
                    : Decision.write(new Pass(gifts, null));
        });
        if (done == null || !done.written() && taken[0] > 0) {
            if (taken[0] > 0 && user != null) {
                user.returnMaplePoints(taken[0]);
            }
            if (done == null) {
                return new Pass(List.of(), NOT_SAVED);
            }
        }
        if (user != null) {
            c.chr().write(WvsContext.setMaplePoints(user.getMaplePoints()));
        }
        if (done.result().refusal() == null) {
            log.info(String.format("[Winter Countdown] %s (%d), account %d, used the Winter Pass %d time(s) for %,d "
                            + "Maple Points: %s", c.chr().getName(), c.chr().getId(), c.accountId(),
                    done.result().gifts().size(), taken[0], done.result().gifts()));
        }
        return done.result();
    }

    /** Countdown Gifts until the day before the D-day, Winter Gifts from the D-day to the end. */
    /** @param days the gifts claimed; delivery what they give */
    private record Claim(List<Integer> days, Delivery delivery) {
    }

    static String claimGifts(Ctx c, boolean countdown, List<Integer> days) {
        WinterSchedule s = c.schedule();
        if (countdown ? !s.countdownOpen(c.now()) : c.now().isBefore(s.winterGiftsFrom())
                || !c.now().isBefore(s.endsBefore())) {
            return countdown ? "The Countdown Gifts could be claimed until " + s.lastCountdownDay().format(MONTH_DAY) + "."
                    : !c.now().isBefore(s.endsBefore()) ? "Winter Countdown has ended."
                    : "The Winter Gifts can be claimed from " + s.dday().format(MONTH_DAY) + ".";
        }
        return claiming(c, () -> claimGiftsLocked(c, countdown, days));
    }

    private static String claimGiftsLocked(Ctx c, boolean countdown, List<Integer> days) {
        Map<Integer, List<RewardValue>> worldRewards = rewardsOf(c);
        Done<Claim> done = act(c, p -> {
            List<Integer> claim = new ArrayList<>();
            List<List<RewardValue>> steps = new ArrayList<>();
            for (int d : days) {
                if (p.gift(countdown, d) == WinterProgress.CAN_CLAIM) {
                    claim.add(d);
                    steps.add(reward(worldRewards, countdown ? d : DAYS + d));
                }
            }
            if (claim.isEmpty()) {
                return Decision.keep(days.size() > 1 ? new Claim(List.of(), null) : null);
            }
            Prepared prepared = prepare(c, steps);
            if (prepared.refusal() != null) {
                c.chr().boxMessage(prepared.refusal());
                return Decision.keep(null);
            }
            claim.forEach(d -> p.setGift(countdown, d, WinterProgress.CLAIMED));
            return Decision.write(new Claim(claim, prepared.delivery()));
        }, Claim::delivery);
        if (done == null || done.result() == null) {
            return null;
        }
        if (!done.written()) {
            return "There are no gifts to claim right now."; // Claim All: the window keeps it enabled
        }
        log.info("[Winter Countdown] {} ({}), account {}, claimed {} Gift(s) {}", c.chr().getName(),
                c.chr().getId(), c.accountId(), countdown ? "Countdown" : "Winter", done.result().days());
        deliver(c, done.result().delivery(), (countdown ? "Countdown" : "Winter") + " Gifts");
        return null;
    }

    /** Fill: a Special Power fill, for every kills-per-fill enemies near your level this week. */
    static String collect(Ctx c) {
        Done<Boolean> done = act(c, p -> {
            if (!view(p, c).collect()) {
                return Decision.keep(false);
            }
            p.weekFills++;
            p.totalFills++;
            if (p.weekFills < c.settings().fillsPerWeek()) {
                p.coupons3x++;
            } else {
                p.coupons4x++;
            }
            return Decision.write(true);
        });
        return done == null || done.result() ? null : "Special Power can't be filled right now.";
    }

    /** The EXP coupons the fills earned, until the day before the D-day. */
    static String claimCoupons(Ctx c, boolean threeX) {
        if (!c.schedule().countdownOpen(c.now())) {
            return "The EXP Coupons could be claimed until " + c.schedule().lastCountdownDay().format(MONTH_DAY) + ".";
        }
        return claiming(c, () -> claimCouponsLocked(c, threeX));
    }

    private static String claimCouponsLocked(Ctx c, boolean threeX) {
        Map<Integer, List<RewardValue>> worldRewards = rewardsOf(c);
        Done<Delivery> done = act(c, p -> {
            int count = threeX ? p.coupons3x : p.coupons4x;
            if (count < 1) {
                return Decision.keep(null);
            }
            List<RewardValue> items = new ArrayList<>();
            List<RewardValue> each = reward(worldRewards, threeX ? REWARD_COUPON_3X : REWARD_COUPON_4X);
            for (RewardValue r : each) {
                items.add(new RewardValue(r.item(), r.count() * count, r.symbolLevel()));
            }
            Prepared prepared = prepare(c, List.of(items));
            if (prepared.refusal() != null) {
                c.chr().boxMessage(prepared.refusal());
                return Decision.keep(null);
            }
            if (threeX) {
                p.coupons3x = 0;
            } else {
                p.coupons4x = 0;
            }
            return Decision.write(prepared.delivery());
        }, Function.identity());
        if (done != null && done.written() && done.result() != null) {
            deliver(c, done.result(), "EXP Coupons");
        }
        return null;
    }

    /** A Special Gift for every full gauge, from four days before the D-day to the day before. */
    static String claimSpecialGift(Ctx c) {
        WinterSchedule s = c.schedule();
        if (c.now().isBefore(s.specialGiftsFrom()) || !s.countdownOpen(c.now())) {
            return "The Special Gifts can be claimed from " + s.specialGiftsFrom().format(MONTH_DAY) + " to "
                    + s.lastCountdownDay().format(MONTH_DAY) + ".";
        }
        return claiming(c, () -> claimSpecialGiftLocked(c));
    }

    private static String claimSpecialGiftLocked(Ctx c) {
        Map<Integer, List<RewardValue>> worldRewards = rewardsOf(c);
        Done<Delivery> done = act(c, p -> {
            if (view(p, c).specialCan() < 1) {
                return Decision.keep(null);
            }
            Prepared prepared = prepare(c, List.of(reward(worldRewards, REWARD_SPECIAL_GIFT)));
            if (prepared.refusal() != null) {
                c.chr().boxMessage(prepared.refusal());
                return Decision.keep(null);
            }
            p.specialGifts++;
            return Decision.write(prepared.delivery());
        }, Function.identity());
        if (done != null && done.written() && done.result() != null) {
            deliver(c, done.result(), "a Special Gift");
        }
        return null;
    }

    // the hunting: kills are counted per account in memory and written in batches

    private static final class Kills {
        int week;
        int pending;
        boolean joined;
        int stored;
    }

    private static final Map<Integer, Kills> KILLS = new ConcurrentHashMap<>();

    private static void remember(Ctx c, WinterProgress p) {
        Kills k = KILLS.computeIfAbsent(c.accountId(), id -> new Kills());
        synchronized (k) {
            k.joined = p != null;
            if (p != null) {
                int week = week(c.today());
                if (k.week != week) {
                    k.week = week;
                    k.pending = 0;
                }
                k.stored = p.missionWeek == week ? p.weekKills : 0;
            }
        }
    }

    private static int pendingKills(int accountId, LocalDate today) {
        Kills k = KILLS.get(accountId);
        if (k == null) {
            return 0;
        }
        synchronized (k) {
            return k.week == week(today) ? k.pending : 0;
        }
    }

    private static int takeKills(int accountId, LocalDate today) {
        Kills k = KILLS.get(accountId);
        if (k == null) {
            return 0;
        }
        synchronized (k) {
            int n = k.week == week(today) ? k.pending : 0;
            k.pending = 0;
            return n;
        }
    }

    private static void returnKills(int accountId, int n) {
        Kills k = KILLS.get(accountId);
        if (k != null && n > 0) {
            synchronized (k) {
                k.pending += n;
            }
        }
    }

    /** Mob death: an enemy near the killer's level counts for its account's Special Mission this week. */
    public static void onMobKilled(Char chr, Mob mob) {
        Ctx c = context(chr);
        if (c == null || mob.isBoss() || mob.getField() == null || chr.getField() != mob.getField()
                || mob.getField().getInfo().isTown() || !c.schedule().missionOpen(c.now())
                || Math.abs(mob.getLevel() - chr.getLevel()) >= GameConstants.MOBS_NEAR_YOUR_LEVEL_RANGE) {
            return;
        }
        Kills k = KILLS.get(c.accountId());
        if (k == null) {
            if (progress(c) == null) {
                return;
            }
            k = KILLS.get(c.accountId());
        }
        int week = week(c.today());
        boolean flush;
        int count;
        synchronized (k) {
            if (!k.joined) {
                return;
            }
            if (k.week != week) {
                k.week = week;
                k.pending = 0;
                k.stored = 0;
            }
            if (k.stored + k.pending >= c.settings().weeklyKills()) {
                return;
            }
            k.pending++;
            count = k.stored + k.pending;
            flush = k.pending >= FLUSH_KILLS || count % c.settings().killsPerFill() == 0;
        }
        if (flush) {
            act(c, p -> Decision.keep(null));
        } else {
            hooks.display().kills(chr, count);
        }
    }

    // the dialogs

    /** scripts/npc/eventlist/winterCountdown.py: the join, the ? button, Participate and the Winter Pass. */
    public static void talk(ScriptManagerImpl sm, Char chr, int button) {
        Ctx c = context(chr);
        if (c == null) {
            return;
        }
        sm.setSpeakerID(NPC);
        sm.flipSpeaker(); // GMS: Cassandra on the right
        if (button == JOIN) {
            introduce(sm, chr);
            return;
        }
        if (button == BUTTON_PARTICIPATE) {
            String said = participate(c);
            if (said != null) {
                sm.sendSayOkay(said);
            }
            missionMenu(sm, chr, false);
            return;
        }
        if (button == BUTTON_PASS) {
            winterPass(sm, chr);
            return;
        }
        if (!missionMenu(sm, chr, true)) {
            help(sm, c);
        }
    }

    private static void help(ScriptManagerImpl sm, Ctx c) {
        WinterSchedule s = c.schedule();
        Map<Integer, List<RewardValue>> rewards = rewardsOf(c);
        String lastCountdownDay = s.lastCountdownDay().format(MONTH_DAY);
        String dday = s.dday().format(MONTH_DAY);
        String end = s.end().format(MONTH_DAY);
        sm.sendNext("#e#b<Winter Countdown>#k#n\r\n\r\n"
                + "Winter is almost here! Count down with me until the #bWinter Update#k.\r\n\r\n"
                + "#eCountdown#n\r\nSimply log in each day and click #bParticipate#k, up to #b" + DAYS + " days#k.\r\n"
                + "Every day unlocks a #bCountdown Gift#k (claim it by #r" + lastCountdownDay + "#k)\r\nand a "
                + "#bWinter Gift#k (claim it from #r" + dday + " to " + end + "#k).");
        sm.sendSay("#eWinter Pass#n\r\nMissed a day? Use #b" + mp(c.settings().passPrice())
                + " Maple Points#k to complete the countdown\r\nfor a date you weren't able to complete.\r\n"
                + "From #r" + dday + "#k, every date is a #bWinter Gift#k: " + dday + " is Gift 1, "
                + s.dday().plusDays(1).format(MONTH_DAY) + " Gift 2...\r\n"
                + "Participate for today's, the Winter Pass for the dates you missed.\r\n\r\n"
                + "#eSpecial Mission#n (until #r" + s.lastMissionDay().format(MONTH_DAY) + "#k)\r\nFill #bSpecial "
                + "Power#k every time your account defeats #b" + mp(c.settings().killsPerFill())
                + " enemies near your level#k,\r\nup to " + c.settings().fillsPerWeek() + " times a week. Each "
                + "fill gives a\r\n" + icon(rewards, REWARD_COUPON_3X) + " #b3x EXP Coupon#k, the week's last one a "
                + icon(rewards, REWARD_COUPON_4X) + " #b4x EXP Coupon#k.");
        sm.sendSayOkay("#eSpecial Gift#n\r\nEvery time #bSpecial Power#k reaches #b100%#k, you can claim an\r\n"
                + "additional #bSpecial Gift#k, from #r" + s.specialGiftsFrom().format(MONTH_DAY) + " to "
                + lastCountdownDay + "#k.\r\n\r\nThe Special Gifts and EXP Coupons can be claimed until #r"
                + lastCountdownDay + " 23:59#k.\r\n\r\nYour gifts and the Special Mission belong to your account: "
                + "every character of it shares them.");
    }

    /**
     * When the world's dates aren't the window's own, the window hides its Special Mission buttons: Cassandra offers
     * what they would, with the same rules; with help, her explanation is one of the choices. @return whether she
     * offered something
     */
    static boolean missionMenu(ScriptManagerImpl sm, Char chr, boolean withHelp) {
        Ctx c = context(chr);
        if (c == null || !c.schedule().differsFromClient()) {
            return false;
        }
        WinterProgress p = progress(c);
        if (p == null) {
            return false;
        }
        WinterSchedule s = c.schedule();
        View v = view(p, c);
        boolean claims = s.countdownOpen(c.now());
        boolean special = claims && !c.now().isBefore(s.specialGiftsFrom()) && v.specialCan() > 0;
        StringBuilder menu = new StringBuilder("#e#b<Special Mission>#k#n\r\nThis week: #b" + mp(v.weekKills()) + "#k / "
                + mp(c.settings().weeklyKills()) + " enemies, #b" + v.weekFills() + "#k / "
                + c.settings().fillsPerWeek() + " fills. Special Power: #b" + v.gauge() + "%#k\r\n");
        int offered = 0;
        if (v.collect()) {
            menu.append("\r\n#L" + MISSION_FILL + "##bFill Special Power#k#l");
            offered++;
        }
        if (claims && p.coupons3x > 0) {
            menu.append("\r\n#L" + MISSION_COUPONS_3X + "##bClaim ").append(p.coupons3x).append(" 3x EXP Coupon(s)#k#l");
            offered++;
        }
        if (claims && p.coupons4x > 0) {
            menu.append("\r\n#L" + MISSION_COUPONS_4X + "##bClaim ").append(p.coupons4x).append(" 4x EXP Coupon(s)#k#l");
            offered++;
        }
        if (special) {
            menu.append("\r\n#L" + MISSION_SPECIAL_GIFT + "##bClaim a Special Gift#k#l");
            offered++;
        }
        if (offered == 0) {
            return false;
        }
        if (withHelp) {
            menu.append("\r\n#L" + MISSION_HELP + "##bHear about Winter Countdown#k#l");
        }
        menu.append("\r\n#L0#Not now#l");
        int sel = sm.sendNext(menu.toString());
        Ctx now = context(chr); // the dialog waited: the event, its phase and the rules are read again
        if (now == null) {
            return true;
        }
        String said = switch (sel) {
            case MISSION_FILL -> collect(now);
            case MISSION_COUPONS_3X -> claimCoupons(now, true);
            case MISSION_COUPONS_4X -> claimCoupons(now, false);
            case MISSION_SPECIAL_GIFT -> claimSpecialGift(now);
            case MISSION_HELP -> {
                help(sm, now);
                yield null;
            }
            default -> null;
        };
        if (said != null && !said.isEmpty()) {
            sm.sendSayOkay(said);
        }
        return true;
    }

    /** GMS's start of the event (quest 102601), then the window. */
    private static void introduce(ScriptManagerImpl sm, Char chr) {
        sm.sendNext("You're feeling it too, right? The chill of the approaching winter! Haha, I'm looking forward to "
                + "cooling down!");
        sm.sendSay("Since we're so excited for winter, why don't we do a #bwinter countdown#k? Each day you check-in "
                + "for the #bcountdown#k, you'll get a special gift designed to make your winter even better!");
        if (!sm.sendAskYesNo("So, what do you think? It's an awesome idea, am I right? In fact, why don't we start the "
                + "#bWinter Countdown#k right now?!")) {
            sm.sendSayOkay("Aww... Come find me if you change your mind! Winter won't wait, you know!");
            return;
        }
        Ctx c = context(chr);
        if (c == null) {
            return;
        }
        sm.sendNext("Alright! Then let's GOOOOOO--oh, wait, what was I thinking?! I haven't explained how to "
                + "participate yet!");
        sm.sendSay("It's simple! Just log in each day and click #bParticipate#k in the #bWinter Countdown#k window. "
                + "Every check-in unlocks a #bCountdown Gift#k you can claim right away, and a #bWinter Gift#k you can "
                + "claim once winter arrives on #r" + c.schedule().dday().format(MONTH_DAY) + "#k!");
        sm.sendSay("Missed a day? Use the #bWinter Pass#k to complete the countdown for a date you weren't able to "
                + "complete. And don't forget the #bSpecial Mission#k! Now, let's count down to winter together!");
        c = context(chr);
        if (c == null) {
            return;
        }
        WinterProgress p = join(c);
        if (p != null) {
            hooks.display().show(chr, p, c);
            chr.write(FieldPacket.openUI(WINDOW));
        }
    }

    /** @return the account's row, added now unless it had one; null when it couldn't be saved */
    static WinterProgress join(Ctx c) {
        try {
            WinterProgress p = hooks.accounts().join(c.accountId(), c.schedule().stamp(), System.currentTimeMillis());
            remember(c, p);
            if (p != null && p.scheduleStamp != c.schedule().stamp()) {
                Done<Object> fresh = act(c, q -> Decision.keep(null)); // a row of another run starts over first
                return fresh == null ? null : fresh.progress();
            }
            return p;
        } catch (SQLException e) {
            log.error("[Winter Countdown] couldn't add account " + c.accountId(), e);
            c.chr().chatMessage(NOT_SAVED);
            return null;
        }
    }

    private static void winterPass(ScriptManagerImpl sm, Char chr) {
        Ctx c = context(chr);
        WinterProgress p = c == null ? null : progress(c);
        if (p == null) {
            return;
        }
        int uses = view(p, c).passCount();
        int price = c.settings().passPrice();
        if (uses < 1) {
            sm.sendSayOkay("You do not have a usable #bWinter Pass#k.");
            return;
        }
        int points = chr.getUser() == null ? 0 : chr.getUser().getMaplePoints();
        if (points < price) {
            sm.sendSayOkay("You need #r" + mp(price) + " Maple Points#k to complete a missed countdown.\r\n"
                    + "You have #b" + mp(points) + "#k.");
            return;
        }
        int affordable = price == 0 ? uses : Math.min(uses, points / price);
        int count = sm.sendAskNumber("How many times do you want to use the #bWinter Pass#k?\r\n\r\n"
                + "Winter Pass uses: #b" + uses + "#k\r\n"
                + "Cost: #r" + mp(price) + " Maple Points#k each\r\n"
                + "Your Maple Points: #b" + mp(points) + "#k (enough for #b" + affordable + "#k)", affordable, 1, uses);
        if (count < 1 || count > uses) {
            return;
        }
        long total = (long) count * price;
        if (total > points) {
            sm.sendSayOkay("You need #r" + mp(total) + " Maple Points#k for " + count + " uses.\r\n"
                    + "You have #b" + mp(points) + "#k, enough for #b" + affordable + "#k.");
            return;
        }
        StringBuilder text = new StringBuilder("Do you want to use the #bWinter Pass#k #b" + count + "#k time(s) for #r"
                + mp(total) + " Maple Points#k?\r\n\r\nIt completes:\r\n");
        for (String o : passTargets(p, c, count)) {
            text.append(o).append("\r\n");
        }
        text.append("\r\nYour Maple Points: #b").append(mp(points)).append("#k -> #b").append(mp(points - total))
                .append("#k");
        if (!sm.sendAskYesNo(text.toString())) {
            return;
        }
        c = context(chr);
        if (c == null) {
            return;
        }
        Pass pass = usePass(c, count, price);
        if (pass.refusal() != null) {
            sm.sendSayOkay(pass.refusal());
            return;
        }
        String list = pass.gifts().stream().map(String::valueOf).collect(Collectors.joining(", "));
        sm.sendSayOkay(c.phase() == Phase.WINTER_GIFTS
                ? "Countdown complete! #bWinter Gift " + list + "#k " + (pass.gifts().size() == 1 ? "is" : "are")
                + " ready to claim."
                : "Countdown complete! The gifts of day #b" + list + "#k are ready.");
    }

    /** @return what each of the next uses of the Winter Pass completes, for its confirmation */
    private static List<String> passTargets(WinterProgress p, Ctx c, int count) {
        List<String> out = new ArrayList<>();
        if (c.phase() == Phase.WINTER_GIFTS) {
            for (int slot : missedSlots(p, c.schedule().giftDay(c.today()))) {
                if (out.size() == count) {
                    break;
                }
                out.add("#bWinter Gift " + slot + "#k (" + c.schedule().dday().plusDays(slot - 1).format(MONTH_DAY)
                        + ")");
            }
        } else {
            for (int i = 1; i <= count; i++) {
                int day = p.countdownDays + i;
                out.add("#bCountdown day " + day + "#k (Countdown Gift and Winter Gift " + day + ")");
            }
        }
        return out;
    }

    private static String mp(long points) {
        return String.format("%,d", points);
    }

    // GM tools (!events): they act on the target's account, whether the event runs or not

    private static final int[] RECORDS = {QUEST, COUNTDOWN, GIFTS, SPECIAL, HUNT};

    /** The account starts over: no row, and the character's records are cleared. */
    static void restart(Char chr) {
        try {
            hooks.accounts().delete(chr.getAccount().getId());
        } catch (SQLException e) {
            log.error("[Winter Countdown] couldn't restart account " + chr.getAccount().getId(), e);
            return;
        }
        KILLS.remove(chr.getAccount().getId());
        clearRecords(chr);
    }

    private static void clearRecords(Char chr) {
        QuestManager qm = chr.getQuestManager();
        synchronized (qm) {
            for (int id : RECORDS) {
                Quest q = qm.getQuestById(id);
                if (q == null) {
                    continue;
                }
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(id, "")));
                if (id == QUEST) {
                    q.setStatus(QuestStatus.NotStarted);
                    chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)));
                }
                qm.removeQuest(id);
            }
        }
    }

    /** A restart for everyone (EventResets): an online character's account that joined before it starts over. */
    static void checkReset(Char chr) {
        Ctx c = gmContext(chr);
        if (c != null) {
            progress(c);
        }
    }

    // rewards

    /** Tests only: these rewards for every world, instead of the database's. */
    private static volatile Map<Integer, List<RewardValue>> testRewards;

    /** @return the rewards of every slot in the character's world; none when they can't be read, so claims refuse */
    private static Map<Integer, List<RewardValue>> rewardsOf(Ctx c) {
        Map<Integer, List<RewardValue>> replacement = testRewards;
        if (replacement != null) {
            return replacement;
        }
        Map<Integer, List<RewardValue>> res = new HashMap<>();
        try {
            rewards(c.chr().getAccount().getWorldId()).forEach((slot, value) -> res.put(slot, List.of(value)));
        } catch (SQLException e) {
            log.error("[Winter Countdown] the rewards of world " + c.chr().getAccount().getWorldId()
                    + " couldn't be read", e);
        }
        return res;
    }

    private static List<RewardValue> reward(Map<Integer, List<RewardValue>> rewards, int slot) {
        return rewards.getOrDefault(slot, List.of());
    }

    private static String icon(Map<Integer, List<RewardValue>> rewards, int slot) {
        List<RewardValue> items = reward(rewards, slot);
        return items.isEmpty() ? "" : "#i" + items.get(0).item() + "#";
    }

    /** @return the reward of every slot 1-33 in the world: the client's, each changed slot with the world's value */
    public static Map<Integer, RewardValue> rewards(int worldId) throws SQLException {
        return hooks.accounts().rewards(worldId);
    }

    /** @return what the launcher calls the slot */
    public static String slotName(int slot) {
        return switch (slot) {
            case REWARD_COUPON_3X -> "Special Power fill (each)";
            case REWARD_COUPON_4X -> "The week's last fill (each)";
            case REWARD_SPECIAL_GIFT -> "Special Gift";
            default -> slot <= DAYS ? "Countdown Gift " + slot : "Winter Gift " + (slot - DAYS);
        };
    }

    /** Tests only: these rewards instead of the database's. */
    static synchronized void useRewards(Map<Integer, List<RewardValue>> replacement) {
        testRewards = replacement;
    }

    // the character's records, written from the account's progress

    /** A record the window reads (not a quest in the quest log). */
    private static Quest record(Char chr, int id) {
        QuestManager qm = chr.getQuestManager();
        Quest q = qm.getQuestById(id);
        if (q == null) {
            q = QuestData.createQuestFromId(id);
            q.setStatus(QuestStatus.NotStarted);
            qm.addCustomQuest(q);
        }
        q.convertQRValueToProperties(); // a saved or edited record: its keys first, so a change keeps the others
        return q;
    }

    /**
     * Rewrites every record from the progress and sends them. Writers hold the character's quest manager, and each
     * write is the whole state, so the last one leaves the records consistent.
     */
    static void writeRecords(Char chr, WinterProgress p, Ctx c) {
        View v = view(p, c);
        QuestManager qm = chr.getQuestManager();
        synchronized (qm) {
            Quest quest = qm.getQuestById(QUEST);
            if (quest == null) {
                quest = QuestData.createQuestFromId(QUEST);
                quest.setStatus(QuestStatus.Started);
                qm.addQuest(quest);
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            } else if (quest.getStatus() != QuestStatus.Started) {
                quest.setStatus(QuestStatus.Started);
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            }
            quest.convertQRValueToProperties();
            quest.setProperty("g", String.valueOf(v.gauge()));
            Quest cd = record(chr, COUNTDOWN), gifts = record(chr, GIFTS);
            for (Quest q : new Quest[]{cd, gifts}) { // the window reads these from both records
                q.setProperty("day", String.valueOf(v.day()));
                q.setProperty("finish", v.doneToday() ? "1" : "0");
                q.setProperty("passCount", String.valueOf(v.passCount()));
            }
            cd.setProperty("date", p.lastCheckIn == 0 ? "" : String.valueOf(p.lastCheckIn));
            cd.setProperty("dDayCnt", String.valueOf(v.dDay()));
            for (int i = 1; i <= DAYS; i++) {
                gifts.setProperty("a" + i, String.valueOf(p.gift(true, i)));
                gifts.setProperty("b" + i, String.valueOf(p.gift(false, i)));
            }
            gifts.setProperty("start", v.winterGiftsOpen() ? "2" : "1");
            gifts.setProperty("specialSet", v.specialSet() ? "1" : "0");
            Quest hunt = record(chr, HUNT);
            hunt.setProperty("m0", String.valueOf(v.weekKills()));
            Quest sp = record(chr, SPECIAL);
            sp.setProperty("week", String.valueOf(p.missionWeek));
            sp.setProperty("power", String.valueOf(v.weekFills()));
            sp.setProperty("allPower", String.valueOf(p.totalFills));
            sp.setProperty("c3", String.valueOf(p.coupons3x));
            sp.setProperty("c4", String.valueOf(p.coupons4x));
            sp.setProperty("special", String.valueOf(p.specialGifts));
            sp.setProperty("specialCan", String.valueOf(v.specialCan()));
            sp.setProperty("collect", v.collect() ? "1" : "0");
            for (Quest q : new Quest[]{cd, gifts, sp, hunt, quest}) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
            }
        }
    }
}
