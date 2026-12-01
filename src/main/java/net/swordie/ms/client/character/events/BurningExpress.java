package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.Char.BurningExpressPending;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.events.BurningExpressStore.AttendResult;
import net.swordie.ms.client.character.events.BurningExpressStore.BuyPassResult;
import net.swordie.ms.client.character.events.BurningExpressStore.CatchupResult;
import net.swordie.ms.client.character.events.BurningExpressStore.ClaimResult;
import net.swordie.ms.client.character.events.BurningExpressStore.ExpressTrack;
import net.swordie.ms.client.character.events.BurningExpressStore.State;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.eventlist.EventListConditions;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventSetting;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Burning Express (Event List category 2, entry 90, window 1752; UI.wz/UIWindowEvent4.img/2601burningExpress).
 *
 * <p>Records: 600270 ({@code m0} daily kill progress scaled into {@code 0..1000}), 600271 ({@code complete},
 * {@code day}, {@code buy}, {@code passCount}, {@code scrollPos}), and 600272 (keys {@code "1".."21"} general and
 * {@code "22".."42"} special: {@code "0"} locked, {@code "1"} claimable, {@code "2"} claimed). Progress and claims are
 * stored per {@code (run_id, account_id, world_id)} in {@link BurningExpressStore}.
 */
public final class BurningExpress {

    private static final Logger log = LogManager.getLogger(BurningExpress.class);

    public static final int WINDOW = 1752;
    public static final int RECORD_PROGRESS = 600270;
    public static final int RECORD_STATE = 600271;
    public static final int RECORD_CLAIMS = 600272;

    public static final int BUTTON_HELP = 1001;
    public static final int BUTTON_ATTEND = 2000;
    public static final int BUTTON_CATCHUP = 2001;
    public static final int BUTTON_BUY_PASS = 7805;
    public static final int BUTTON_GENERAL_BASE = 6000;
    public static final int BUTTON_SPECIAL_BASE = 6129;

    public static final int ADMIN_NPC = 9010000;
    public static final String HELP_SCRIPT = "eventlist/burningExpress";

    private static final int EVENT_CATEGORY = 2;
    private static final int EVENT_ID = 90;
    private static final int DAYS = BurningExpressStore.MAX_DAYS;
    private static final int GAUGE_MAX = 1000;
    private static final int NEAR_LEVEL = 20;
    private static final int KILL_BATCH_SIZE = 25;
    private static final int SYMBOL_START_EXP = 1;

    private static final int DEFAULT_MIN_LEVEL = 260;
    private static final int DEFAULT_MAX_DAYS = 21;
    private static final int DEFAULT_KILLS_PER_DAY = 1000;
    private static final int DEFAULT_PASS_PRICE = 29_900;
    private static final int DEFAULT_CATCHUP_PRICE = 3_000;
    private static final int DEFAULT_EXPIRY_DAYS = 0;

    private static final String TRACK_GENERAL = "general";
    private static final String TRACK_SPECIAL = "special";
    private static final String SLOT_PREFIX = "express:";
    private static final String KEY_KILL_COUNTER = "m0";
    private static final String KEY_COMPLETE = "complete";
    private static final String KEY_DAY = "day";
    private static final String KEY_BUY = "buy";
    private static final String KEY_PASS_COUNT = "passCount";
    private static final String KEY_SCROLL_POS = "scrollPos";

    private static final String EVENT_TITLE = "Burning Express";
    private static final String EVENT_DESC = "Defeat monsters near your level every day to earn rewards!\n"
            + "Unlock the Flame Pass for extra daily rewards.";
    private static final String EVENT_ICON = "UI/UIEventList/icon/54";
    private static final String EVENT_BACKGROUND = "UI/UIEventList/backgrnd/5";
    private static final DateTimeFormatter ENTRY_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm", Locale.ROOT);
    private static final DateTimeFormatter UNTIL = DateTimeFormatter.ofPattern("MM/dd/yyyy (EEE) hh:mm a", Locale.US)
            .withZone(ZoneOffset.UTC);
    private static final String UNTIL_PREFIX = "Until ";
    private static final String UNTIL_SUFFIX = " UTC";
    private static final String CLAIM_PERIOD_PREFIX = "\\n[Claim Period] ";

    /** Dynamic Event List 2/90 injector registered with {@link RunEntries}. */
    public static final RunEntries.Injector EVENT_LIST_INJECTOR = new RunEntries.Injector() {
        @Override
        public List<EventList.Entry> entries(RunEntries.Runs runs, Char chr, int category, Instant now) {
            if (category != EVENT_CATEGORY || chr == null || chr.getAccount() == null) {
                return List.of();
            }
            int worldId = chr.getAccount().getWorldId();
            Optional<BurningEventRun> run = runs.holding(worldId, Track.BURNING_EXPRESS, now)
                    .filter(r -> r.phase(now).claimsOpen());
            if (run.isEmpty()) {
                return List.of();
            }
            Rules rules = Rules.of(runs.profile(run.get()));
            return List.of(buildEventListEntry(run.get(), rules, worldId));
        }

        @Override
        public boolean onClick(RunEntries.Runs runs, Char chr, int category, int id, boolean participate, Instant now) {
            if (category != EVENT_CATEGORY || id != EVENT_ID || chr == null || chr.getAccount() == null) {
                return false;
            }
            int worldId = chr.getAccount().getWorldId();
            Optional<BurningEventRun> run = runs.holding(worldId, Track.BURNING_EXPRESS, now)
                    .filter(r -> r.phase(now).claimsOpen());
            if (run.isEmpty()) {
                return false;
            }
            openUi(chr, runs);
            return true;
        }
    };

    /** A shipped reward entry from resources/data/burning-express-272.tsv. */
    public record Reward(String track, int day, int item, int count) {
    }

    private record ResolvedReward(int item, int count, int symbolLevel) {
    }

    private record Rules(
            int minLevel,
            int maxDays,
            int killsPerDay,
            int passPrice,
            boolean catchupEnabled,
            int catchupPrice,
            int rewardExpiryDays) {

        static final Rules DEFAULTS = new Rules(DEFAULT_MIN_LEVEL, DEFAULT_MAX_DAYS, DEFAULT_KILLS_PER_DAY,
                DEFAULT_PASS_PRICE, true, DEFAULT_CATCHUP_PRICE, DEFAULT_EXPIRY_DAYS);

        static Rules of(BurningEventData profile) {
            if (profile == null) {
                return DEFAULTS;
            }
            return new Rules(
                    ruleInt(profile, EventSettings.EXPRESS_MIN_LEVEL, DEFAULT_MIN_LEVEL),
                    Math.clamp(ruleInt(profile, EventSettings.EXPRESS_MAX_DAYS, DEFAULT_MAX_DAYS),
                            BurningExpressStore.MIN_DAY, DAYS),
                    Math.max(1, ruleInt(profile, EventSettings.EXPRESS_KILLS_PER_DAY, DEFAULT_KILLS_PER_DAY)),
                    Math.max(0, ruleInt(profile, EventSettings.EXPRESS_PASS_PRICE, DEFAULT_PASS_PRICE)),
                    EventSetting.ON.equals(ruleStr(profile, EventSettings.EXPRESS_CATCHUP_ENABLED, EventSetting.ON)),
                    Math.max(0, ruleInt(profile, EventSettings.EXPRESS_CATCHUP_PRICE, DEFAULT_CATCHUP_PRICE)),
                    Math.max(0, ruleInt(profile, EventSettings.EXPRESS_REWARD_EXPIRY_DAYS, DEFAULT_EXPIRY_DAYS)));
        }

        private static int ruleInt(BurningEventData profile, String key, int fallback) {
            try {
                return profile.optionalRule(key).map(v -> Integer.parseInt(v.trim())).orElse(fallback);
            } catch (IllegalStateException | NumberFormatException e) {
                return fallback;
            }
        }

        private static String ruleStr(BurningEventData profile, String key, String fallback) {
            try {
                return profile.optionalRule(key).orElse(fallback);
            } catch (IllegalStateException e) {
                return fallback;
            }
        }
    }

    private record Context(BurningEventRun run, BurningEventData profile, Rules rules, RunPhase phase) {
        boolean claimsOpen() {
            return run != null && phase.claimsOpen();
        }

        boolean progressionOpen() {
            return run != null && phase.progressionOpen();
        }

        boolean eligible(Char chr) {
            return chr != null && chr.getAccount() != null && claimsOpen() && chr.getLevel() >= rules.minLevel();
        }

        boolean progressionAllowed(Char chr) {
            return chr != null && chr.getAccount() != null && progressionOpen() && chr.getLevel() >= rules.minLevel();
        }
    }

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("burning-express-272", t -> t.rows()
            .stream().map(r -> new Reward(r.str("track").trim(), r.i("day"), r.i("item"), r.i("count"))).toList());

    private static volatile BurningExpressStore store = new BurningExpressStore();

    private BurningExpress() {
    }

    /** @return all 42 shipped rewards of window 1752 in track/day order */
    public static List<Reward> shippedRewards() {
        return REWARDS.get();
    }

    /** Installs a store instance (returns the previous one); tests use an in-memory double here. */
    public static BurningExpressStore useStore(BurningExpressStore replacement) {
        BurningExpressStore previous = store;
        store = replacement == null ? new BurningExpressStore() : replacement;
        return previous;
    }

    private static Instant nowInstant() {
        return ResetClock.now().toInstant();
    }

    private static String utcDay(Instant now) {
        return LocalDate.ofInstant(now, ZoneOffset.UTC).toString();
    }

    private static Context resolve(Char chr, Instant now) {
        return resolve(chr, RunEntries.SERVER, now);
    }

    private static Context resolve(Char chr, RunEntries.Runs runs, Instant now) {
        if (chr == null || chr.getAccount() == null) {
            return new Context(null, null, Rules.DEFAULTS, RunPhase.ENDED);
        }
        int worldId = chr.getAccount().getWorldId();
        Optional<BurningEventRun> open = runs.holding(worldId, Track.BURNING_EXPRESS, now)
                .filter(r -> r.phase(now).claimsOpen());
        if (open.isEmpty()) {
            return new Context(null, null, Rules.DEFAULTS, RunPhase.ENDED);
        }
        BurningEventRun run = open.get();
        BurningEventData profile = runs.profile(run);
        return new Context(run, profile, Rules.of(profile), run.phase(now));
    }

    /** @return whether this character can participate in or claim from an open Burning Express run */
    public static boolean eligible(Char chr) {
        return resolve(chr, nowInstant()).eligible(chr);
    }

    /** Syncs QuestEx 600270..600272 and opens window 1752 when eligible. */
    public static void openUi(Char chr) {
        openUi(chr, RunEntries.SERVER);
    }

    private static void openUi(Char chr, RunEntries.Runs runs) {
        if (chr == null || chr.getAccount() == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, runs, now);
        flushPendingKills(chr, ctx, now);
        if (!ctx.claimsOpen()) {
            return;
        }
        if (chr.getLevel() < ctx.rules().minLevel()) {
            chr.chatMessage("Burning Express is for Lv. " + ctx.rules().minLevel() + "+ characters.");
            return;
        }
        syncContext(chr, ctx, now);
        chr.write(FieldPacket.openUI(WINDOW));
    }

    /** Channel entries and login sync the Burning Express records whole. */
    public static void sync(Char chr) {
        if (chr == null || chr.getAccount() == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        flushPendingKills(chr, ctx, now);
        if (!ctx.eligible(chr)) {
            return;
        }
        syncContext(chr, ctx, now);
    }

    /** Online midnight rollover resets daily completion/gauge and refreshes catch-up passCount. */
    public static void onNewDay(Char chr) {
        sync(chr);
    }

    private static void syncContext(Char chr, Context ctx, Instant now) {
        try {
            State state = store.ensure(ctx.run().id(), chr.getAccount().getId(),
                    chr.getAccount().getWorldId(), now.toEpochMilli());
            projectState(chr, ctx, state, now);
            resend(chr, RECORD_PROGRESS);
            resend(chr, RECORD_STATE);
            resend(chr, RECORD_CLAIMS);
        } catch (SQLException e) {
            log.error("Burning Express: sync failed for char {}", chr.getId(), e);
        }
    }

    /** Handles UI_BUTTON_REQUEST clicks inside window 1752. */
    public static void onButton(Char chr, int ui, int button) {
        if (ui != WINDOW || chr == null || chr.getAccount() == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!ctx.eligible(chr)) {
            return;
        }
        if (button == BUTTON_HELP) {
            chr.getScriptManager().startScript(ADMIN_NPC, HELP_SCRIPT, ScriptType.Npc);
            return;
        }
        if (button == BUTTON_ATTEND) {
            attend(chr, ctx, now);
            return;
        }
        if (button == BUTTON_BUY_PASS) {
            buyPass(chr, ctx, now);
            return;
        }
        if (button == BUTTON_CATCHUP) {
            catchupPass(chr, ctx, now);
            return;
        }
        if (button > BUTTON_GENERAL_BASE && button <= BUTTON_GENERAL_BASE + DAYS) {
            claim(chr, ctx, now, ExpressTrack.GENERAL, button - BUTTON_GENERAL_BASE);
            return;
        }
        if (button > BUTTON_SPECIAL_BASE && button <= BUTTON_SPECIAL_BASE + DAYS) {
            claim(chr, ctx, now, ExpressTrack.SPECIAL, button - BUTTON_SPECIAL_BASE);
        }
    }

    /** Maple Administrator help dialog handler called from {@code scripts/npc/eventlist/burningExpress.py}. */
    public static void talkHelp(ScriptManagerImpl sm, Char chr) {
        if (sm == null || chr == null) {
            return;
        }
        sm.setSpeakerID(ADMIN_NPC);
        sm.sendSayOkay(helpText(chr));
    }

    /** Formats the Maple Administrator help text from the character's active Burning Express run rules. */
    public static String helpText(Char chr) {
        Rules rules = resolve(chr, nowInstant()).rules();
        String passCost = rules.passPrice() <= 0 ? "Free" : String.format(Locale.US, "%,d NX Cash", rules.passPrice());
        String catchupLine = rules.catchupEnabled()
                ? String.format(Locale.US, "- #bCatch-Up Pass:#k Enabled (%s per missed day)",
                        rules.catchupPrice() <= 0 ? "Free" : String.format("%,d NX Cash", rules.catchupPrice()))
                : "- #bCatch-Up Pass:#k Disabled";
        String expiryLine = rules.rewardExpiryDays() <= 0
                ? "- #bRewards:#k Permanent"
                : String.format(Locale.US, "- #bRewards:#k Expire %d day(s) after claiming", rules.rewardExpiryDays());
        return String.format(Locale.US,
                "#e<Burning Express>#n\r\n"
                        + "Defeat #b%,d#k monsters near your level each day and click #bAttend#k to advance (up to #b%d days#k).\r\n\r\n"
                        + "- #bEligibility:#k Lv. %d+ characters\r\n"
                        + "- #bFlame Pass:#k %s (unlocks all bonus slots retroactively)\r\n"
                        + "%s\r\n"
                        + "%s",
                rules.killsPerDay(), rules.maxDays(), rules.minLevel(), passCost, catchupLine, expiryLine);
    }

    /** Solo near-level monster kills advance daily progress using per-character batched writes. */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null || mob.isBoss()) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (credited.size() != 1) {
            return;
        }
        Char chr = credited.get(0);
        if (chr.getQuestManager() == null || !ChallengerMissions.isAlone(chr)
                || Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!ctx.progressionAllowed(chr)) {
            return;
        }
        String todayUtc = utcDay(now);
        long runId = ctx.run().id();
        BurningExpressPending pending = chr.getBurningExpressPending();
        if (pending.dateKey() == null || !todayUtc.equals(pending.dateKey()) || pending.runId() != runId) {
            if (pending.pendingKills() > 0) {
                flushPendingKills(chr, ctx, now);
            }
            if (!refreshSnapshot(chr, ctx, now)) {
                return;
            }
            pending = chr.getBurningExpressPending();
        }
        int killsPerDay = ctx.rules().killsPerDay();
        if (pending.completedToday() || pending.day() >= ctx.rules().maxDays()
                || (pending.knownKills() >= killsPerDay && pending.pendingKills() == 0)) {
            return;
        }
        Char.BurningExpressKillTick tick = chr.addBurningExpressPendingKill(runId, todayUtc, killsPerDay);
        if (tick.pendingKills() >= KILL_BATCH_SIZE || tick.totalKills() >= killsPerDay) {
            flushPendingKills(chr, ctx, now);
        } else {
            writeQuestExIfChanged(chr.getScriptManager(), RECORD_PROGRESS,
                    Map.of(KEY_KILL_COUNTER, String.valueOf(scaleGauge(tick.totalKills(), killsPerDay))));
        }
    }

    /** Persists any buffered Burning Express mob kills on this character to {@link BurningExpressStore}. */
    public static void flushPendingKills(Char chr) {
        if (chr == null) {
            return;
        }
        BurningExpressPending pending = chr.getBurningExpressPending();
        if (pending.pendingKills() <= 0) {
            return;
        }
        Instant now = nowInstant();
        flushPendingKills(chr, resolve(chr, now), now);
    }

    private static void flushPendingKills(Char chr, Context ctx, Instant now) {
        if (chr == null) {
            return;
        }
        BurningExpressPending pending = drainMatchingPending(chr, ctx);
        if (pending.pendingKills() <= 0 || chr.getAccount() == null) {
            return;
        }
        String todayUtc = utcDay(now);
        try {
            State next = store.addKill(ctx.run().id(), chr.getAccount().getId(), chr.getAccount().getWorldId(),
                    pending.dateKey(), todayUtc, pending.pendingKills(),
                    ctx.rules().killsPerDay(), ctx.rules().maxDays(), now.toEpochMilli());
            projectState(chr, ctx, next, now);
        } catch (SQLException e) {
            chr.restoreBurningExpressPending(pending.runId(), pending.dateKey(), pending.pendingKills());
            log.error("Burning Express: pending kill flush failed for char {}", chr.getId(), e);
        }
    }

    private static BurningExpressPending drainMatchingPending(Char chr, Context ctx) {
        BurningExpressPending drained = chr.drainBurningExpressPending();
        if (drained.pendingKills() <= 0) {
            return drained;
        }
        if (!ctx.claimsOpen() || chr.getAccount() == null || drained.runId() != ctx.run().id()) {
            return new BurningExpressPending(0L, null, 0, 0, 0, false);
        }
        return drained;
    }

    private static boolean refreshSnapshot(Char chr, Context ctx, Instant now) {
        try {
            State state = store.ensure(ctx.run().id(), chr.getAccount().getId(),
                    chr.getAccount().getWorldId(), now.toEpochMilli());
            projectState(chr, ctx, state, now);
            return true;
        } catch (SQLException e) {
            log.error("Burning Express: snapshot refresh failed for char {}", chr.getId(), e);
            return false;
        }
    }

    private static void attend(Char chr, Context ctx, Instant now) {
        if (!ctx.progressionAllowed(chr)) {
            chr.chatMessage("Daily attendance is only available while the event is active.");
            return;
        }
        flushPendingKills(chr, ctx, now);
        String todayUtc = utcDay(now);
        try {
            AttendResult res = store.attend(ctx.run().id(), chr.getAccount().getId(),
                    chr.getAccount().getWorldId(), todayUtc, ctx.rules().killsPerDay(),
                    ctx.rules().maxDays(), now.toEpochMilli());
            projectState(chr, ctx, res.state(), now);
            if (res.attended()) {
                chr.chatMessage("Burning Express attendance completed for Day " + res.state().day() + ".");
            } else {
                chr.chatMessage("Complete today's monster defeat goal before attending.");
            }
        } catch (SQLException e) {
            log.error("Burning Express: attend failed for char {}", chr.getId(), e);
            chr.chatMessage("Try again.");
        }
    }

    private static void buyPass(Char chr, Context ctx, Instant now) {
        flushPendingKills(chr, ctx, now);
        Account account = chr.getAccount();
        long runId = ctx.run().id();
        int accId = account.getId();
        int worldId = account.getWorldId();
        long nowMs = now.toEpochMilli();
        int price = ctx.rules().passPrice();

        synchronized (account) {
            State current;
            try {
                current = store.ensure(runId, accId, worldId, nowMs);
            } catch (SQLException e) {
                log.error("Burning Express: buyPass ensure failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            }
            if (!ctx.progressionOpen() && (!ctx.claimsOpen() || current.day() <= 0)) {
                chr.chatMessage("You need at least Day 1 completed to buy the Flame Pass during the claim period.");
                return;
            }
            if (current.passBought()) {
                projectState(chr, ctx, current, now);
                chr.chatMessage("Flame Pass is already active.");
                return;
            }
            if (!hasCash(account, price)) {
                chr.chatMessage(String.format(Locale.US, "The Flame Pass costs %,d Cash. You have %,d.",
                        price, availableCash(account)));
                return;
            }
            BuyPassResult res;
            try {
                res = store.buyPass(runId, accId, worldId, nowMs);
            } catch (SQLException e) {
                log.error("Burning Express: buyPass failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            }
            if (!res.bought()) {
                projectState(chr, ctx, res.state(), now);
                chr.chatMessage("Flame Pass is already active.");
                return;
            }
            if (price > 0 && !deductCash(chr, price)) {
                log.error("Burning Express: buyPass cash deduction failed unexpectedly for char {}", chr.getId());
                return;
            }
            projectState(chr, ctx, res.state(), now);
            chr.chatMessage(price <= 0 ? "Flame Pass activated for free!"
                    : String.format(Locale.US, "Flame Pass activated for %,d Cash!", price));
        }
    }

    private static void catchupPass(Char chr, Context ctx, Instant now) {
        if (!ctx.rules().catchupEnabled()) {
            chr.chatMessage("Burning Express catch-up is not enabled for this run.");
            return;
        }
        if (!ctx.progressionAllowed(chr)) {
            chr.chatMessage("Burning Express catch-up is only available while the event is active.");
            return;
        }
        flushPendingKills(chr, ctx, now);
        Account account = chr.getAccount();
        long runId = ctx.run().id();
        int accId = account.getId();
        int worldId = account.getWorldId();
        long nowMs = now.toEpochMilli();
        int maxDays = ctx.rules().maxDays();
        int elapsed = elapsedFullUtcDays(ctx.run(), now);
        int price = ctx.rules().catchupPrice();

        synchronized (account) {
            State current;
            try {
                current = store.ensure(runId, accId, worldId, nowMs);
            } catch (SQLException e) {
                log.error("Burning Express: catchup ensure failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            }
            if (current.day() >= maxDays) {
                projectState(chr, ctx, current, now);
                chr.chatMessage("All Burning Express days are already complete.");
                return;
            }
            if (computePassCount(ctx, current.day(), now) <= 0) {
                projectState(chr, ctx, current, now);
                chr.chatMessage("No missed Burning Express days are available for catch-up.");
                return;
            }
            if (!hasCash(account, price)) {
                chr.chatMessage(String.format(Locale.US, "Catch-up costs %,d Cash. You have %,d.",
                        price, availableCash(account)));
                return;
            }
            CatchupResult res;
            try {
                res = store.catchupPass(runId, accId, worldId, elapsed, maxDays, nowMs);
            } catch (SQLException e) {
                log.error("Burning Express: catchupPass failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            }
            if (!res.caughtUp()) {
                projectState(chr, ctx, res.state(), now);
                chr.chatMessage("No missed Burning Express days are available for catch-up.");
                return;
            }
            if (price > 0 && !deductCash(chr, price)) {
                log.error("Burning Express: catchupPass cash deduction failed unexpectedly for char {}", chr.getId());
                return;
            }
            projectState(chr, ctx, res.state(), now);
            chr.chatMessage(price <= 0
                    ? "Caught up to Burning Express Day " + res.state().day() + " for free!"
                    : String.format(Locale.US, "Caught up to Burning Express Day %d for %,d Cash!",
                    res.state().day(), price));
        }
    }

    private static void claim(Char chr, Context ctx, Instant now, ExpressTrack track, int slotDay) {
        if (slotDay < BurningExpressStore.MIN_DAY || slotDay > ctx.rules().maxDays()) {
            return;
        }
        flushPendingKills(chr, ctx, now);
        Reward base = findReward(track == ExpressTrack.SPECIAL ? TRACK_SPECIAL : TRACK_GENERAL, slotDay);
        if (base == null) {
            return;
        }
        ResolvedReward resolved = resolveReward(ctx, base);
        try {
            ClaimResult res = store.claimSlot(ctx.run().id(), chr.getAccount().getId(),
                    chr.getAccount().getWorldId(), track, slotDay, now.toEpochMilli());
            if (!res.claimed()) {
                chr.chatMessage(track == ExpressTrack.SPECIAL && !res.state().passBought()
                        ? "Purchase the Flame Pass to claim bonus rewards."
                        : "Burning Express reward unavailable: not unlocked yet or already claimed.");
                projectState(chr, ctx, res.state(), now);
                return;
            }
            projectState(chr, ctx, res.state(), now);
            giveReward(chr, resolved, ctx.rules().rewardExpiryDays(), now, claimReason(base));
        } catch (SQLException e) {
            log.error("Burning Express: claimSlot failed for char {} slot {}:{}", chr.getId(), track, slotDay, e);
            chr.chatMessage("Try again.");
        }
    }

    private static Reward findReward(String track, int day) {
        for (Reward r : REWARDS.get()) {
            if (r.track().equals(track) && r.day() == day) {
                return r;
            }
        }
        return null;
    }

    private static String claimReason(Reward reward) {
        return String.format("Burning Express Day %d %sreward", reward.day(),
                TRACK_SPECIAL.equals(reward.track()) ? "Flame Pass " : "");
    }

    private static ResolvedReward resolveReward(Context ctx, Reward base) {
        if (ctx.profile() != null) {
            String key = SLOT_PREFIX + base.track() + ":" + base.day();
            RunRewards.RewardValue override = ctx.profile().overrides().rewards().get(key);
            if (override != null) {
                return new ResolvedReward(override.item(), override.count(), override.symbolLevel());
            }
        }
        return new ResolvedReward(base.item(), base.count(), 0);
    }

    private static void giveReward(Char chr, ResolvedReward reward, int rewardExpiryDays, Instant now, String reason) {
        if (reward.count() <= 0) {
            return;
        }
        Item copy = ItemData.getItemDeepCopy(reward.item());
        if (copy == null) {
            log.error("Burning Express: reward item {} missing from item data ({})", reward.item(), reason);
            return;
        }
        if (rewardExpiryDays <= 0 && reward.symbolLevel() <= 0) {
            EventGifts.give(chr, reward.item(), reward.count(), reason);
            return;
        }
        if (!ItemConstants.isEquip(reward.item())) {
            copy.setQuantity(reward.count());
        }
        if (reward.symbolLevel() > 0 && copy instanceof Equip symbol) {
            symbol.initSymbolStats(reward.symbolLevel(), SYMBOL_START_EXP, chr.getJob());
        }
        if (rewardExpiryDays > 0) {
            copy.setDateExpire(FileTime.fromEpochMillis(now.plus(Duration.ofDays(rewardExpiryDays)).toEpochMilli()));
        }
        if (chr.canHold(List.of(copy))) {
            chr.addItemToInventory(copy);
            chr.chatMessage(String.format("You received a reward: %s.", reason));
            return;
        }
        if (chr.addItemGift(copy, reason)) {
            chr.checkFirstEnterReward();
            chr.chatMessage(String.format("Your inventory is full, so your reward (%s) went to your gift box.", reason));
        } else {
            log.error("Burning Express: gift box failed to save reward {} for character {}", reward.item(), chr.getId());
        }
    }

    private static void projectState(Char chr, Context ctx, State s, Instant now) {
        String todayUtc = utcDay(now);
        boolean completedToday = todayUtc.equals(s.completeDate());
        int rawKillsToday = todayUtc.equals(s.killsDate()) ? s.kills() : 0;
        chr.syncBurningExpressSnapshot(ctx.run().id(), todayUtc, rawKillsToday, s.day(), completedToday);

        ScriptManagerImpl sm = chr.getScriptManager();
        if (sm == null) {
            return;
        }
        int gauge = scaleGauge(rawKillsToday, ctx.rules().killsPerDay());
        writeQuestExIfChanged(sm, RECORD_PROGRESS, Map.of(KEY_KILL_COUNTER, String.valueOf(gauge)));

        Map<String, String> stateMap = new LinkedHashMap<>();
        stateMap.put(KEY_COMPLETE, completedToday ? "1" : "0");
        stateMap.put(KEY_DAY, String.valueOf(s.day()));
        stateMap.put(KEY_BUY, s.passBought() ? "1" : "0");
        stateMap.put(KEY_PASS_COUNT, String.valueOf(computePassCount(ctx, s.day(), now)));
        stateMap.put(KEY_SCROLL_POS, "0");
        writeQuestExIfChanged(sm, RECORD_STATE, stateMap);

        Map<String, String> claimsMap = new LinkedHashMap<>();
        int effectiveMax = ctx.rules().maxDays();
        for (int slotDay = 1; slotDay <= DAYS; slotDay++) {
            boolean unlocked = slotDay <= s.day() && slotDay <= effectiveMax;
            String genVal = s.isClaimed(ExpressTrack.GENERAL, slotDay) ? "2" : (unlocked ? "1" : "0");
            String specVal = s.isClaimed(ExpressTrack.SPECIAL, slotDay) ? "2"
                    : (unlocked && s.passBought() ? "1" : "0");
            claimsMap.put(String.valueOf(slotDay), genVal);
            claimsMap.put(String.valueOf(DAYS + slotDay), specVal);
        }
        writeQuestExIfChanged(sm, RECORD_CLAIMS, claimsMap);
    }

    static int scaleGauge(int kills, int killsPerDay) {
        if (kills <= 0 || killsPerDay <= 0) {
            return 0;
        }
        if (kills >= killsPerDay) {
            return GAUGE_MAX;
        }
        if (killsPerDay == GAUGE_MAX) {
            return kills;
        }
        return (int) ((long) kills * GAUGE_MAX / killsPerDay);
    }

    private static int elapsedFullUtcDays(BurningEventRun run, Instant now) {
        LocalDate startUtc = LocalDate.ofInstant(run.config().start(), ZoneOffset.UTC);
        LocalDate todayUtc = LocalDate.ofInstant(now, ZoneOffset.UTC);
        long days = ChronoUnit.DAYS.between(startUtc, todayUtc);
        return days <= 0 ? 0 : (days > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) days);
    }

    private static int computePassCount(Context ctx, int day, Instant now) {
        if (!ctx.rules().catchupEnabled() || !ctx.progressionOpen()) {
            return 0;
        }
        int elapsed = elapsedFullUtcDays(ctx.run(), now);
        int maxRemaining = Math.max(0, ctx.rules().maxDays() - day);
        return Math.clamp(elapsed - day, 0, maxRemaining);
    }

    private static EventList.Entry buildEventListEntry(BurningEventRun run, Rules rules, int worldId) {
        DateTimeFormatter clientDate = ENTRY_DATE.withZone(FileTime.clientZone());
        String from = clientDate.format(run.config().start());
        Instant progEnd = run.progressionEnd();
        Instant claimEnd = run.config().claimDeadline();
        boolean hasClaimWindow = claimEnd.isAfter(progEnd);
        Instant visibleEnd = hasClaimWindow ? claimEnd : progEnd;
        String period = UNTIL_PREFIX + UNTIL.format(progEnd) + UNTIL_SUFFIX
                + (hasClaimWindow ? CLAIM_PERIOD_PREFIX + UNTIL_PREFIX + UNTIL.format(claimEnd) + UNTIL_SUFFIX : "");
        String eligibility = "Lv. " + rules.minLevel() + "+ characters or Lv. " + rules.minLevel()
                + "+ Zero characters that have completed Story Quest Act 2";
        byte[] emptyCond = EventListConditions.encode("");
        byte[][] states = {emptyCond, emptyCond, emptyCond};
        return new EventList.Entry(
                EVENT_CATEGORY,
                EVENT_ID,
                EVENT_TITLE,
                EVENT_DESC,
                eligibility,
                period,
                from,
                clientDate.format(visibleEnd),
                from,
                "",
                new EventList.Action(EventList.ActionKind.NONE, ""),
                new EventList.Action(EventList.ActionKind.NONE, ""),
                new boolean[]{false, false, false},
                WINDOW,
                EVENT_ICON,
                EVENT_BACKGROUND,
                "",
                rules.minLevel(),
                new int[0],
                new int[0],
                new int[]{worldId},
                EventListConditions.encode("{\"expr\":[17,\"!=\",100]}"),
                states,
                emptyCond,
                new int[0],
                new boolean[]{true, false},
                0,
                new EventList.Click(EventList.ClickKind.UI, WINDOW));
    }

    private static long availableCash(Account account) {
        return (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
    }

    private static boolean hasCash(Account account, int cost) {
        return cost <= 0 || availableCash(account) >= cost;
    }

    private static boolean deductCash(Char chr, int cost) {
        if (cost <= 0) {
            return true;
        }
        Account account = chr.getAccount();
        if (account == null) {
            return false;
        }
        int prepaid = Math.max(0, account.getNxPrepaid());
        int credit = Math.max(0, account.getNxCredit());
        boolean prepaidFirst = ServerFeatures.forAccount(account)
                .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID);
        int fromPrepaid = prepaidFirst ? Math.min(cost, prepaid) : Math.max(0, cost - credit);
        int fromCredit = cost - fromPrepaid;
        if (fromPrepaid > prepaid || fromCredit > credit) {
            return false;
        }
        account.setNxPrepaid(prepaid - fromPrepaid);
        account.setNxCredit(credit - fromCredit);
        if (chr.getUser() != null) {
            chr.write(CCashShop.queryCashResult(chr));
        }
        return true;
    }

    private static void writeQuestExIfChanged(ScriptManagerImpl sm, int recordId, Map<String, String> values) {
        Map<String, String> diff = new LinkedHashMap<>();
        for (var e : values.entrySet()) {
            String cur = sm.getQRValue(recordId, e.getKey());
            if (!e.getValue().equals(cur)) {
                diff.put(e.getKey(), e.getValue());
            }
        }
        if (!diff.isEmpty()) {
            sm.setQuestEx(recordId, diff);
        }
    }

    private static void resend(Char chr, int record) {
        String value = chr.getScriptManager().getQRValue(record);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(record, value, true);
        }
    }
}
