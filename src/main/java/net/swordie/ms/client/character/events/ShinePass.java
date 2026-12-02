package net.swordie.ms.client.character.events;

import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.AccountCash;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.Char.ShinePassTimeGiftSession;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.events.ShinePassStore.ActivateResult;
import net.swordie.ms.client.character.events.ShinePassStore.ClaimResult;
import net.swordie.ms.client.character.events.ShinePassStore.SlotTrack;
import net.swordie.ms.client.character.events.ShinePassStore.State;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.connection.packet.ShinePassPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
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
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Shine Pass (Event List category 5, entry 90, windows 140080 and 140081;
 * UI.wz/UIWindowGL.img/ErelLight_Pass and ErelLight_premiumTimeGift).
 *
 * <p>Uses {@code ShinePassPacket} (2886), {@code In 1332}, QuestEx records {@code 600541..600543}, and
 * {@link ShinePassStore} keyed by {@code (run_id, account_id, world_id)}.
 */
public final class ShinePass {

    private static final Logger log = LogManager.getLogger(ShinePass.class);

    public static final int UI_MAIN = 140080;
    public static final int UI_TIME_GIFT = 140081;
    public static final int PASS_INDEX = ShinePassPacket.TYPE_SHINE_PASS;
    public static final int INIT_SUBTYPE = 2;

    public static final int EVENT_CATEGORY = 5;
    public static final int EVENT_ID = 90;
    public static final int ADMIN_NPC = 9010000;
    public static final String HELP_SCRIPT = "eventlist/shinePass";
    public static final String REFUSAL_SCRIPT = "eventlist/shinePassRefusal";
    private static final byte DIALOG_SPEAKER_TYPE = 3;
    private static final int DIALOG_PARAM = 4;

    public static final int RECORD_PROGRESS = ShinePassPacket.QUEST_PROGRESS_ID;
    public static final int RECORD_LEVEL_REWARDS = ShinePassPacket.QUEST_LEVEL_REWARDS_ID;
    public static final int RECORD_PASS_COMPLETE_TIME = ShinePassPacket.QUEST_PASS_COMPLETE_TIME_ID;
    public static final int RECORD_FASHION_REWARDS = ShinePassPacket.QUEST_FASHION_REWARDS_ID;

    public static final int BUTTON_HELP = 1001;
    public static final int BUTTON_PASS_BONUS_1 = 1011;
    public static final int BUTTON_PASS_BONUS_2 = 1012;
    public static final int BUTTON_BUY_PREMIUM = 1021;
    public static final int BUTTON_BUY_FASHION = 1022;
    public static final int BUTTON_NORMAL_BASE = 2000;
    public static final int BUTTON_PREMIUM_BASE = 2015;
    public static final int BUTTON_COMPLETE_BASE = 3000;
    public static final int BUTTON_FASHION_BASE = 4000;
    public static final int BUTTON_TIME_GIFT_BASE = 3001;

    public static final Instant SENTINEL_START = Instant.parse("2020-01-01T00:00:00Z");
    public static final String SENTINEL_LT_PAUSED = "20200101000000";

    private static final int[] MILESTONE_LEVELS = {
            1, 30, 100, 150, 200, 210, 220, 225, 230, 235, 240, 245, 250, 255, 260
    };
    private static final int COMPLETE_GROUP_SIZE = 3;
    private static final int COMPLETE_LV_1 = 200;
    private static final int COMPLETE_LV_2 = 235;
    private static final int COMPLETE_LV_3 = 260;

    private static final String EVENT_OPEN_SCRIPT = "shinePass_openUI";

    private static final int DEFAULT_PREMIUM_PRICE = 35_000;
    private static final int DEFAULT_FASHION_PRICE = 20_000;
    private static final int DEFAULT_BONUS_EXP_PCT = 50;
    private static final int DEFAULT_BONUS_DROP_PCT = 10;
    private static final int DEFAULT_DAILY_CAP_MIN = 300;
    private static final int DEFAULT_HOURS_1 = 25;
    private static final int DEFAULT_HOURS_2 = 50;
    private static final int DEFAULT_HOURS_3 = 75;
    private static final int DEFAULT_HOURS_4 = 100;
    private static final int DEFAULT_EXPIRY_DAYS = 0;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final int SECONDS_PER_HOUR = 3600;
    private static final int SYMBOL_START_EXP = 1;
    private static final int LEVEL_MILESTONE_COUNT = ShinePassPacket.DEFAULT_LEVEL_COUNT;
    private static final int COMPLETE_COUNT = ShinePassPacket.DEFAULT_COMPLETE_COUNT;
    private static final int FASHION_COUNT = ShinePassPacket.DEFAULT_FASHION_COUNT;
    private static final int TIME_GIFT_COUNT = ShinePassPacket.DEFAULT_TIME_GIFT_COUNT;

    private static final String KEY_START = "start";
    private static final String KEY_FIRST_START = "firstStart";
    private static final String KEY_LEVEL = "level";
    private static final String KEY_GAUGE = "gauge";
    private static final String KEY_AT = "AT";
    private static final String KEY_TT = "TT";
    private static final String KEY_LT = "LT";
    private static final String KEY_P_PASS = "pPass";
    private static final String KEY_F_PASS = "fPass";
    private static final String FLAG_LOCKED = "0";
    private static final String FLAG_CLAIMABLE = "1";
    private static final String FLAG_CLAIMED = "2";
    private static final String EVENT_TITLE = "Shine Pass";
    private static final String EVENT_DESC = "Reach level milestones with Erel Light to earn rewards!\\n"
            + "Unlock the Premium Pass for hunting bonuses, Time Gift rewards, and extra milestone gifts.";
    private static final String EVENT_ICON = "UI/UIEventList/icon/221";
    private static final String EVENT_BACKGROUND = "UI/UIEventList/backgrnd/98";
    private static final DateTimeFormatter ENTRY_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm", Locale.ROOT);
    private static final DateTimeFormatter UNTIL = DateTimeFormatter.ofPattern("MM/dd/yyyy (EEE) hh:mm a", Locale.US)
            .withZone(ZoneOffset.UTC);
    private static final String UNTIL_PREFIX = "Until ";
    private static final String UNTIL_SUFFIX = " UTC";
    private static final String CLAIM_PERIOD_PREFIX = "\\n[Claim Period] ";

    /** Dynamic Event List 5/90 injector registered with {@link RunEntries}. */
    public static final RunEntries.Injector EVENT_LIST_INJECTOR = new RunEntries.Injector() {
        @Override
        public List<EventList.Entry> entries(RunEntries.Runs runs, Char chr, int category, Instant now) {
            if (category != EVENT_CATEGORY || chr == null || chr.getAccount() == null) {
                return List.of();
            }
            Context ctx = resolve(chr, runs, now);
            if (!ctx.claimsOpen()) {
                return List.of();
            }
            return List.of(buildEventListEntry(ctx, chr.getAccount().getWorldId()));
        }

        @Override
        public boolean onClick(RunEntries.Runs runs, Char chr, int category, int id, boolean participate, Instant now) {
            if (category != EVENT_CATEGORY || id != EVENT_ID || chr == null || chr.getAccount() == null) {
                return false;
            }
            Context ctx = resolve(chr, runs, now);
            if (!ctx.claimsOpen()) {
                return false;
            }
            openUi(chr, runs);
            return true;
        }
    };

    /** A shipped reward row loaded from {@code resources/data/shine-pass-272.tsv}. */
    public record Reward(SlotTrack track, int slot, String slotKey, int index, int item, int count) {
    }

    private record ResolvedReward(int item, int count, int symbolLevel) {
    }

    private record Rules(
            boolean allowSia,
            boolean newCharactersOnly,
            int premiumPassPrice,
            int fashionPassPrice,
            boolean fashionDailyUnlock,
            int bonusExpPct,
            int bonusDropPct,
            boolean reviveInPlace,
            int dailyTimeCapMinutes,
            List<Integer> timeGiftHours,
            int rewardExpiryDays) {

        static final Rules DEFAULTS = new Rules(false, false, DEFAULT_PREMIUM_PRICE, DEFAULT_FASHION_PRICE, true,
                DEFAULT_BONUS_EXP_PCT, DEFAULT_BONUS_DROP_PCT, true, DEFAULT_DAILY_CAP_MIN,
                List.of(DEFAULT_HOURS_1, DEFAULT_HOURS_2, DEFAULT_HOURS_3, DEFAULT_HOURS_4), DEFAULT_EXPIRY_DAYS);

        static Rules of(BurningEventData profile) {
            if (profile == null) {
                return DEFAULTS;
            }
            int h1 = Math.max(1, ruleInt(profile, EventSettings.SHINE_TIME_GIFT_HOURS_1, DEFAULT_HOURS_1));
            int h2 = Math.max(h1 + 1, ruleInt(profile, EventSettings.SHINE_TIME_GIFT_HOURS_2, DEFAULT_HOURS_2));
            int h3 = Math.max(h2 + 1, ruleInt(profile, EventSettings.SHINE_TIME_GIFT_HOURS_3, DEFAULT_HOURS_3));
            int h4 = Math.max(h3 + 1, ruleInt(profile, EventSettings.SHINE_TIME_GIFT_HOURS_4, DEFAULT_HOURS_4));
            return new Rules(
                    EventSetting.ON.equals(ruleStr(profile, EventSettings.SHINE_ALLOW_SIA, EventSetting.OFF)),
                    EventSetting.ON.equals(ruleStr(profile, EventSettings.SHINE_NEW_CHARACTERS_ONLY, EventSetting.OFF)),
                    Math.max(0, ruleInt(profile, EventSettings.SHINE_PREMIUM_PASS_PRICE, DEFAULT_PREMIUM_PRICE)),
                    Math.max(0, ruleInt(profile, EventSettings.SHINE_FASHION_PASS_PRICE, DEFAULT_FASHION_PRICE)),
                    EventSetting.ON.equals(ruleStr(profile, EventSettings.SHINE_FASHION_DAILY_UNLOCK, EventSetting.ON)),
                    Math.max(0, ruleInt(profile, EventSettings.SHINE_BONUS_EXP_PCT, DEFAULT_BONUS_EXP_PCT)),
                    Math.max(0, ruleInt(profile, EventSettings.SHINE_BONUS_DROP_PCT, DEFAULT_BONUS_DROP_PCT)),
                    EventSetting.ON.equals(ruleStr(profile, EventSettings.SHINE_REVIVE_IN_PLACE, EventSetting.ON)),
                    Math.max(1, ruleInt(profile, EventSettings.SHINE_DAILY_TIME_CAP_MINUTES, DEFAULT_DAILY_CAP_MIN)),
                    List.of(h1, h2, h3, h4),
                    Math.max(0, ruleInt(profile, EventSettings.SHINE_REWARD_EXPIRY_DAYS, DEFAULT_EXPIRY_DAYS)));
        }

        int dailyTimeCapSec() {
            return dailyTimeCapMinutes * SECONDS_PER_MINUTE;
        }

        long timeGiftThresholdSec(int slot) {
            return (long) timeGiftHours.get(slot) * SECONDS_PER_HOUR;
        }

        List<Long> timeGiftThresholdsSec() {
            return timeGiftHours.stream().map(h -> (long) h * SECONDS_PER_HOUR).toList();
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
    }

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("shine-pass-272", ShinePass::loadRewards);
    private static volatile ShinePassStore store = new ShinePassStore();
    private static volatile RunEntries.Runs runsOverride;
    private static final AtomicLong storeEpoch = new AtomicLong(1L);

    private ShinePass() {
    }

    private static List<Reward> loadRewards(DataTable table) {
        return table.rows().stream().map(row -> {
            String slotKey = row.str("slot_key").trim();
            int colon = slotKey.lastIndexOf(':');
            int slot = Integer.parseInt(slotKey.substring(colon + 1));
            SlotTrack track = switch (row.str("group").trim()) {
                case "premium" -> SlotTrack.PREMIUM;
                case "complete" -> SlotTrack.COMPLETE;
                case "fashion" -> SlotTrack.FASHION;
                case "time" -> SlotTrack.TIME;
                default -> SlotTrack.NORMAL;
            };
            return new Reward(track, slot, slotKey, row.i("index"), row.i("item_id"), row.i("count"));
        }).toList();
    }

    /** @return all 57 shipped Shine Pass rewards in slot order */
    public static List<Reward> shippedRewards() {
        return REWARDS.get();
    }

    /** Installs a store instance (returns the previous one); tests use an in-memory double here. */
    public static ShinePassStore useStore(ShinePassStore replacement) {
        ShinePassStore previous = store;
        store = replacement == null ? new ShinePassStore() : replacement;
        storeEpoch.incrementAndGet();
        return previous;
    }

    static RunEntries.Runs useRuns(RunEntries.Runs replacement) {
        RunEntries.Runs previous = runsOverride;
        runsOverride = replacement;
        return previous;
    }

    private static RunEntries.Runs defaultRuns() {
        return runsOverride != null ? runsOverride : RunEntries.SERVER;
    }

    private static Instant nowInstant() {
        return ResetClock.now().toInstant();
    }

    private static String utcDay(Instant instant) {
        return LocalDate.ofInstant(instant, ZoneOffset.UTC).toString();
    }

    private static Context resolve(Char chr, RunEntries.Runs runs, Instant now) {
        if (chr == null || chr.getAccount() == null) {
            return new Context(null, null, Rules.DEFAULTS, RunPhase.ENDED);
        }
        Optional<BurningEventRun> open = runs.holding(chr.getAccount().getWorldId(), Track.SHINE_PASS, now)
                .filter(r -> r.phase(now).claimsOpen());
        if (open.isEmpty()) {
            return new Context(null, null, Rules.DEFAULTS, RunPhase.ENDED);
        }
        BurningEventRun run = open.get();
        BurningEventData profile = runs.profile(run);
        return new Context(run, profile, Rules.of(profile), run.phase(now));
    }

    private static Context contextForRun(BurningEventRun run, RunEntries.Runs runs, Instant now) {
        if (run == null) {
            return new Context(null, null, Rules.DEFAULTS, RunPhase.ENDED);
        }
        BurningEventData profile = runs.profile(run);
        return new Context(run, profile, Rules.of(profile), run.phase(now));
    }

    /** @return whether this job ID belongs to Erel Light, or Sia Astelle when {@code allowSia} is enabled */
    public static boolean isEligibleJob(int jobId, boolean allowSia) {
        return JobConstants.isErelLight(jobId) || (allowSia && JobConstants.isSiaAstelle(jobId));
    }

    private static boolean isEligibleCharacter(Char chr, Context ctx) {
        if (chr == null || chr.getAccount() == null || !ctx.claimsOpen()) {
            return false;
        }
        if (!isEligibleJob(chr.getJob(), ctx.rules().allowSia())) {
            return false;
        }
        return !ctx.rules().newCharactersOnly() || createdAtOrAfterRunStart(chr, ctx.run());
    }

    private static boolean createdAtOrAfterRunStart(Char chr, BurningEventRun run) {
        if (chr.getAvatarData() == null || chr.getAvatarData().getCharacterStat() == null) {
            return false;
        }
        FileTime created = chr.getAvatarData().getCharacterStat().getCreatedTime();
        if (created == null) {
            return false;
        }
        return created.toMillis() >= run.config().start().toEpochMilli();
    }

    /** @return whether this character is currently eligible for the active/claimable Shine Pass run */
    public static boolean eligible(Char chr) {
        return isEligibleCharacter(chr, resolve(chr, defaultRuns(), nowInstant()));
    }

    /** Channel entries and login send config packet {@code 2886}, sync {@code 600541..600543}, and manage Time Gift. */
    public static void sync(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return;
        }
        Instant now = nowInstant();
        flushTimeGift(chr, defaultRuns(), now);
        Context ctx = resolve(chr, defaultRuns(), now);
        sendConfig(chr, ctx);
        if (!isEligibleCharacter(chr, ctx)) {
            chr.clearShinePassCache();
            return;
        }
        syncContext(chr, ctx, now, true);
    }

    /** Warping onto a field updates Time Gift session state when eligible. */
    public static void onFieldEnter(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, defaultRuns(), now);
        if (!isEligibleCharacter(chr, ctx)) {
            pauseTimeGift(chr, now);
            return;
        }
        if (!isNormalTimeGiftField(chr)) {
            pauseTimeGift(chr, now);
            return;
        }
        if (chr.getShinePassTimeGiftSession() == null && hasActivePremiumPerk(chr, ctx)) {
            try {
                State state = store.load(ctx.run().id(), chr.getAccount().getId(), chr.getAccount().getWorldId())
                        .orElseGet(() -> State.empty(ctx.run().id(), chr.getAccount().getId(),
                                chr.getAccount().getWorldId(), now.toEpochMilli()));
                ensureTimeGiftSession(chr, ctx, state, now);
                projectState(chr, ctx, state, now);
            } catch (SQLException e) {
                log.error("Shine Pass: onFieldEnter sync failed for char {}", chr.getId(), e);
            }
        }
    }

    /** Opens UI {@code 140080} after flushing Time Gift, syncing {@code 600541..600543}, and sending {@code 2886}. */
    public static void openUi(Char chr) {
        openUi(chr, defaultRuns());
    }

    private static void openUi(Char chr, RunEntries.Runs runs) {
        if (chr == null || chr.getAccount() == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        flushTimeGift(chr, runs, now);
        Context ctx = resolve(chr, runs, now);
        sendConfig(chr, ctx);
        if (!ctx.claimsOpen()) {
            return;
        }
        String refusal = refusalReason(chr, ctx);
        if (refusal != null) {
            ScriptManagerImpl sm = chr.getScriptManager();
            if (sm != null && !chr.isTalkingToNpc()) {
                sm.startScript(ADMIN_NPC, REFUSAL_SCRIPT, ScriptType.Npc);
            } else {
                chr.chatMessage(refusal);
            }
            return;
        }
        syncContext(chr, ctx, now, false);
        chr.write(FieldPacket.openUI(UI_MAIN));
    }

    /** Handles {@code InHeader.SHINE_PASS_INIT_REQUEST} ({@code 1332}). */
    public static void handleInitRequest(Char chr, InPacket inPacket) {
        if (chr == null || inPacket == null || inPacket.getUnreadAmount() < Integer.BYTES * 2) {
            return;
        }
        int passIndex = inPacket.decodeInt();
        inPacket.decodeInt(); // subtype (client sends 2)
        int unread = inPacket.getUnreadAmount();
        if (unread > 0) {
            inPacket.decodeArr(unread);
        }
        handleInitRequest(chr, passIndex);
    }

    public static void handleInitRequest(Char chr, int passIndex) {
        if (chr == null || passIndex != PASS_INDEX || chr.getAccount() == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        flushTimeGift(chr, defaultRuns(), now);
        Context ctx = resolve(chr, defaultRuns(), now);
        sendConfig(chr, ctx);
        if (!isEligibleCharacter(chr, ctx)) {
            return;
        }
        try {
            int accId = chr.getAccount().getId();
            int worldId = chr.getAccount().getWorldId();
            long runId = ctx.run().id();
            State current = store.load(runId, accId, worldId)
                    .orElseGet(() -> State.empty(runId, accId, worldId, now.toEpochMilli()));
            if (!ctx.progressionOpen() && !current.started()) {
                chr.chatMessage("Shine Pass progression period has ended.");
                projectState(chr, ctx, current, now);
                return;
            }
            int levelForSync = ctx.progressionOpen() ? chr.getLevel() : current.maxLevel();
            State next = store.initOrSync(runId, accId, worldId, levelForSync, utcDay(now), now.toEpochMilli());
            chr.updateShinePassCache(runId, next.premiumActive(), storeEpoch.get());
            ensureTimeGiftSession(chr, ctx, next, now);
            projectState(chr, ctx, next, now);
        } catch (SQLException e) {
            log.error("Shine Pass: init failed for char {}", chr.getId(), e);
        }
    }

    /** Handles {@code UI_BUTTON_REQUEST} clicks inside windows {@code 140080} and {@code 140081}. */
    public static boolean onButton(Char chr, int ui, int button) {
        if ((ui != UI_MAIN && ui != UI_TIME_GIFT) || chr == null || chr.getAccount() == null
                || chr.getQuestManager() == null) {
            return false;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, defaultRuns(), now);
        if (!isEligibleCharacter(chr, ctx)) {
            return true;
        }
        if (ui == UI_TIME_GIFT) {
            int timeSlot = button - BUTTON_TIME_GIFT_BASE;
            if (SlotTrack.TIME.contains(timeSlot)) {
                claimSlot(chr, ctx, now, SlotTrack.TIME, timeSlot);
            }
            return true;
        }
        if (button == BUTTON_HELP) {
            ScriptManagerImpl sm = chr.getScriptManager();
            if (sm != null) {
                sm.startScript(ADMIN_NPC, HELP_SCRIPT, ScriptType.Npc);
            }
            return true;
        }
        if (button == BUTTON_PASS_BONUS_1) {
            tellPassBonus(chr, ctx, now);
            return true;
        }
        if (button == BUTTON_PASS_BONUS_2) {
            flushTimeGift(chr, defaultRuns(), now);
            syncContext(chr, ctx, now, false);
            return true;
        }
        if (button == BUTTON_BUY_PREMIUM) {
            buyPremiumPass(chr, ctx, now);
            return true;
        }
        if (button == BUTTON_BUY_FASHION) {
            buyFashionPass(chr, ctx, now);
            return true;
        }
        if (button >= BUTTON_NORMAL_BASE && button <= BUTTON_NORMAL_BASE + LEVEL_MILESTONE_COUNT - 1) {
            claimSlot(chr, ctx, now, SlotTrack.NORMAL, button - BUTTON_NORMAL_BASE);
            return true;
        }
        if (button >= BUTTON_PREMIUM_BASE && button <= BUTTON_PREMIUM_BASE + LEVEL_MILESTONE_COUNT - 1) {
            claimSlot(chr, ctx, now, SlotTrack.PREMIUM, button - BUTTON_NORMAL_BASE);
            return true;
        }
        if (button >= BUTTON_COMPLETE_BASE && button <= BUTTON_COMPLETE_BASE + COMPLETE_COUNT - 1) {
            claimSlot(chr, ctx, now, SlotTrack.COMPLETE, SlotTrack.COMPLETE.minSlot() + (button - BUTTON_COMPLETE_BASE));
            return true;
        }
        if (button >= BUTTON_FASHION_BASE && button <= BUTTON_FASHION_BASE + FASHION_COUNT - 1) {
            claimSlot(chr, ctx, now, SlotTrack.FASHION, SlotTrack.FASHION.minSlot() + (button - BUTTON_FASHION_BASE));
            return true;
        }
        return true;
    }

    /** Updates Shine Pass level milestones when leveling up while progression is open. */
    public static void onLevelUp(Char chr, int startLevel, int level) {
        if (chr == null || chr.getAccount() == null || level <= startLevel) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, defaultRuns(), now);
        if (!ctx.progressionOpen() || !isEligibleCharacter(chr, ctx)) {
            return;
        }
        syncContext(chr, ctx, now, false);
    }

    /** Online UTC midnight rollover flushes elapsed Time Gift and refreshes daily Fashion unlocks and {@code TT}. */
    public static void onNewDay(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return;
        }
        Instant now = nowInstant();
        flushTimeGift(chr, defaultRuns(), now);
        Context ctx = resolve(chr, defaultRuns(), now);
        if (!isEligibleCharacter(chr, ctx)) {
            return;
        }
        syncContext(chr, ctx, now, false);
    }

    /** Pauses and flushes active Time Gift seconds (e.g. entering Cash Shop or Auction House). */
    public static void pauseTimeGift(Char chr) {
        pauseTimeGift(chr, nowInstant());
    }

    private static void pauseTimeGift(Char chr, Instant now) {
        if (chr == null) {
            return;
        }
        flushTimeGift(chr, defaultRuns(), now);
        Context ctx = resolve(chr, defaultRuns(), now);
        if (chr.getAccount() != null && isEligibleCharacter(chr, ctx) && chr.getQuestManager() != null) {
            try {
                State state = store.load(ctx.run().id(), chr.getAccount().getId(), chr.getAccount().getWorldId())
                        .orElseGet(() -> State.empty(ctx.run().id(), chr.getAccount().getId(),
                                chr.getAccount().getWorldId(), now.toEpochMilli()));
                projectState(chr, ctx, state, now);
            } catch (SQLException e) {
                log.error("Shine Pass: pauseTimeGift state projection failed for char {}", chr.getId(), e);
            }
        }
    }

    /** Flushes any buffered Time Gift session on logout. */
    public static void onLogout(Char chr) {
        flushTimeGift(chr);
        if (chr != null) {
            chr.clearShinePassCache();
        }
    }

    /** Flushes any in-memory Time Gift session on this character to {@link ShinePassStore}. */
    public static void flushTimeGift(Char chr) {
        if (chr == null) {
            return;
        }
        flushTimeGift(chr, defaultRuns(), nowInstant());
    }

    private static void flushTimeGift(Char chr, RunEntries.Runs runs, Instant now) {
        ShinePassTimeGiftSession session = chr.drainShinePassTimeGiftSession();
        if (session == null || chr.getAccount() == null || session.runId() <= 0 || session.startMs() <= 0) {
            return;
        }
        Optional<BurningEventRun> runOpt = findRun(runs, chr.getAccount().getWorldId(), session.runId(), now);
        if (runOpt.isEmpty()) {
            return;
        }
        Context ctx = contextForRun(runOpt.get(), runs, now);
        long effectiveEndMs = Math.min(now.toEpochMilli(), ctx.run().progressionEnd().toEpochMilli());
        if (effectiveEndMs <= session.startMs()) {
            return;
        }
        int accId = chr.getAccount().getId();
        int worldId = chr.getAccount().getWorldId();
        int dailyCapSec = ctx.rules().dailyTimeCapSec();
        long cursorMs = session.startMs();
        long endCommitMs = cursorMs;
        try {
            while (cursorMs < effectiveEndMs) {
                LocalDate sessionDay = LocalDate.ofInstant(Instant.ofEpochMilli(cursorMs), ZoneOffset.UTC);
                long nextMidnightMs = sessionDay.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();
                long segmentEndMs = Math.min(effectiveEndMs, nextMidnightMs);
                int deltaSec = (int) Math.min(Integer.MAX_VALUE, (segmentEndMs - cursorMs) / 1000L);
                String sessionDateStr = sessionDay.toString();
                String currentDateStr = segmentEndMs >= nextMidnightMs
                        ? sessionDay.plusDays(1).toString()
                        : sessionDateStr;
                if (deltaSec > 0 || !sessionDateStr.equals(currentDateStr)) {
                    store.addOnlineTime(session.runId(), accId, worldId, sessionDateStr, currentDateStr,
                            deltaSec, dailyCapSec, segmentEndMs);
                }
                endCommitMs = segmentEndMs;
                cursorMs = segmentEndMs;
            }
        } catch (SQLException e) {
            chr.restoreShinePassTimeGiftSession(session.runId(), utcDay(Instant.ofEpochMilli(endCommitMs)), endCommitMs);
            log.error("Shine Pass: failed flushing Time Gift for char {}", chr.getId(), e);
        }
    }

    private static Optional<BurningEventRun> findRun(RunEntries.Runs runs, int worldId, long runId, Instant now) {
        BurningEventService service = BurningEventService.get();
        if (service != null) {
            Optional<BurningEventRun> byId = service.run(runId);
            if (byId.isPresent()) {
                return byId;
            }
            for (BurningEventRun r : service.runs()) {
                if (r.id() == runId) {
                    return Optional.of(r);
                }
            }
        }
        return runs.holding(worldId, Track.SHINE_PASS, now).filter(r -> r.id() == runId);
    }

    /** Pushes updated {@code ShinePassPacket} ({@code 2886}) and state to online characters in these worlds. */
    public static void worldsChanged(Collection<Integer> worldIds) {
        if (worldIds == null || worldIds.isEmpty()) {
            return;
        }
        worldsChanged(worldIds, Server.getInstance().getAllOnlineCharacters());
    }

    static void worldsChanged(Collection<Integer> worldIds, Collection<Char> online) {
        if (worldIds == null || worldIds.isEmpty() || online == null) {
            return;
        }
        for (Char chr : online) {
            if (chr == null || chr.getAccount() == null || !worldIds.contains(chr.getAccount().getWorldId())) {
                continue;
            }
            try {
                sync(chr);
            } catch (RuntimeException e) {
                log.error("Shine Pass: failed pushing config update to char {}", chr.getName(), e);
            }
        }
    }

    /** Pushes updated {@code ShinePassPacket} ({@code 2886}) to online characters in runs whose phase changed. */
    public static void runPhasesChanged(List<BurningEventRun> changed) {
        if (changed == null || changed.isEmpty()) {
            return;
        }
        runPhasesChanged(changed, Server.getInstance().getAllOnlineCharacters());
    }

    static void runPhasesChanged(List<BurningEventRun> changed, Collection<Char> online) {
        if (changed == null || changed.isEmpty() || online == null) {
            return;
        }
        List<BurningEventRun> shineRuns = changed.stream().filter(r -> r.offers(Track.SHINE_PASS)).toList();
        if (shineRuns.isEmpty()) {
            return;
        }
        for (Char chr : online) {
            if (chr == null || chr.getAccount() == null
                    || shineRuns.stream().noneMatch(r -> r.includes(chr.getAccount().getWorldId()))) {
                continue;
            }
            try {
                sync(chr);
            } catch (RuntimeException e) {
                log.error("Shine Pass: failed syncing phase change to char {}", chr.getName(), e);
            }
        }
    }

    /** @return active Shine Pass EXP bonus percentage for {@code Char.addExpLocked}, or 0 when inactive */
    public static int bonusExpPct(Char chr) {
        Instant now = nowInstant();
        Context ctx = resolve(chr, defaultRuns(), now);
        return hasActivePremiumPerk(chr, ctx) ? ctx.rules().bonusExpPct() : 0;
    }

    /** @return active Shine Pass drop rate percentage for {@code BaseStat.dropR}, or 0 when inactive */
    public static int bonusDropPct(Char chr) {
        Instant now = nowInstant();
        Context ctx = resolve(chr, defaultRuns(), now);
        return hasActivePremiumPerk(chr, ctx) ? ctx.rules().bonusDropPct() : 0;
    }

    /** @return whether this character can revive in place for free on a normal non-boss field */
    public static boolean canReviveInPlace(Char chr) {
        if (!isNormalNonBossField(chr)) {
            return false;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, defaultRuns(), now);
        return ctx.rules().reviveInPlace() && hasActivePremiumPerk(chr, ctx);
    }

    private static boolean isNormalNonBossField(Char chr) {
        if (chr == null || chr.isInCashShop() || chr.isInAuctionHouse()
                || chr.getDeathCount() > 0 || chr.canReviveInBoss() || chr.getInstance() != null) {
            return false;
        }
        Field field = chr.getField();
        if (field == null || !field.isChannelField()
                || FieldConstants.isAlwaysRespawnInReturnMap(field.getId())
                || FieldConstants.isEventBlockField(field.getId())) {
            return false;
        }
        if (field.getInfo() != null && (FieldConstants.isBossWaitingRoom(field.getInfo())
                || field.getInfo().getTimeLimit() > 0)) {
            return false;
        }
        for (Mob mob : field.getMobs()) {
            if (mob.isBoss()) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasActivePremiumPerk(Char chr, Context ctx) {
        if (!ctx.progressionOpen() || !isEligibleCharacter(chr, ctx)) {
            return false;
        }
        long runId = ctx.run().id();
        long epoch = storeEpoch.get();
        Boolean cached = chr.getCachedShinePassPremium(runId, epoch);
        if (cached != null) {
            return cached;
        }
        try {
            boolean premium = store.load(runId, chr.getAccount().getId(), chr.getAccount().getWorldId())
                    .map(State::premiumActive)
                    .orElse(false);
            chr.updateShinePassCache(runId, premium, epoch);
            return premium;
        } catch (SQLException e) {
            log.error("Shine Pass: failed loading perk state for char {}", chr.getId(), e);
            return false;
        }
    }

    /**
     * @return null when this character is eligible for Shine Pass, otherwise a Maple Administrator dialog refusal
     * reason (closed run, ineligible job, or created before event start)
     */
    public static String refusalReason(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return "You cannot participate in the event right now.";
        }
        return refusalReason(chr, resolve(chr, defaultRuns(), nowInstant()));
    }

    private static String refusalReason(Char chr, Context ctx) {
        if (!ctx.claimsOpen()) {
            return "You cannot participate in the event right now.";
        }
        if (!isEligibleJob(chr.getJob(), ctx.rules().allowSia())) {
            String jobs = ctx.rules().allowSia()
                    ? "#bErel Light#k and #bSia Astelle#k"
                    : "#bErel Light#k";
            return "You cannot participate in the event.\r\n\r\nOnly " + jobs
                    + " characters can participate in Shine Pass.";
        }
        if (ctx.rules().newCharactersOnly() && !createdAtOrAfterRunStart(chr, ctx.run())) {
            return "You cannot participate in the event.\r\n\r\n"
                    + "Shine Pass is available only to characters created during the event.";
        }
        return null;
    }

    /** Maple Administrator refusal dialog called from {@code scripts/npc/eventlist/shinePassRefusal.py}. */
    public static void talkRefusal(ScriptManagerImpl sm, Char chr) {
        if (sm == null || chr == null) {
            return;
        }
        String reason = refusalReason(chr);
        if (reason == null) {
            return;
        }
        sm.setSpeakerType(DIALOG_SPEAKER_TYPE);
        sm.setParam(DIALOG_PARAM);
        sm.setInnerOverrideSpeakerTemplateID(ADMIN_NPC);
        sm.sendSayOkay(reason);
    }

    /** Maple Administrator help dialog called from {@code scripts/npc/eventlist/shinePass.py}. */
    public static void talkHelp(ScriptManagerImpl sm, Char chr) {
        if (sm == null || chr == null) {
            return;
        }
        sm.setSpeakerID(ADMIN_NPC);
        sm.sendSayOkay(helpText(chr));
    }

    /** Formats the help summary from the character's current Shine Pass run rules. */
    public static String helpText(Char chr) {
        Rules rules = resolve(chr, defaultRuns(), nowInstant()).rules();
        String premPrice = rules.premiumPassPrice() <= 0
                ? "Free"
                : String.format(Locale.US, "%,d NX Cash", rules.premiumPassPrice());
        String fashionPrice = rules.fashionPassPrice() <= 0
                ? "Free"
                : String.format(Locale.US, "%,d NX Cash", rules.fashionPassPrice());
        String siaLine = rules.allowSia() ? "Erel Light and Sia Astelle" : "Erel Light";
        String fashionMode = rules.fashionDailyUnlock() ? "1 reward per UTC day" : "All 14 unlocked immediately";
        String expiryLine = rules.rewardExpiryDays() <= 0
                ? "- #bRewards:#k Permanent"
                : String.format(Locale.US, "- #bRewards:#k Expire %d day(s) after claiming", rules.rewardExpiryDays());
        return String.format(Locale.US,
                "#e<Shine Pass>#n\r\n"
                        + "Level up with #b%s#k to unlock 15 milestone rewards and 3 Complete bonus tiers.\r\n\r\n"
                        + "- #bPremium Pass (%s):#k Unlocks Premium tier rewards, +%d%% EXP, +%d%% Drop Rate, "
                        + "%s, and Time Gift rewards (up to %d min/day; thresholds %d/%d/%d/%dh).\r\n"
                        + "- #bFashion Pass (%s):#k %s.\r\n"
                        + "%s",
                siaLine, premPrice, rules.bonusExpPct(), rules.bonusDropPct(),
                rules.reviveInPlace() ? "free in-place revive on normal fields" : "standard revive rules",
                rules.dailyTimeCapMinutes(), rules.timeGiftHours().get(0), rules.timeGiftHours().get(1),
                rules.timeGiftHours().get(2), rules.timeGiftHours().get(3),
                fashionPrice, fashionMode, expiryLine);
    }

    private static void tellPassBonus(Char chr, Context ctx, Instant now) {
        Rules rules = ctx.rules();
        boolean active = false;
        try {
            Optional<State> loaded = store.load(ctx.run().id(), chr.getAccount().getId(),
                    chr.getAccount().getWorldId());
            active = loaded.map(State::premiumActive).orElse(false) && ctx.progressionOpen();
        } catch (SQLException e) {
            log.error("Shine Pass: pass bonus lookup failed for char {}", chr.getId(), e);
        }
        String status = active ? "Active" : (ctx.progressionOpen() ? "Inactive (Requires Premium Pass)" : "Ended");
        chr.chatMessage(String.format(Locale.US,
                "[Shine Pass Bonus - %s] EXP +%d%% | Drop Rate +%d%% | Normal-field Revive in Place: %s",
                status, rules.bonusExpPct(), rules.bonusDropPct(), rules.reviveInPlace() ? "ON" : "OFF"));
    }

    private static void sendConfig(Char chr, Context ctx) {
        if (!isEligibleCharacter(chr, ctx)) {
            chr.write(ShinePassPacket.inactive());
            return;
        }
        Rules rules = ctx.rules();
        Instant start = rules.newCharactersOnly() ? ctx.run().config().start() : SENTINEL_START;
        Instant end = visibleEnd(ctx.run());
        ShinePassPacket.Config config = ShinePassPacket.Config.forShinePass(
                start, end, rules.dailyTimeCapSec(), rules.timeGiftThresholdsSec(),
                rules.bonusExpPct(), rules.bonusDropPct());
        chr.write(ShinePassPacket.config(config));
    }

    private static void syncContext(Char chr, Context ctx, Instant now, boolean resendAll) {
        try {
            int accId = chr.getAccount().getId();
            int worldId = chr.getAccount().getWorldId();
            long runId = ctx.run().id();
            Optional<State> existing = store.load(runId, accId, worldId);
            State state;
            if (existing.isEmpty()) {
                state = State.empty(runId, accId, worldId, now.toEpochMilli());
            } else if (ctx.progressionOpen()) {
                state = store.syncLevel(runId, accId, worldId, chr.getLevel(), utcDay(now), now.toEpochMilli());
            } else {
                state = existing.get();
            }
            chr.updateShinePassCache(runId, state.premiumActive(), storeEpoch.get());
            ensureTimeGiftSession(chr, ctx, state, now);
            projectState(chr, ctx, state, now);
            if (resendAll) {
                resend(chr, RECORD_PROGRESS);
                resend(chr, RECORD_LEVEL_REWARDS);
                resend(chr, RECORD_PASS_COMPLETE_TIME);
            }
        } catch (SQLException e) {
            log.error("Shine Pass: sync failed for char {}", chr.getId(), e);
        }
    }

    private static void ensureTimeGiftSession(Char chr, Context ctx, State state, Instant now) {
        if (!isTimeGiftLive(chr, ctx, state)) {
            chr.drainShinePassTimeGiftSession();
            return;
        }
        if (chr.getShinePassTimeGiftSession() == null || chr.getShinePassTimeGiftSession().runId() != ctx.run().id()) {
            chr.startShinePassTimeGift(ctx.run().id(), utcDay(now), now.toEpochMilli());
        }
    }

    private static boolean isTimeGiftLive(Char chr, Context ctx, State state) {
        return state != null && state.premiumActive() && ctx.progressionOpen()
                && isEligibleCharacter(chr, ctx) && isNormalTimeGiftField(chr);
    }

    private static boolean isNormalTimeGiftField(Char chr) {
        return chr != null && chr.getField() != null && !chr.isInCashShop()
                && !chr.isInAuctionHouse() && !chr.isChangingChannel();
    }

    private static void buyPremiumPass(Char chr, Context ctx, Instant now) {
        if (!ctx.progressionOpen()) {
            chr.chatMessage("Pass purchases are only available while the Shine Pass event period is active.");
            return;
        }
        Account account = chr.getAccount();
        long runId = ctx.run().id();
        int accId = account.getId();
        int worldId = account.getWorldId();
        long nowMs = now.toEpochMilli();
        int price = ctx.rules().premiumPassPrice();

        synchronized (account) {
            State current;
            try {
                current = store.ensure(runId, accId, worldId, nowMs);
            } catch (SQLException e) {
                log.error("Shine Pass: buyPremium ensure failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            }
            if (current.premiumActive()) {
                chr.updateShinePassCache(runId, true, storeEpoch.get());
                ensureTimeGiftSession(chr, ctx, current, now);
                projectState(chr, ctx, current, now);
                chr.chatMessage("Shine Pass Premium is already active.");
                return;
            }
            if (!AccountCash.has(account, price)) {
                chr.chatMessage(String.format(Locale.US, "Premium Pass costs %,d Cash. You have %,d.",
                        price, AccountCash.available(account)));
                return;
            }
            AccountCash.Deduction spent = AccountCash.deduct(account, price);
            if (spent == null) {
                log.error("Shine Pass: buyPremium cash deduction failed unexpectedly for char {}", chr.getId());
                return;
            }
            ActivateResult res;
            try {
                res = store.activatePremium(runId, accId, worldId, nowMs);
            } catch (SQLException e) {
                AccountCash.refund(account, spent);
                log.error("Shine Pass: activatePremium failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            } catch (RuntimeException e) {
                AccountCash.refund(account, spent);
                throw e;
            }
            if (!res.activated()) {
                AccountCash.refund(account, spent);
                chr.updateShinePassCache(runId, res.state().premiumActive(), storeEpoch.get());
                projectState(chr, ctx, res.state(), now);
                chr.chatMessage("Shine Pass Premium is already active.");
                return;
            }
            if (spent.total() > 0 && chr.getUser() != null) {
                chr.write(CCashShop.queryCashResult(chr));
            }
            chr.updateShinePassCache(runId, true, storeEpoch.get());
            ensureTimeGiftSession(chr, ctx, res.state(), now);
            projectState(chr, ctx, res.state(), now);
            chr.chatMessage(price <= 0 ? "Shine Pass Premium activated for free!"
                    : String.format(Locale.US, "Shine Pass Premium activated for %,d Cash!", price));
        }
    }

    private static void buyFashionPass(Char chr, Context ctx, Instant now) {
        if (!ctx.progressionOpen()) {
            chr.chatMessage("Pass purchases are only available while the Shine Pass event period is active.");
            return;
        }
        Account account = chr.getAccount();
        long runId = ctx.run().id();
        int accId = account.getId();
        int worldId = account.getWorldId();
        long nowMs = now.toEpochMilli();
        int price = ctx.rules().fashionPassPrice();
        String todayUtc = utcDay(now);

        synchronized (account) {
            State current;
            try {
                current = store.ensure(runId, accId, worldId, nowMs);
            } catch (SQLException e) {
                log.error("Shine Pass: buyFashion ensure failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            }
            if (current.fashionActive()) {
                projectState(chr, ctx, current, now);
                chr.chatMessage("Fashion Pass is already active.");
                return;
            }
            if (!AccountCash.has(account, price)) {
                chr.chatMessage(String.format(Locale.US, "Fashion Pass costs %,d Cash. You have %,d.",
                        price, AccountCash.available(account)));
                return;
            }
            AccountCash.Deduction spent = AccountCash.deduct(account, price);
            if (spent == null) {
                log.error("Shine Pass: buyFashion cash deduction failed unexpectedly for char {}", chr.getId());
                return;
            }
            ActivateResult res;
            try {
                res = store.activateFashion(runId, accId, worldId, todayUtc, nowMs);
            } catch (SQLException e) {
                AccountCash.refund(account, spent);
                log.error("Shine Pass: activateFashion failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                return;
            } catch (RuntimeException e) {
                AccountCash.refund(account, spent);
                throw e;
            }
            if (!res.activated()) {
                AccountCash.refund(account, spent);
                projectState(chr, ctx, res.state(), now);
                chr.chatMessage("Fashion Pass is already active.");
                return;
            }
            if (spent.total() > 0 && chr.getUser() != null) {
                chr.write(CCashShop.queryCashResult(chr));
            }
            projectState(chr, ctx, res.state(), now);
            chr.chatMessage(price <= 0 ? "Fashion Pass activated for free!"
                    : String.format(Locale.US, "Fashion Pass activated for %,d Cash!", price));
        }
    }

    private static void claimSlot(Char chr, Context ctx, Instant now, SlotTrack track, int slot) {
        if (!track.contains(slot)) {
            return;
        }
        if (track == SlotTrack.TIME) {
            flushTimeGift(chr, defaultRuns(), now);
        }
        Reward base = findReward(track, slot);
        if (base == null) {
            return;
        }
        ResolvedReward resolved = resolveReward(ctx, base);
        try {
            long runId = ctx.run().id();
            int accId = chr.getAccount().getId();
            int worldId = chr.getAccount().getWorldId();
            ClaimResult res = store.claimSlot(runId, accId, worldId, track, slot,
                    state -> isSlotUnlocked(ctx, state, track, slot, now), now.toEpochMilli());
            if (!res.claimed()) {
                if (track == SlotTrack.TIME) {
                    ensureTimeGiftSession(chr, ctx, res.state(), now);
                }
                projectState(chr, ctx, res.state(), now);
                chr.chatMessage("Shine Pass reward unavailable: requirements not met or already claimed.");
                return;
            }
            if (track == SlotTrack.TIME) {
                ensureTimeGiftSession(chr, ctx, res.state(), now);
            }
            projectState(chr, ctx, res.state(), now);
            giveReward(chr, resolved, ctx.rules().rewardExpiryDays(), now, claimReason(base));
        } catch (SQLException e) {
            log.error("Shine Pass: claimSlot failed for char {} slot {}:{}", chr.getId(), track, slot, e);
            chr.chatMessage("Try again.");
        }
    }

    private static boolean isSlotUnlocked(Context ctx, State state, SlotTrack track, int slot, Instant now) {
        if (state == null || !state.started()) {
            return false;
        }
        return switch (track) {
            case NORMAL -> state.maxLevel() >= MILESTONE_LEVELS[slot];
            case PREMIUM -> state.premiumActive() && state.maxLevel() >= MILESTONE_LEVELS[slot - SlotTrack.PREMIUM.minSlot()];
            case COMPLETE -> state.maxLevel() >= completeLevelForSlot(slot);
            case FASHION -> state.fashionActive() && isFashionSlotUnlocked(ctx, state, slot, now);
            case TIME -> state.premiumActive() && state.accumulatedSec() >= ctx.rules().timeGiftThresholdSec(slot);
        };
    }

    private static int completeLevelForSlot(int slot) {
        int group = (slot - SlotTrack.COMPLETE.minSlot()) / COMPLETE_GROUP_SIZE;
        return switch (group) {
            case 0 -> COMPLETE_LV_1;
            case 1 -> COMPLETE_LV_2;
            default -> COMPLETE_LV_3;
        };
    }

    private static boolean isFashionSlotUnlocked(Context ctx, State state, int slot, Instant now) {
        if (!state.fashionActive()) {
            return false;
        }
        int dayOffset = slot - SlotTrack.FASHION.minSlot();
        if (!ctx.rules().fashionDailyUnlock()) {
            return true;
        }
        String boughtDate = state.fashionBoughtDate();
        if (boughtDate == null || boughtDate.isEmpty()) {
            return false;
        }
        try {
            LocalDate bought = LocalDate.parse(boughtDate);
            Instant refInstant = now.isBefore(ctx.run().progressionEnd()) ? now : ctx.run().progressionEnd();
            LocalDate refDay = LocalDate.ofInstant(refInstant, ZoneOffset.UTC);
            long elapsedDays = Math.max(0L, ChronoUnit.DAYS.between(bought, refDay));
            int unlockedCount = (int) Math.clamp(1L + elapsedDays, 1L, FASHION_COUNT);
            return dayOffset < unlockedCount;
        } catch (DateTimeParseException e) {
            log.warn("Shine Pass: invalid fashion_bought_date '{}' on run {}", boughtDate, state.runId());
            return false;
        }
    }

    private static int unlockedMilestoneCount(int maxLevel) {
        int count = 0;
        for (int req : MILESTONE_LEVELS) {
            if (maxLevel >= req) {
                count++;
            }
        }
        return count;
    }

    private static Reward findReward(SlotTrack track, int slot) {
        for (Reward r : REWARDS.get()) {
            if (r.track() == track && r.slot() == slot) {
                return r;
            }
        }
        return null;
    }

    private static ResolvedReward resolveReward(Context ctx, Reward base) {
        if (ctx.profile() != null) {
            RunRewards.RewardValue override = ctx.profile().overrides().rewards().get(base.slotKey());
            if (override != null) {
                return new ResolvedReward(override.item(), override.count(), override.symbolLevel());
            }
        }
        return new ResolvedReward(base.item(), base.count(), 0);
    }

    private static String claimReason(Reward reward) {
        String trackName = switch (reward.track()) {
            case NORMAL -> "Normal";
            case PREMIUM -> "Premium";
            case COMPLETE -> "Complete";
            case FASHION -> "Fashion";
            case TIME -> "Time Gift";
        };
        return String.format("Shine Pass %s Tier %d reward", trackName, reward.index());
    }

    private static void giveReward(Char chr, ResolvedReward reward, int rewardExpiryDays, Instant now, String reason) {
        if (reward.count() <= 0) {
            return;
        }
        Item copy = ItemData.getItemDeepCopy(reward.item());
        if (copy == null) {
            log.error("Shine Pass: reward item {} missing from item data ({})", reward.item(), reason);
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
            log.error("Shine Pass: gift box failed to save reward {} for character {}", reward.item(), chr.getId());
        }
    }

    private static void projectState(Char chr, Context ctx, State s, Instant now) {
        ScriptManagerImpl sm = chr.getScriptManager();
        if (sm == null) {
            return;
        }
        String todayUtc = utcDay(now);
        int todayBaseSec = todayUtc.equals(s.todayDate()) ? s.todaySec() : 0;
        ShinePassTimeGiftSession session = chr.getShinePassTimeGiftSession();
        String ltValue = (session != null && ctx.run() != null && session.runId() == ctx.run().id()
                && isTimeGiftLive(chr, ctx, s))
                ? FileTime.fromEpochMillis(session.startMs()).toClientInYYYYMMDDHHMMSS()
                : SENTINEL_LT_PAUSED;

        Map<String, String> progressMap = new LinkedHashMap<>();
        progressMap.put(KEY_START, s.started() ? FLAG_CLAIMABLE : FLAG_LOCKED);
        progressMap.put(KEY_FIRST_START, s.started() ? FLAG_CLAIMABLE : FLAG_LOCKED);
        progressMap.put(KEY_LEVEL, String.valueOf(s.started() ? s.maxLevel() : 0));
        progressMap.put(KEY_GAUGE, String.valueOf(s.started() ? unlockedMilestoneCount(s.maxLevel()) : 0));
        progressMap.put(KEY_AT, String.valueOf(s.accumulatedSec()));
        progressMap.put(KEY_TT, String.valueOf(todayBaseSec));
        progressMap.put(KEY_LT, ltValue);
        writeQuestExIfChanged(sm, RECORD_PROGRESS, progressMap);

        Map<String, String> levelMap = new LinkedHashMap<>();
        for (int slot = SlotTrack.NORMAL.minSlot(); slot <= SlotTrack.NORMAL.maxSlot(); slot++) {
            levelMap.put("r" + slot, slotState(ctx, s, SlotTrack.NORMAL, slot, now));
        }
        for (int slot = SlotTrack.PREMIUM.minSlot(); slot <= SlotTrack.PREMIUM.maxSlot(); slot++) {
            levelMap.put("r" + slot, slotState(ctx, s, SlotTrack.PREMIUM, slot, now));
        }
        writeQuestExIfChanged(sm, RECORD_LEVEL_REWARDS, levelMap);

        Map<String, String> combinedMap = new LinkedHashMap<>();
        combinedMap.put(KEY_P_PASS, s.premiumActive() ? FLAG_CLAIMABLE : FLAG_LOCKED);
        combinedMap.put(KEY_F_PASS, s.fashionActive() ? FLAG_CLAIMABLE : FLAG_LOCKED);
        for (int slot = SlotTrack.COMPLETE.minSlot(); slot <= SlotTrack.COMPLETE.maxSlot(); slot++) {
            combinedMap.put("s" + slot, slotState(ctx, s, SlotTrack.COMPLETE, slot, now));
        }
        for (int slot = SlotTrack.FASHION.minSlot(); slot <= SlotTrack.FASHION.maxSlot(); slot++) {
            combinedMap.put("f" + slot, slotState(ctx, s, SlotTrack.FASHION, slot, now));
        }
        for (int idx = 0; idx < TIME_GIFT_COUNT; idx++) {
            combinedMap.put("pt" + (SlotTrack.FASHION.maxSlot() + 1 + idx),
                    slotState(ctx, s, SlotTrack.TIME, idx, now));
        }
        writeQuestExIfChanged(sm, RECORD_PASS_COMPLETE_TIME, combinedMap);
    }

    private static String slotState(Context ctx, State state, SlotTrack track, int slot, Instant now) {
        if (state.isClaimed(track, slot)) {
            return FLAG_CLAIMED;
        }
        return isSlotUnlocked(ctx, state, track, slot, now) ? FLAG_CLAIMABLE : FLAG_LOCKED;
    }

    private static EventList.Entry buildEventListEntry(Context ctx, int worldId) {
        BurningEventRun run = ctx.run();
        Rules rules = ctx.rules();
        DateTimeFormatter clientDate = ENTRY_DATE.withZone(FileTime.clientZone());
        String from = clientDate.format(run.config().start());
        Instant progEnd = run.progressionEnd();
        Instant visibleEnd = visibleEnd(run);
        boolean hasClaimWindow = visibleEnd.isAfter(progEnd);
        String period = UNTIL_PREFIX + UNTIL.format(progEnd) + UNTIL_SUFFIX
                + (hasClaimWindow ? CLAIM_PERIOD_PREFIX + UNTIL_PREFIX + UNTIL.format(visibleEnd) + UNTIL_SUFFIX : "");
        String jobLabel = rules.allowSia() ? "Erel Light and Sia Astelle characters" : "Erel Light characters";
        String eligibility = rules.newCharactersOnly()
                ? jobLabel + " created during the event period"
                : jobLabel;
        byte[] emptyCond = EventListConditions.encode("");
        byte[][] states = {emptyCond, emptyCond, emptyCond};
        EventList.Action openAction = new EventList.Action(EventList.ActionKind.SCRIPT, EVENT_OPEN_SCRIPT);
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
                openAction,
                openAction,
                new boolean[]{false, false, false},
                UI_MAIN,
                EVENT_ICON,
                EVENT_BACKGROUND,
                "",
                ShinePassStore.MIN_CHAR_LEVEL,
                new int[0],
                new int[0],
                new int[]{worldId},
                EventListConditions.encode("{\"expr\":[17,\"!=\",100]}"),
                states,
                emptyCond,
                new int[0],
                new boolean[]{true, false},
                0,
                new EventList.Click(EventList.ClickKind.UI, UI_MAIN));
    }

    private static Instant visibleEnd(BurningEventRun run) {
        Instant progEnd = run.progressionEnd();
        Instant claimEnd = run.config().claimDeadline();
        return claimEnd.isAfter(progEnd) ? claimEnd : progEnd;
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
        if (chr.getScriptManager() == null) {
            return;
        }
        String value = chr.getScriptManager().getQRValue(record);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(record, value, true);
        }
    }
}
