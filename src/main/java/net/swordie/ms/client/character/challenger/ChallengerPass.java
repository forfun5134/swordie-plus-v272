package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.AccountCash;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.Char.ChallengerPassPending;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ActivateResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.BuyPointsResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimAllResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.ClaimResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PassTrack;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.PurchaseResult;
import net.swordie.ms.client.character.challenger.ChallengerPassStore.State;
import net.swordie.ms.client.character.events.ItemBurningMissions;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventSetting;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.EventSettings.WorldScope;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.shop.cashshop.CashShop.CommodityOverride;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Challenger Pass (Event List category 1, event 1, window 1800; UI.wz/UIWindowEvent4.img/2606ChallengersPass).
 *
 * <p>Records: 506175 (start, lv, exp, thisWeekExp, canBuyExp, scrollPos), 506195 (mission progress: da, ed, mp, wb, m0,
 * c1..c11, resetDate), the three reward tracks 506176 normal, 506177 exp support, 506178 premium (r1..r30), and the
 * 11 mission quests 506179..506189 read by UI 1801. When a burning-event run offering {@link Track#CHALLENGER_PASS} is
 * open in the character's world, the run's rules, dates, reward overrides, and per-(run_id, account_id, world_id) store
 * govern it; otherwise legacy Challenger-only Event List dates apply.
 */
public final class ChallengerPass {

    private static final Logger log = LogManager.getLogger(ChallengerPass.class);

    public static final int WINDOW = 1800;
    /** The pass's weekly mission list (UI.wz UIWindowEvent4.img/2606ChallengersPassMissionList). */
    public static final int MISSION_WINDOW = 1801;

    static final int MAIN_RECORD = 506175;
    static final int PROGRESS_RECORD = 506195;
    static final int NORMAL_RECORD = 506176;
    static final int EXP_RECORD = 506177;
    static final int PREMIUM_RECORD = 506178;

    static final int MISSION_POINTS = 100;
    private static final int EXP_PER_LEVEL = 100;
    private static final int WEEKLY_EXP_CAP = 500;
    private static final int POINTS_PURCHASE_CAP = 1_000;
    private static final int CASH_PER_100_POINTS = 1_000;
    private static final int MAX_LEVEL = 30;
    private static final int NEAR_LEVEL = 20;
    private static final int SUPPORT_CASH_COST = 19_800;
    private static final int SUPPORT_SKILL = 80000894;
    public static final int EXP_PASS_ITEM = 5681480;
    public static final int PREMIUM_PASS_ITEM = 5681481;
    /** The Cash Shop commodity serial numbers of the two pass items. */
    public static final int EXP_PASS_SN = 130000122;
    public static final int PREMIUM_PASS_SN = 130000123;
    private static final byte CASH_WORLD_ELIGIBLE_ALL = 1;
    private static final int PASS_LIMIT_TYPE = 3;

    private static final int BUTTON_MISSIONS = 1011;
    private static final int BUTTON_BUY_POINTS = 1012;
    private static final int BUTTON_CLAIM_ALL = 9999;
    private static final int BUTTON_BUY_EXP_SUPPORT = 3000;
    private static final int BUTTON_BUY_PREMIUM = 4000;
    private static final int BUTTON_NORMAL_TRACK = 2200;
    private static final int BUTTON_EXP_TRACK = 3200;
    private static final int BUTTON_PREMIUM_TRACK = 4200;
    private static final int NEAR_LEVEL_KILL_CAP = 40_000;
    private static final int KILL_BATCH_SIZE = 50;
    private static final int ADMIN_NPC = 9010000;
    private static final int HEROIC_CUBE_LEVEL = 29;
    private static final int HEROIC_CUBE_ITEM = 2710054;
    private static final int SYMBOL_START_EXP = 1;
    private static final String DEFAULT_WEEKLY_RESET = "WEDNESDAY 00:00 UTC";

    private static final String TRACK_NORMAL = "normal";
    private static final String TRACK_EXP = "exp";
    private static final String TRACK_PREMIUM = "premium";
    private static final String CHALLENGER_SLOT_PREFIX = "challenger:";
    private static final String KEY_KILL_COUNTER = "m0";
    private static final String KEY_CAN_BUY_EXP = "canBuyExp";
    private static final String KEY_PURCHASED = "purchased";
    private static final String KEY_ACTIVE = "active";

    private static final DateTimeFormatter WEEK = DateTimeFormatter.ofPattern("yy/MM/dd");
    private static final DateTimeFormatter EVENT_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final int EVENT_CATEGORY = 1;
    private static final int EVENT_ID = 1;
    private static final int MIN_LEVEL = 260;

    private static volatile String cachedPeriod;
    private static volatile LocalDateTime cachedStart;
    private static volatile LocalDateTime cachedEnd;

    private static volatile ChallengerPassStore store = new ChallengerPassStore();

    private enum CounterMode { NONE, RECORD, EX }

    private record Mission(int questId, String counter, int need, String flag, CounterMode mode) {
        int value(State s) {
            return switch (counter) {
                case "da" -> s.da();
                case "ed" -> s.ed();
                case "mp" -> s.mp();
                case "wb" -> s.wb();
                default -> s.m0();
            };
        }
    }

    private static final int FIRST_MISSION_QUEST = 506179;

    private static final List<Mission> MISSIONS = List.of(
            new Mission(FIRST_MISSION_QUEST, "da", 1, "c1", CounterMode.NONE),
            new Mission(FIRST_MISSION_QUEST + 1, "da", 3, "c2", CounterMode.NONE),
            new Mission(FIRST_MISSION_QUEST + 2, "da", 5, "c3", CounterMode.NONE),
            new Mission(FIRST_MISSION_QUEST + 3, "ed", 1, "c4", CounterMode.NONE),
            new Mission(FIRST_MISSION_QUEST + 4, "mp", 7, "c5", CounterMode.NONE),
            new Mission(FIRST_MISSION_QUEST + 5, "wb", 6, "c6", CounterMode.RECORD),
            new Mission(FIRST_MISSION_QUEST + 6, "wb", 12, "c7", CounterMode.RECORD),
            new Mission(FIRST_MISSION_QUEST + 7, "m0", 10_000, "c8", CounterMode.EX),
            new Mission(FIRST_MISSION_QUEST + 8, "m0", 20_000, "c9", CounterMode.EX),
            new Mission(FIRST_MISSION_QUEST + 9, "m0", 30_000, "c10", CounterMode.EX),
            new Mission(FIRST_MISSION_QUEST + 10, "m0", 40_000, "c11", CounterMode.EX));

    private static final String[] PROGRESS_KEYS = {"da", "ed", "mp", "wb", "m0", "bp",
            "c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8", "c9", "c10", "c11"};

    /** Pre-chest/mirror fight mobs that share a BossCooldown entry with their reward chest/mirror. */
    private static final Set<Integer> EXCLUDED_WEEKLY_PHASE_MOBS = Set.of(
            BossConstants.EASY_WILL_P3,
            BossConstants.WILL_P3,
            BossConstants.HARD_WILL_P3,
            BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL_MOB,
            BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_MOB);

    /** A shipped reward entry from resources/data/challenger-pass-272.tsv. */
    public record Reward(String track, int level, int item, int count) {
    }

    private record ResolvedReward(int item, int count, int symbolLevel) {
    }

    private record Rules(
            WorldScope worldScope,
            int minLevel,
            String weeklyReset,
            int weeklyExpCap,
            int pointsPerMission,
            int expPassPrice,
            int premiumPassPrice,
            int buyPointsPrice,
            int buyPointsWeeklyCap,
            boolean catchupMissedOnly,
            boolean grantSupportSkill,
            int rewardExpiryDays) {

        static final Rules DEFAULTS = new Rules(WorldScope.CHALLENGER, MIN_LEVEL, DEFAULT_WEEKLY_RESET,
                WEEKLY_EXP_CAP, MISSION_POINTS, SUPPORT_CASH_COST, SUPPORT_CASH_COST,
                CASH_PER_100_POINTS, POINTS_PURCHASE_CAP, false, true, 0);

        static Rules of(BurningEventData profile) {
            if (profile == null) {
                return DEFAULTS;
            }
            return new Rules(
                    EventSettings.challengerWorldScope(profile),
                    ruleInt(profile, EventSettings.CHALLENGER_MIN_LEVEL, MIN_LEVEL),
                    ruleStr(profile, EventSettings.CHALLENGER_WEEKLY_RESET, DEFAULT_WEEKLY_RESET),
                    ruleInt(profile, EventSettings.CHALLENGER_WEEKLY_EXP_CAP, WEEKLY_EXP_CAP),
                    ruleInt(profile, EventSettings.CHALLENGER_POINTS_PER_MISSION, MISSION_POINTS),
                    ruleInt(profile, EventSettings.CHALLENGER_EXP_PASS_PRICE, SUPPORT_CASH_COST),
                    ruleInt(profile, EventSettings.CHALLENGER_PREMIUM_PASS_PRICE, SUPPORT_CASH_COST),
                    ruleInt(profile, EventSettings.CHALLENGER_BUY_POINTS_PRICE, CASH_PER_100_POINTS),
                    ruleInt(profile, EventSettings.CHALLENGER_BUY_POINTS_WEEKLY_CAP, POINTS_PURCHASE_CAP),
                    EventSetting.ON.equals(ruleStr(profile, EventSettings.CHALLENGER_CATCHUP_MISSED_ONLY,
                            EventSetting.OFF)),
                    EventSetting.ON.equals(ruleStr(profile, EventSettings.CHALLENGER_GRANT_SUPPORT_SKILL,
                            EventSetting.ON)),
                    ruleInt(profile, EventSettings.CHALLENGER_REWARD_EXPIRY_DAYS, 0));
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

    private enum Mode { LEGACY, CLOSED_BY_RUN, GOVERNED }

    private record Context(Mode mode, BurningEventRun run, BurningEventData profile, Rules rules, RunPhase phase) {
        boolean governed() {
            return mode == Mode.GOVERNED;
        }

        boolean worldAllowed(Char chr) {
            return rules.worldScope() == WorldScope.ANY || ChallengerWorld.isChallenger(chr);
        }

        boolean progressionAllowed(Char chr) {
            return switch (mode) {
                case GOVERNED -> phase.progressionOpen() && worldAllowed(chr) && chr.getLevel() >= rules.minLevel();
                case CLOSED_BY_RUN -> false;
                case LEGACY -> ChallengerWorld.isChallenger(chr) && chr.getLevel() >= MIN_LEVEL && inPeriod();
            };
        }
    }

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("challenger-pass-272", t -> t.rows()
            .stream().map(r -> new Reward(r.str("track").trim(), r.i("level"), r.i("item"), r.i("count"))).toList());

    private ChallengerPass() {
    }

    /** @return all 90 shipped rewards of window 1800 in track/level order */
    public static List<Reward> shippedRewards() {
        return REWARDS.get();
    }

    /** Installs a store instance (returns the previous one); tests use an in-memory double here. */
    public static ChallengerPassStore useStore(ChallengerPassStore replacement) {
        ChallengerPassStore previous = store;
        store = replacement == null ? new ChallengerPassStore() : replacement;
        return previous;
    }

    private static Instant nowInstant() {
        return ResetClock.now().toInstant();
    }

    private static Context resolve(Char chr, Instant now) {
        if (chr == null || chr.getAccount() == null) {
            return new Context(Mode.CLOSED_BY_RUN, null, null, Rules.DEFAULTS, RunPhase.ENDED);
        }
        int worldId = chr.getAccount().getWorldId();
        BurningEventService service = BurningEventService.get();
        Optional<BurningEventRun> open = service.openIn(worldId, Track.CHALLENGER_PASS, now);
        if (open.isPresent()) {
            BurningEventRun run = open.get();
            BurningEventData prof = service.profile(run);
            return new Context(Mode.GOVERNED, run, prof, Rules.of(prof), run.phase(now));
        }
        boolean configured = service.runs().stream().anyMatch(
                r -> r.includes(worldId) && r.offers(Track.CHALLENGER_PASS) && r.cancelledAt() == null);
        if (configured) {
            return new Context(Mode.CLOSED_BY_RUN, null, null, Rules.DEFAULTS, RunPhase.ENDED);
        }
        return new Context(Mode.LEGACY, null, null, Rules.DEFAULTS, RunPhase.ACTIVE);
    }

    public static void start(Char chr) {
        if (chr == null) {
            return;
        }
        Context ctx = resolve(chr, nowInstant());
        String refusal = refusalReason(chr, ctx);
        if (refusal != null) {
            chr.chatMessage(refusal);
            return;
        }
        ensure(chr);
        open(chr);
    }

    public static void open(Char chr) {
        if (chr == null) {
            return;
        }
        Context ctx = resolve(chr, nowInstant());
        String refusal = refusalReason(chr, ctx);
        if (refusal != null) {
            flushPendingKills(chr);
            chr.chatMessage(refusal);
            return;
        }
        ensure(chr);
        sync(chr);
        chr.write(FieldPacket.openUI(WINDOW));
    }

    /** Channel entries re-send the records whole, as the client drops them on the new connection. */
    public static void sync(Char chr) {
        if (chr == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (ctx.governed()) {
            if (!eligible(chr, ctx)) {
                flushPendingKills(chr, ctx, now);
                reconcileSkill(chr, ctx, now, null);
                return;
            }
            ensure(chr);
            if (!started(chr)) {
                flushPendingKills(chr, ctx, now);
                return;
            }
            startMainRecord(chr);
            State state = ensureAndSyncStoreForLogin(chr, ctx, now);
            if (state != null) {
                projectState(chr, ctx, state, now);
                reconcileSkill(chr, ctx, now, state);
            }
            resendAll(chr);
            return;
        }
        flushPendingKills(chr, ctx, now);
        reconcileSkill(chr, ctx, now, null);
        if (!eligible(chr, ctx)) {
            return;
        }
        // every Challenger character has the pass record, so the Cash Shop's CheckQuest (506175) is satisfied even
        // before the pass window was opened
        ensure(chr);
        if (!started(chr)) {
            return;
        }
        startMainRecord(chr);
        resetWeek(chr);
        onLoginDay(chr);
        syncLegacyMissionQuests(chr);
        reconcileSkill(chr, ctx, now, null);
        resendAll(chr);
    }

    private static void resendAll(Char chr) {
        resend(chr, MAIN_RECORD);
        resend(chr, PROGRESS_RECORD);
        resend(chr, NORMAL_RECORD);
        resend(chr, EXP_RECORD);
        resend(chr, PREMIUM_RECORD);
    }

    /**
     * Creates and completes the pass record before SET_FIELD carries it, so the Cash Shop's CheckQuest (506175) is
     * in the client's quest list from the first login, not only after a relog.
     */
    public static void prepare(Char chr) {
        if (chr == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!eligible(chr, ctx)) {
            flushPendingKills(chr, ctx, now);
            reconcileSkill(chr, ctx, now, null);
            return;
        }
        ensure(chr);
        if (started(chr)) {
            startMainRecord(chr);
        }
        if (ctx.governed()) {
            flushPendingKills(chr, ctx, now);
            try {
                long runId = ctx.run().id();
                int accId = chr.getAccount().getId();
                int worldId = chr.getAccount().getWorldId();
                long nowMs = now.toEpochMilli();
                State state = store.ensure(runId, accId, worldId, nowMs);
                if (ctx.phase().progressionOpen()) {
                    String weekKey = weekKey(ctx.rules().weeklyReset(), now);
                    if (!weekKey.equals(state.resetDate())) {
                        state = store.update(runId, accId, worldId,
                                current -> rolloverIfNeeded(current, weekKey), nowMs);
                    }
                }
                projectState(chr, ctx, state, now);
                reconcileSkill(chr, ctx, now, state);
            } catch (SQLException e) {
                log.error("Challenger Pass: prepare store failed for char {}", chr.getId(), e);
            }
        } else {
            if (started(chr)) {
                resetWeek(chr);
            }
            reconcileSkill(chr, ctx, now, null);
        }
    }

    /** Ensures the support passive skill 80000894 matches current run state and grant_support_skill rule. */
    public static void reconcileSkill(Char chr) {
        if (chr == null || chr.getQuestManager() == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        reconcileSkill(chr, ctx, now, null);
    }

    private static void reconcileSkill(Char chr, Context ctx, Instant now, State loaded) {
        boolean shouldHave = false;
        if (ctx.governed()) {
            if (ctx.rules().grantSupportSkill() && ctx.progressionAllowed(chr)) {
                State s = loaded != null ? loaded : loadOptional(chr, ctx);
                shouldHave = s != null && (s.expActive() || s.premiumActive());
            }
        } else if (ctx.mode() == Mode.LEGACY && eligible(chr, ctx)) {
            shouldHave = isActive(chr, EXP_RECORD) || isActive(chr, PREMIUM_RECORD);
        }
        if (shouldHave) {
            if (chr.getSkill(SUPPORT_SKILL) == null) {
                chr.addSkill(SUPPORT_SKILL, 1, 1);
            }
        } else if ((ctx.governed() || ctx.mode() == Mode.CLOSED_BY_RUN
                || isActive(chr, EXP_RECORD) || isActive(chr, PREMIUM_RECORD))
                && chr.getSkill(SUPPORT_SKILL) != null) {
            chr.removeSkillAndSendPacket(SUPPORT_SKILL);
        }
    }

    /**
     * The Cash Shop's CheckQuest for the EXP pass reads this record as a quest **in progress**: GMS keeps 506175
     * started for the event's run, not completed (the qrex keys carry the level/exp). Completing it makes the
     * client mark the pass "Cannot Be Purchased".
     */
    private static void startMainRecord(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        var main = chr.getQuestManager().getQuestById(MAIN_RECORD);
        if (main != null && main.getStatus() != QuestStatus.Started) {
            main.setStatus(QuestStatus.Started);
            chr.getQuestManager().sendRecord(main);
        }
    }

    /** A click in window 1800: reward claims, Claim All and the track purchases. */
    public static void onButton(Char chr, int ui, int button) {
        if (ui != WINDOW || chr == null || !started(chr) || !eligible(chr)) {
            return;
        }
        if (button == BUTTON_CLAIM_ALL) {
            int claimed = claimAll(chr);
            chr.chatMessage(claimed == 0 ? "No Challenger Pass rewards are available to claim."
                    : String.format("Claimed %d Challenger Pass reward(s).", claimed));
            return;
        }
        if (button == BUTTON_BUY_EXP_SUPPORT) {
            purchase(chr, false);
            return;
        }
        if (button == BUTTON_BUY_PREMIUM) {
            purchase(chr, true);
            return;
        }
        if (button == BUTTON_MISSIONS) {
            // 1801's rows read 506175 (lv, thisWeekExp, scrollPos) and 506195 (the mission counters), so they are
            // current before the window opens, as GMS sends them
            sync(chr);
            chr.write(FieldPacket.openUI(MISSION_WINDOW));
            return;
        }
        if (button == BUTTON_BUY_POINTS) {
            chr.getScriptManager().startScript(0, "challengerPass2606_buyPoints", ScriptType.Npc);
            return;
        }
        if (!claimTrack(chr, button, BUTTON_NORMAL_TRACK, TRACK_NORMAL)
                && !claimTrack(chr, button, BUTTON_EXP_TRACK, TRACK_EXP)) {
            claimTrack(chr, button, BUTTON_PREMIUM_TRACK, TRACK_PREMIUM);
        }
    }

    /** A reward track's buttons are its base plus the pass level 1..MAX_LEVEL. */
    private static boolean claimTrack(Char chr, int button, int base, String track) {
        int level = button - base;
        if (level < 1 || level > MAX_LEVEL) {
            return false;
        }
        claim(chr, track, level);
        return true;
    }

    /** Weekly boss clears and near-level monster kills update the pass's counters. */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        BossCooldown cooldown = BossCooldown.byTemplateId(mob.getTemplateId());
        if (cooldown != null) {
            if (cooldown.getLimit() == BossCooldown.Limit.WEEKLY && isWeeklyBossClearMob(mob.getTemplateId())) {
                List<Char> credited = SwordieCoinRewards.creditedInField(mob);
                Instance inst = mob.getField().getInstance();
                for (Char killer : credited) {
                    if (!killer.isBossPractice() && (inst == null || !inst.wasBossPracticeParticipant(killer.getId()))) {
                        onWeeklyBoss(killer);
                    }
                }
            }
            return;
        }
        if (mob.isBoss()) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (credited.size() != 1) {
            return;
        }
        Char chr = credited.get(0);
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!started(chr) || !ctx.progressionAllowed(chr)
                || Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL) {
            return;
        }
        if (ctx.governed()) {
            String weekKey = weekKey(ctx.rules().weeklyReset(), now);
            String projectedWeek = chr.getScriptManager().getQRValue(PROGRESS_RECORD, "resetDate");
            int projectedM0 = intValue(chr, PROGRESS_RECORD, KEY_KILL_COUNTER);
            ChallengerPassPending existingPending = chr.getChallengerPassPending();
            if (weekKey.equals(projectedWeek) && projectedM0 >= NEAR_LEVEL_KILL_CAP
                    && existingPending.kills() == 0) {
                return;
            }
            if (existingPending.kills() > 0 && (existingPending.runId() != ctx.run().id()
                    || !weekKey.equals(existingPending.weekKey()))) {
                flushPendingKills(chr, ctx, now);
                projectedWeek = chr.getScriptManager().getQRValue(PROGRESS_RECORD, "resetDate");
                projectedM0 = intValue(chr, PROGRESS_RECORD, KEY_KILL_COUNTER);
            }
            if (!weekKey.equals(projectedWeek)) {
                applyProgress(chr, ctx, now, s -> s.m0() >= NEAR_LEVEL_KILL_CAP ? s
                        : s.toBuilder().m0(Math.min(NEAR_LEVEL_KILL_CAP, s.m0() + 1)).build());
                return;
            }
            if (projectedM0 >= NEAR_LEVEL_KILL_CAP) {
                if (chr.getChallengerPassPending().kills() > 0) {
                    flushPendingKills(chr, ctx, now);
                }
                return;
            }
            int pending = chr.addChallengerPassPendingKill(ctx.run().id(), weekKey);
            int nextM0 = Math.min(NEAR_LEVEL_KILL_CAP, projectedM0 + 1);
            if (pending >= KILL_BATCH_SIZE || crossesHuntThreshold(projectedM0, nextM0)) {
                flushPendingKills(chr, ctx, now);
            } else {
                updateLocalKillCounter(chr, nextM0);
            }
            return;
        }
        String projectedWeek = chr.getScriptManager().getQRValue(PROGRESS_RECORD, "resetDate");
        int projectedM0 = intValue(chr, PROGRESS_RECORD, KEY_KILL_COUNTER);
        if (weekKey().equals(projectedWeek) && projectedM0 >= NEAR_LEVEL_KILL_CAP) {
            return;
        }
        resetWeek(chr);
        int kills = Math.min(NEAR_LEVEL_KILL_CAP, intValue(chr, PROGRESS_RECORD, KEY_KILL_COUNTER) + 1);
        set(chr, PROGRESS_RECORD, KEY_KILL_COUNTER, String.valueOf(kills));
        checkMissions(chr);
    }

    /** Persists any buffered near-level mob kills on this character to {@link ChallengerPassStore}. */
    public static void flushPendingKills(Char chr) {
        if (chr == null) {
            return;
        }
        ChallengerPassPending pending = chr.getChallengerPassPending();
        if (pending.kills() <= 0) {
            return;
        }
        Instant now = nowInstant();
        flushPendingKills(chr, resolve(chr, now), now);
    }

    private static void flushPendingKills(Char chr, Context ctx, Instant now) {
        if (chr == null) {
            return;
        }
        ChallengerPassPending pending = drainMatchingPending(chr, ctx);
        if (pending.kills() <= 0) {
            return;
        }
        int accId = chr.getAccount().getId();
        int worldId = chr.getAccount().getWorldId();
        String weekKey = weekKey(ctx.rules().weeklyReset(), now);
        try {
            State next = store.update(ctx.run().id(), accId, worldId,
                    current -> applyPendingKillsToState(current, pending, weekKey, ctx.rules()),
                    now.toEpochMilli());
            projectState(chr, ctx, next, now);
        } catch (SQLException e) {
            restorePending(chr, pending);
            log.error("Challenger Pass: pending kill flush failed for char {}", chr.getId(), e);
        }
    }

    private static ChallengerPassPending drainMatchingPending(Char chr, Context ctx) {
        ChallengerPassPending drained = chr.drainChallengerPassPending();
        if (drained.kills() <= 0) {
            return drained;
        }
        if (!ctx.governed() || chr.getAccount() == null || ctx.run() == null
                || drained.runId() != ctx.run().id()) {
            return new ChallengerPassPending(0L, null, 0);
        }
        return drained;
    }

    private static void restorePending(Char chr, ChallengerPassPending pending) {
        if (pending != null && pending.kills() > 0) {
            chr.restoreChallengerPassPending(pending.runId(), pending.weekKey(), pending.kills());
        }
    }

    private static State applyPendingKillsToState(State current, ChallengerPassPending pending,
                                                   String currentWeekKey, Rules rules) {
        if (pending == null || pending.kills() <= 0 || pending.weekKey() == null
                || pending.weekKey().isEmpty()) {
            return current;
        }
        if (!current.resetDate().isEmpty() && pending.weekKey().compareTo(current.resetDate()) < 0) {
            return rolloverIfNeeded(current, currentWeekKey);
        }
        State weekState = rolloverIfNeeded(current, pending.weekKey());
        int nextM0 = (int) Math.min(NEAR_LEVEL_KILL_CAP, (long) weekState.m0() + pending.kills());
        State withKills = nextM0 == weekState.m0() ? weekState : weekState.toBuilder().m0(nextM0).build();
        State evaluated = evaluateMissions(rules, withKills);
        return rolloverIfNeeded(evaluated, currentWeekKey);
    }

    private static boolean crossesHuntThreshold(int prevM0, int nextM0) {
        for (Mission m : MISSIONS) {
            if (KEY_KILL_COUNTER.equals(m.counter()) && prevM0 < m.need() && nextM0 >= m.need()) {
                return true;
            }
        }
        return false;
    }

    private static void updateLocalKillCounter(Char chr, int m0) {
        set(chr, PROGRESS_RECORD, KEY_KILL_COUNTER, String.valueOf(m0));
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        for (Mission m : MISSIONS) {
            if (m.mode() != CounterMode.EX) {
                continue;
            }
            String cappedStr = String.valueOf(Math.min(m0, m.need()));
            Quest q = qm.getQuestById(m.questId());
            if (q == null) {
                q = QuestData.createQuestFromId(m.questId());
                if (q == null) {
                    q = new Quest(m.questId(), QuestStatus.Started);
                }
                q.setStatus(QuestStatus.Started);
                qm.addRecord(q);
            }
            if (!cappedStr.equals(q.getPropertyEx(KEY_KILL_COUNTER))) {
                q.putPropertiesEx(Map.of(KEY_KILL_COUNTER, cappedStr));
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
            }
        }
    }

    private static boolean isWeeklyBossClearMob(int templateId) {
        return !EXCLUDED_WEEKLY_PHASE_MOBS.contains(templateId);
    }

    /** Epic Dungeon final stage / Express Pass completion advances the Epic Dungeon mission counter. */
    public static void onEpicDungeonClear(Char chr) {
        incrementCounter(chr, "ed", s -> s.toBuilder().ed(s.ed() + 1).build());
    }

    /** Monster Park completion advances the Monster Park mission counter. */
    public static void onMonsterParkClear(Char chr) {
        incrementCounter(chr, "mp", s -> s.toBuilder().mp(s.mp() + 1).build());
    }

    /** Server midnight rollover while online advances daily login and rolls the mission week when due. */
    public static void onNewDay(Char chr) {
        onLoginDay(chr);
    }

    /** a weekly boss clear counts for the two "Defeat a Weekly Boss" missions */
    public static void onWeeklyBoss(Char chr) {
        incrementCounter(chr, "wb", s -> s.toBuilder().wb(s.wb() + 1).build());
    }

    private static void incrementCounter(Char chr, String key, UnaryOperator<State> incrementer) {
        if (chr == null || chr.getQuestManager() == null || !started(chr)) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!ctx.progressionAllowed(chr)) {
            return;
        }
        if (ctx.governed()) {
            applyProgress(chr, ctx, now, incrementer);
            return;
        }
        resetWeek(chr);
        set(chr, PROGRESS_RECORD, key, String.valueOf(intValue(chr, PROGRESS_RECORD, key) + 1));
        checkMissions(chr);
    }

    private static int claimAll(Char chr) {
        if (chr == null) {
            return 0;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!eligible(chr, ctx)) {
            return 0;
        }
        if (ctx.governed()) {
            flushPendingKills(chr, ctx, now);
            long runId = ctx.run().id();
            int accId = chr.getAccount().getId();
            int worldId = chr.getAccount().getWorldId();
            State state;
            try {
                state = store.ensure(runId, accId, worldId, now.toEpochMilli());
            } catch (SQLException e) {
                log.error("Challenger Pass: claimAll ensure failed for char {}", chr.getId(), e);
                return 0;
            }
            if (state.lv() < 1) {
                return 0;
            }
            List<PassTrack> tracks = new ArrayList<>(3);
            tracks.add(PassTrack.NORMAL);
            if (state.expActive()) {
                tracks.add(PassTrack.EXP);
            }
            if (state.premiumActive()) {
                tracks.add(PassTrack.PREMIUM);
            }
            State latest = state;
            int claimed = 0;
            int expiryDays = ctx.rules().rewardExpiryDays();
            for (PassTrack track : tracks) {
                ClaimAllResult res;
                try {
                    res = store.claimAll(runId, accId, worldId, track, now.toEpochMilli());
                } catch (SQLException e) {
                    log.error("Challenger Pass: claimAll failed for char {} track {}", chr.getId(), track, e);
                    continue;
                }
                latest = res.state();
                String trackName = trackNameOf(track);
                for (int level : res.levels()) {
                    Reward reward = findReward(trackName, level);
                    if (reward == null) {
                        log.warn("Challenger Pass: reward definition missing for {}:{}", trackName, level);
                        continue;
                    }
                    ResolvedReward resolved = resolveReward(ctx, chr, reward);
                    giveReward(chr, resolved, expiryDays, now, claimReason(reward));
                    claimed++;
                }
            }
            if (claimed > 0) {
                projectState(chr, ctx, latest, now);
            }
            return claimed;
        }
        int claimed = 0;
        for (Reward reward : REWARDS.get()) {
            if (claimLegacy(chr, reward, now)) {
                claimed++;
            }
        }
        return claimed;
    }

    private static void claim(Char chr, String track, int level) {
        Reward reward = findReward(track, level);
        if (reward == null) {
            return;
        }
        if (!claimInternal(chr, reward)) {
            String reason = switch (track) {
                case TRACK_EXP -> isTrackActiveFor(chr, PassTrack.EXP)
                        ? "not reached yet or already claimed" : "EXP Support is not active";
                case TRACK_PREMIUM -> isTrackActiveFor(chr, PassTrack.PREMIUM)
                        ? "not reached yet or already claimed" : "Premium Support is not active";
                default -> "not reached yet or already claimed";
            };
            chr.chatMessage("Challenger Pass reward unavailable: " + reason + ".");
        }
    }

    private static boolean claimInternal(Char chr, Reward reward) {
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!eligible(chr, ctx)) {
            return false;
        }
        if (ctx.governed()) {
            flushPendingKills(chr, ctx, now);
            PassTrack passTrack = passTrackOf(reward.track());
            ResolvedReward resolved = resolveReward(ctx, chr, reward);
            try {
                ClaimResult res = store.claimSlot(ctx.run().id(), chr.getAccount().getId(),
                        chr.getAccount().getWorldId(), passTrack, reward.level(), now.toEpochMilli());
                if (!res.claimed()) {
                    return false;
                }
                projectState(chr, ctx, res.state(), now);
                giveReward(chr, resolved, ctx.rules().rewardExpiryDays(), now, claimReason(reward));
                return true;
            } catch (SQLException e) {
                log.error("Challenger Pass: claimSlot failed for char {} reward {}:{}",
                        chr.getId(), reward.track(), reward.level(), e);
                return false;
            }
        }
        return claimLegacy(chr, reward, now);
    }

    private static boolean claimLegacy(Char chr, Reward reward, Instant now) {
        PassTrack passTrack = passTrackOf(reward.track());
        int trackRecord = recordForTrack(reward.track());
        if (passTrack != PassTrack.NORMAL && !isActive(chr, trackRecord)) {
            return false;
        }
        int lv = intValue(chr, MAIN_RECORD, "lv");
        String claimed = chr.getScriptManager().getQRValue(trackRecord, "r" + reward.level());
        if (lv < reward.level() || "1".equals(claimed)) {
            return false;
        }
        // the marker first: a gift box that fails to save must not leave the reward claimable again
        set(chr, trackRecord, "r" + reward.level(), "1");
        ResolvedReward resolved = resolveReward(new Context(Mode.LEGACY, null, null, Rules.DEFAULTS, RunPhase.ACTIVE),
                chr, reward);
        giveReward(chr, resolved, 0, now, claimReason(reward));
        return true;
    }

    private static Reward findReward(String track, int level) {
        for (Reward r : REWARDS.get()) {
            if (r.track().equals(track) && r.level() == level) {
                return r;
            }
        }
        return null;
    }

    private static String claimReason(Reward reward) {
        return String.format("Challenger Pass Lv.%d %s reward", reward.level(),
                reward.track().equals(TRACK_NORMAL) ? "" : reward.track() + " ");
    }

    private static ResolvedReward resolveReward(Context ctx, Char chr, Reward base) {
        if (ctx.governed() && ctx.profile() != null) {
            String key = CHALLENGER_SLOT_PREFIX + base.track() + ":" + base.level();
            RunRewards.RewardValue override = ctx.profile().overrides().rewards().get(key);
            if (override != null) {
                return new ResolvedReward(override.item(), override.count(), override.symbolLevel());
            }
        }
        if (TRACK_PREMIUM.equals(base.track()) && base.level() == HEROIC_CUBE_LEVEL && CharacterMutation.guards(chr)) {
            return new ResolvedReward(HEROIC_CUBE_ITEM, base.count(), 0);
        }
        return new ResolvedReward(base.item(), base.count(), 0);
    }

    private static void giveReward(Char chr, ResolvedReward reward, int rewardExpiryDays, Instant now, String reason) {
        if (reward.count() <= 0) {
            return;
        }
        Item copy = ItemData.getItemDeepCopy(reward.item());
        if (copy == null) {
            log.error("Challenger Pass: reward item {} missing from item data ({})", reward.item(), reason);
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
            log.error("Challenger Pass: gift box failed to save reward {} for character {}", reward.item(), chr.getId());
        }
    }

    /** @return configured Cash price for the EXP or Premium pass in the character's world */
    public static int passPrice(Char chr, boolean premium) {
        if (chr == null || chr.getAccount() == null) {
            return SUPPORT_CASH_COST;
        }
        Context ctx = resolve(chr, nowInstant());
        if (ctx.governed()) {
            return premium ? ctx.rules().premiumPassPrice() : ctx.rules().expPassPrice();
        }
        return SUPPORT_CASH_COST;
    }

    /** @return configured Cash price per 100 Challenger Pass Points in the character's world */
    public static int buyPointsPrice(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return CASH_PER_100_POINTS;
        }
        Context ctx = resolve(chr, nowInstant());
        return ctx.governed() ? ctx.rules().buyPointsPrice() : CASH_PER_100_POINTS;
    }

    /** @return configured weekly cap on bought Challenger Pass Points in the character's world */
    public static int buyPointsWeeklyCap(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return POINTS_PURCHASE_CAP;
        }
        Context ctx = resolve(chr, nowInstant());
        return ctx.governed() ? ctx.rules().buyPointsWeeklyCap() : POINTS_PURCHASE_CAP;
    }

    /** The window's Purchase buttons: a confirmation dialog, then the direct Cash charge. */
    private static void purchase(Char chr, boolean premium) {
        chr.getScriptManager().startScript(ADMIN_NPC, "challengerPass2606_buy", ScriptType.Npc,
                Map.of("premium", premium ? 1 : 0));
    }

    /**
     * Charges the configured Cash price (0 is free) for a pass and activates it. Follows {@code CASH_SHOP_PREFER_PREPAID}
     * and publishes updated NX balances with {@link CCashShop#queryCashResult}.
     *
     * @return the line to show the player, whether it worked or not
     */
    public static String buyWithCash(Char chr, boolean premium) {
        if (chr == null || chr.getAccount() == null) {
            return "Try again.";
        }
        Account account = chr.getAccount();
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        String name = premium ? "Challenger Premium Pass" : "Challenger EXP Pass";
        PassTrack track = premium ? PassTrack.PREMIUM : PassTrack.EXP;
        if (ctx.mode() == Mode.CLOSED_BY_RUN) {
            return "The Challenger Pass is not running right now.";
        }
        if (ctx.governed()) {
            if (!eligible(chr, ctx)) {
                return notEligibleText(ctx.rules());
            }
            flushPendingKills(chr, ctx, now);
            synchronized (account) {
                State state;
                try {
                    state = store.ensure(ctx.run().id(), account.getId(),
                            account.getWorldId(), now.toEpochMilli());
                } catch (SQLException e) {
                    log.error("Challenger Pass: buyWithCash load failed for char {}", chr.getId(), e);
                    return "Try again.";
                }
                if (!ctx.phase().progressionOpen() && state.lv() < 1) {
                    return "You need at least Challenger Pass Lv. 1 to purchase a pass during the claim period.";
                }
                if (state.isTrackActive(track) || state.isTrackPurchased(track)) {
                    return name + " is already active.";
                }
                if (premium && !state.expActive()) {
                    return "Buy the Challenger EXP Pass first.";
                }
                int price = premium ? ctx.rules().premiumPassPrice() : ctx.rules().expPassPrice();
                if (!AccountCash.has(account, price)) {
                    return String.format("The %s costs %,d Cash. You have %,d.", name, price,
                            AccountCash.available(account));
                }
                AccountCash.Deduction spent = AccountCash.deduct(account, price);
                if (spent == null) {
                    return "Not enough Cash.";
                }
                ActivateResult activated;
                try {
                    activated = store.activateTrack(ctx.run().id(), account.getId(),
                            account.getWorldId(), track, now.toEpochMilli());
                } catch (SQLException e) {
                    AccountCash.refund(account, spent);
                    log.error("Challenger Pass: buyWithCash activateTrack failed for char {}", chr.getId(), e);
                    return "Try again.";
                } catch (RuntimeException e) {
                    AccountCash.refund(account, spent);
                    throw e;
                }
                if (!activated.activated()) {
                    AccountCash.refund(account, spent);
                    return premium && !activated.state().expActive()
                            ? "Buy the Challenger EXP Pass first." : name + " is already active.";
                }
                if (spent.total() > 0 && chr.getUser() != null) {
                    chr.write(CCashShop.queryCashResult(chr));
                }
                int record = premium ? PREMIUM_RECORD : EXP_RECORD;
                keepTrackQuestStarted(chr, record);
                projectState(chr, ctx, activated.state(), now);
                reconcileSkill(chr, ctx, now, activated.state());
                chr.chatMessage(name + " activated: Special Challenger Pass Support.");
                return name + " activated: Special Challenger Pass Support.";
            }
        }
        synchronized (account) {
            int record = premium ? PREMIUM_RECORD : EXP_RECORD;
            if (isActive(chr, record) || isPurchased(chr, record)) {
                return name + " is already active.";
            }
            if (premium && !isActive(chr, EXP_RECORD)) {
                return "Buy the Challenger EXP Pass first.";
            }
            if (!AccountCash.has(account, SUPPORT_CASH_COST)) {
                return String.format("The %s costs %,d Cash. You have %,d.", name, SUPPORT_CASH_COST,
                        AccountCash.available(account));
            }
            AccountCash.Deduction spent = AccountCash.deduct(account, SUPPORT_CASH_COST);
            if (spent == null) {
                return "Not enough Cash.";
            }
            if (spent.total() > 0 && chr.getUser() != null) {
                chr.write(CCashShop.queryCashResult(chr));
            }
            activateLegacyTrack(chr, record, name);
            return name + " activated: Special Challenger Pass Support.";
        }
    }

    /** Result codes for purchasing a Challenger Pass through Cash Shop. */
    public enum CashPurchaseOutcome {
        PURCHASED,
        ALREADY_BOUGHT,
        EXP_REQUIRED,
        INELIGIBLE,
        NOT_RUNNING,
        FREE_PASS,
        CLAIM_PERIOD_ZERO_LEVEL,
        INVALID_SN
    }

    /** Outcome and updated state returned by an in-transaction Cash Shop pass purchase. */
    public record CashPurchaseResult(CashPurchaseOutcome outcome, State state, long runId) {
        public boolean ok() {
            return outcome == CashPurchaseOutcome.PURCHASED;
        }
    }

    /** @return whether this commodity serial number belongs to one of the two Challenger Passes */
    public static boolean isPassSn(int sn) {
        return recordForSn(sn) != 0;
    }

    /** Cash Shop commodity overrides for the Challenger passes (130000122 / 130000123) on this character's world. */
    public static List<CommodityOverride> cashShopOverrides(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return List.of();
        }
        Context ctx = resolve(chr, nowInstant());
        if (ctx.mode() == Mode.LEGACY) {
            return List.of();
        }
        return List.of(buildPassOverride(chr, ctx, EXP_PASS_SN), buildPassOverride(chr, ctx, PREMIUM_PASS_SN));
    }

    /** @return the Cash Shop commodity override for {@code sn}, or null when WZ values apply unchanged */
    public static CommodityOverride cashShopOverride(Char chr, int sn) {
        if (!isPassSn(sn) || chr == null || chr.getAccount() == null) {
            return null;
        }
        Context ctx = resolve(chr, nowInstant());
        if (ctx.mode() == Mode.LEGACY) {
            return null;
        }
        return buildPassOverride(chr, ctx, sn);
    }

    private static CommodityOverride buildPassOverride(Char chr, Context ctx, int sn) {
        if (ctx.mode() != Mode.GOVERNED || !ctx.phase().claimsOpen() || !ctx.worldAllowed(chr)) {
            return CommodityOverride.offSale(sn);
        }
        int price = sn == PREMIUM_PASS_SN ? ctx.rules().premiumPassPrice() : ctx.rules().expPassPrice();
        if (price <= 0) {
            return CommodityOverride.offSale(sn);
        }
        LocalDateTime termStart = LocalDateTime.ofInstant(ctx.run().config().start(), FileTime.clientZone());
        LocalDateTime termEnd = LocalDateTime.ofInstant(ctx.run().config().claimDeadline(), FileTime.clientZone());
        return new CommodityOverride(sn, true, CASH_WORLD_ELIGIBLE_ALL, price, termStart, termEnd, true);
    }

    /** @return the effective Cash Shop NX price of {@code ci} for this character */
    public static int cashShopPrice(Char chr, CommodityItem ci) {
        if (ci == null) {
            return 0;
        }
        CommodityOverride override = cashShopOverride(chr, ci.getSn());
        if (override != null) {
            if (Boolean.FALSE.equals(override.onSale())) {
                return 0;
            }
            if (override.price() != null) {
                return override.price();
            }
        }
        return ci.getPrice();
    }

    /** How many of a Challenger Pass commodity this account bought in its current run, or null otherwise. */
    public static OutPacket limitInfo(Char chr, int sn, int type) {
        if (chr == null || !isPassSn(sn)) {
            return null;
        }
        CommodityItem ci = EtcData.getCommodityItem(sn);
        int expectedType = ci != null && ci.getLimitType() > 0 ? ci.getLimitType() : PASS_LIMIT_TYPE;
        if (type != expectedType) {
            return null;
        }
        int bought = boughtBySn(chr, sn) ? 1 : 0;
        return CCashShop.cashItemLimit(sn, type, bought, FileTime.MAX_TIME());
    }

    /** Marks a pass bought from the Cash Shop, before the player double-clicks it in the Cash inventory. */
    public static void markPurchased(Char chr, int sn) {
        int record = recordForSn(sn);
        if (record == 0 || chr == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (ctx.governed() && chr.getAccount() != null) {
            PassTrack track = record == EXP_RECORD ? PassTrack.EXP : PassTrack.PREMIUM;
            try {
                PurchaseResult res = store.markPurchased(ctx.run().id(), chr.getAccount().getId(),
                        chr.getAccount().getWorldId(), track, false, now.toEpochMilli());
                projectState(chr, ctx, res.state(), now);
            } catch (SQLException e) {
                log.error("Challenger Pass: markPurchased failed for char {} sn {}", chr.getId(), sn, e);
            }
            return;
        }
        set(chr, record, KEY_PURCHASED, "1");
    }

    /** @return whether this account already bought or activated the pass with this commodity serial number */
    public static boolean boughtBySn(Char chr, int sn) {
        int record = recordForSn(sn);
        if (record == 0 || chr == null) {
            return false;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (ctx.governed() && chr.getAccount() != null) {
            State s = loadOptional(chr, ctx);
            if (s != null) {
                PassTrack track = record == EXP_RECORD ? PassTrack.EXP : PassTrack.PREMIUM;
                return s.isTrackActive(track) || s.isTrackPurchased(track);
            }
            return false;
        }
        return isActive(chr, record) || isPurchased(chr, record);
    }

    /** Why the Cash Shop may not sell this pass now, or null when it may. */
    public static String cashShopRefusal(Char chr, int sn) {
        int record = recordForSn(sn);
        if (record == 0 || chr == null) {
            return null;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        State s = null;
        if (ctx.governed()) {
            flushPendingKills(chr, ctx, now);
            s = loadOptional(chr, ctx);
        }
        return refusalMessage(refusalOutcome(chr, sn, ctx, s), record, ctx.rules());
    }

    /** Runs outside a DB transaction to flush buffered kills and pre-validate a Heroic Cash Shop pass checkout. */
    public static CashPurchaseOutcome precheckCashShop(Char chr, int sn) {
        if (!isPassSn(sn)) {
            return CashPurchaseOutcome.INVALID_SN;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        State s = null;
        if (ctx.governed()) {
            flushPendingKills(chr, ctx, now);
            s = loadOptional(chr, ctx);
        }
        return refusalOutcome(chr, sn, ctx, s);
    }

    /**
     * Validates and marks a Challenger Pass purchased inside an open JDBC transaction (Heroic Cash Shop checkout).
     * Never commits, rolls back, or opens another SQL connection.
     */
    public static CashPurchaseResult purchaseInCashShop(Connection con, Char chr, int sn, long nowMs)
            throws SQLException {
        int record = recordForSn(sn);
        if (record == 0 || chr == null) {
            return new CashPurchaseResult(CashPurchaseOutcome.INVALID_SN, null, 0L);
        }
        Instant now = Instant.ofEpochMilli(nowMs);
        Context ctx = resolve(chr, now);
        if (!ctx.governed()) {
            return new CashPurchaseResult(refusalOutcome(chr, sn, ctx, null), null, 0L);
        }
        if (chr.getAccount() == null) {
            return new CashPurchaseResult(CashPurchaseOutcome.NOT_RUNNING, null, 0L);
        }
        long runId = ctx.run().id();
        if (!eligible(chr, ctx)) {
            return new CashPurchaseResult(CashPurchaseOutcome.INELIGIBLE, null, runId);
        }
        int price = record == EXP_RECORD ? ctx.rules().expPassPrice() : ctx.rules().premiumPassPrice();
        if (price <= 0) {
            return new CashPurchaseResult(CashPurchaseOutcome.FREE_PASS, null, runId);
        }
        int accId = chr.getAccount().getId();
        int worldId = chr.getAccount().getWorldId();
        State locked = ChallengerPassStore.ensure(con, runId, accId, worldId, nowMs);
        CashPurchaseOutcome check = refusalOutcome(chr, sn, ctx, locked);
        if (check != CashPurchaseOutcome.PURCHASED) {
            return new CashPurchaseResult(check, locked, runId);
        }
        PassTrack track = record == EXP_RECORD ? PassTrack.EXP : PassTrack.PREMIUM;
        PurchaseResult res = ChallengerPassStore.markPurchased(con, runId, accId, worldId, track, false, nowMs);
        if (!res.purchased()) {
            return new CashPurchaseResult(CashPurchaseOutcome.ALREADY_BOUGHT, res.state(), runId);
        }
        return new CashPurchaseResult(CashPurchaseOutcome.PURCHASED, res.state(), runId);
    }

    /**
     * Marks a Challenger Pass purchased for Interactive Cash Shop checkouts after balance verification.
     *
     * @return null on success, or the player-facing refusal text
     */
    public static String purchaseCashPass(Char chr, int sn) {
        int record = recordForSn(sn);
        if (record == 0 || chr == null) {
            return "The Challenger Pass cannot be purchased right now.";
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (ctx.governed() && chr.getAccount() != null) {
            if (!eligible(chr, ctx)) {
                return refusalMessage(CashPurchaseOutcome.INELIGIBLE, record, ctx.rules());
            }
            int price = record == EXP_RECORD ? ctx.rules().expPassPrice() : ctx.rules().premiumPassPrice();
            if (price <= 0) {
                return refusalMessage(CashPurchaseOutcome.FREE_PASS, record, ctx.rules());
            }
            flushPendingKills(chr, ctx, now);
            long runId = ctx.run().id();
            int accId = chr.getAccount().getId();
            int worldId = chr.getAccount().getWorldId();
            long nowMs = now.toEpochMilli();
            try {
                State current = store.ensure(runId, accId, worldId, nowMs);
                CashPurchaseOutcome check = refusalOutcome(chr, sn, ctx, current);
                if (check != CashPurchaseOutcome.PURCHASED) {
                    return refusalMessage(check, record, ctx.rules());
                }
                PassTrack track = record == EXP_RECORD ? PassTrack.EXP : PassTrack.PREMIUM;
                PurchaseResult res = store.markPurchased(runId, accId, worldId, track, false, nowMs);
                if (!res.purchased()) {
                    return refusalMessage(CashPurchaseOutcome.ALREADY_BOUGHT, record, ctx.rules());
                }
                ensure(chr);
                projectState(chr, ctx, res.state(), now);
                return null;
            } catch (SQLException e) {
                log.error("Challenger Pass: purchaseCashPass failed for char {} sn {}", chr.getId(), sn, e);
                return "Try again.";
            }
        }
        CashPurchaseOutcome check = refusalOutcome(chr, sn, ctx, null);
        if (check != CashPurchaseOutcome.PURCHASED) {
            return refusalMessage(check, record, ctx.rules());
        }
        set(chr, record, KEY_PURCHASED, "1");
        return null;
    }

    /** Projects committed Cash Shop purchase state onto the character after DB commit. */
    public static void afterCashShopPurchase(Char chr, int sn, State state) {
        int record = recordForSn(sn);
        if (record == 0 || chr == null) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (ctx.governed()) {
            if (state != null) {
                ensure(chr);
                projectState(chr, ctx, state, now);
            }
            return;
        }
        set(chr, record, KEY_PURCHASED, "1");
    }

    private static CashPurchaseOutcome refusalOutcome(Char chr, int sn, Context ctx, State s) {
        int record = recordForSn(sn);
        if (record == 0 || chr == null) {
            return CashPurchaseOutcome.INVALID_SN;
        }
        if (ctx.mode() == Mode.CLOSED_BY_RUN) {
            return CashPurchaseOutcome.NOT_RUNNING;
        }
        if (ctx.governed()) {
            if (!eligible(chr, ctx)) {
                return CashPurchaseOutcome.INELIGIBLE;
            }
            int price = record == EXP_RECORD ? ctx.rules().expPassPrice() : ctx.rules().premiumPassPrice();
            if (price <= 0) {
                return CashPurchaseOutcome.FREE_PASS;
            }
            int lv = s == null ? 0 : s.lv();
            if (!ctx.phase().progressionOpen() && lv < 1) {
                return CashPurchaseOutcome.CLAIM_PERIOD_ZERO_LEVEL;
            }
            PassTrack track = record == EXP_RECORD ? PassTrack.EXP : PassTrack.PREMIUM;
            if (s != null && (s.isTrackActive(track) || s.isTrackPurchased(track))) {
                return CashPurchaseOutcome.ALREADY_BOUGHT;
            }
            if (record == PREMIUM_RECORD && (s == null || !s.expActive())) {
                return CashPurchaseOutcome.EXP_REQUIRED;
            }
            return CashPurchaseOutcome.PURCHASED;
        }
        if (isActive(chr, record) || isPurchased(chr, record)) {
            return CashPurchaseOutcome.ALREADY_BOUGHT;
        }
        if (record == PREMIUM_RECORD && !isActive(chr, EXP_RECORD)) {
            return CashPurchaseOutcome.EXP_REQUIRED;
        }
        return CashPurchaseOutcome.PURCHASED;
    }

    private static String refusalMessage(CashPurchaseOutcome outcome, int record, Rules rules) {
        String name = record == EXP_RECORD ? "Challenger EXP Pass" : "Challenger Premium Pass";
        return switch (outcome) {
            case PURCHASED -> null;
            case NOT_RUNNING -> "The Challenger Pass is not running right now.";
            case INELIGIBLE -> notEligibleText(rules);
            case FREE_PASS -> name + " is free right now. Claim it in the Challenger Pass window.";
            case CLAIM_PERIOD_ZERO_LEVEL ->
                    "You need at least Challenger Pass Lv. 1 to purchase a pass during the claim period.";
            case ALREADY_BOUGHT -> name + " is already active.";
            case EXP_REQUIRED -> "Buy the Challenger EXP Pass first.";
            case INVALID_SN -> "Try again.";
        };
    }

    private static int recordForSn(int sn) {
        return switch (sn) {
            case EXP_PASS_SN -> EXP_RECORD;
            case PREMIUM_PASS_SN -> PREMIUM_RECORD;
            default -> 0;
        };
    }

    private static boolean isPurchased(Char chr, int record) {
        return "1".equals(chr.getScriptManager().getQRValue(record, KEY_PURCHASED));
    }

    /** Double-clicking the Cash Shop pass item activates its track; the pass is kept when it can't be used yet. */
    public static void useCashPass(Char chr, Item item) {
        if (chr == null || item == null) {
            return;
        }
        int record = item.getItemId() == EXP_PASS_ITEM ? EXP_RECORD : PREMIUM_RECORD;
        String name = item.getItemId() == EXP_PASS_ITEM ? "Challenger EXP Pass" : "Challenger Premium Pass";
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (ctx.mode() == Mode.CLOSED_BY_RUN) {
            chr.chatMessage("The Challenger Pass is not running right now.");
            chr.dispose();
            return;
        }
        if (ctx.governed()) {
            flushPendingKills(chr, ctx, now);
            String refusal = governedUseRefusal(chr, ctx, record, name);
            if (refusal != null) {
                chr.chatMessage(refusal);
                chr.dispose();
                return;
            }
            PassTrack track = record == EXP_RECORD ? PassTrack.EXP : PassTrack.PREMIUM;
            try {
                ActivateResult activated = store.activateTrack(ctx.run().id(), chr.getAccount().getId(),
                        chr.getAccount().getWorldId(), track, now.toEpochMilli());
                if (!activated.activated()) {
                    chr.chatMessage(record == PREMIUM_RECORD && !activated.state().expActive()
                            ? "Use the Challenger EXP Pass first." : name + " is already active.");
                    chr.dispose();
                    return;
                }
                ensure(chr);
                chr.consumeItem(item, 1);
                keepTrackQuestStarted(chr, record);
                projectState(chr, ctx, activated.state(), now);
                reconcileSkill(chr, ctx, now, activated.state());
                chr.chatMessage(name + " activated: Special Challenger Pass Support.");
            } catch (SQLException e) {
                log.error("Challenger Pass: useCashPass failed for char {}", chr.getId(), e);
                chr.chatMessage("Try again.");
                chr.dispose();
            }
            return;
        }
        String refusal = legacyUseRefusal(chr, ctx, record, name);
        if (refusal != null) {
            chr.chatMessage(refusal);
            chr.dispose();
            return;
        }
        chr.consumeItem(item, 1);
        activateLegacyTrack(chr, record, name);
    }

    private static String governedUseRefusal(Char chr, Context ctx, int record, String name) {
        if (!eligible(chr, ctx)) {
            return notEligibleText(ctx.rules());
        }
        State s = loadOptional(chr, ctx);
        int lv = s == null ? 0 : s.lv();
        if (!ctx.phase().progressionOpen() && lv < 1) {
            return "You need at least Challenger Pass Lv. 1 to use a pass during the claim period.";
        }
        PassTrack track = record == EXP_RECORD ? PassTrack.EXP : PassTrack.PREMIUM;
        if (s != null && s.isTrackActive(track)) {
            return name + " is already active.";
        }
        if (record == PREMIUM_RECORD && (s == null || !s.expActive())) {
            return "Use the Challenger EXP Pass first.";
        }
        return null;
    }

    private static String legacyUseRefusal(Char chr, Context ctx, int record, String name) {
        if (!eligible(chr, ctx)) {
            return notEligibleText(ctx.rules());
        }
        if (isActive(chr, record)) {
            return name + " is already active.";
        }
        if (record == PREMIUM_RECORD && !isActive(chr, EXP_RECORD)) {
            return "Use the Challenger EXP Pass first.";
        }
        return null;
    }

    private static String notEligibleText(Rules rules) {
        return rules.worldScope() == WorldScope.ANY
                ? "The Challenger Pass is for characters at Lv. " + rules.minLevel() + " or higher while it runs."
                : "The Challenger Pass is for Challenger World characters at Lv. " + rules.minLevel()
                + " or higher while it runs.";
    }

    private static void keepTrackQuestStarted(Char chr, int record) {
        // the Premium pass's Cash Shop CheckQuest is the EXP record and reads a quest in progress, not completed
        if (chr.getQuestManager() != null) {
            var quest = chr.getQuestManager().getQuestById(record);
            if (quest != null && quest.getStatus() != QuestStatus.Started) {
                quest.setStatus(QuestStatus.Started);
                chr.getQuestManager().sendRecord(quest);
            }
        }
    }

    private static void activateLegacyTrack(Char chr, int record, String name) {
        if (isActive(chr, record)) {
            chr.chatMessage(name + " is already active.");
            return;
        }
        set(chr, record, KEY_PURCHASED, "1");
        set(chr, record, KEY_ACTIVE, "1");
        keepTrackQuestStarted(chr, record);
        if (chr.getSkill(SUPPORT_SKILL) == null) {
            chr.addSkill(SUPPORT_SKILL, 1, 1);
        }
        chr.chatMessage(name + " activated: Special Challenger Pass Support.");
    }

    private static boolean isActive(Char chr, int record) {
        return "1".equals(chr.getScriptManager().getQRValue(record, KEY_ACTIVE));
    }

    private static boolean isTrackActiveFor(Char chr, PassTrack track) {
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (ctx.governed()) {
            State s = loadOptional(chr, ctx);
            return s != null && s.isTrackActive(track);
        }
        int record = switch (track) {
            case EXP -> EXP_RECORD;
            case PREMIUM -> PREMIUM_RECORD;
            default -> NORMAL_RECORD;
        };
        return track == PassTrack.NORMAL || isActive(chr, record);
    }

    /**
     * Counts the character's login for the day (the pass's "Log In" missions read {@code da}), then pays every
     * mission whose counter has reached its need.
     */
    public static void onLoginDay(Char chr) {
        if (chr == null || chr.getQuestManager() == null || !started(chr)) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!ctx.progressionAllowed(chr)) {
            return;
        }
        String today = ResetClock.dayOf(now.toEpochMilli()).toString();
        if (ctx.governed()) {
            applyProgress(chr, ctx, now, s -> {
                if (today.equals(s.lastLoginDate())) {
                    return s;
                }
                return s.toBuilder().lastLoginDate(today).da(s.da() + 1).build();
            });
            return;
        }
        resetWeek(chr);
        if (!today.equals(chr.getScriptManager().getQRValue(PROGRESS_RECORD, "resetDate_da"))) {
            set(chr, PROGRESS_RECORD, "resetDate_da", today);
            set(chr, PROGRESS_RECORD, "da", String.valueOf(intValue(chr, PROGRESS_RECORD, "da") + 1));
        }
        checkMissions(chr);
    }

    /** Pays mission points up to the weekly mission cap for every mission whose counter reached its need. */
    static void checkMissions(Char chr) {
        if (chr == null || !started(chr)) {
            return;
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!ctx.progressionAllowed(chr)) {
            return;
        }
        if (ctx.governed()) {
            applyProgress(chr, ctx, now, s -> s);
            return;
        }
        for (Mission m : MISSIONS) {
            if ("1".equals(chr.getScriptManager().getQRValue(PROGRESS_RECORD, m.flag()))) {
                continue;
            }
            if (intValue(chr, PROGRESS_RECORD, m.counter()) < m.need()) {
                continue;
            }
            set(chr, PROGRESS_RECORD, m.flag(), "1");
            addExp(chr, MISSION_POINTS);
        }
        syncLegacyMissionQuests(chr);
    }

    /**
     * Buys Challenger Pass points. GMS charges Maple Points; this server charges Cash (unless price is 0). Bought
     * points are capped per week separately from {@code thisWeekExp}, and can optionally be limited to missed
     * mission points from prior weeks ({@code challenger.catchup_missed_only}).
     *
     * @return the line to show the player, whether it worked or not
     */
    public static String buyPoints(Char chr, int points) {
        if (chr == null || !started(chr)) {
            return "The Challenger Pass has not been started.";
        }
        Instant now = nowInstant();
        Context ctx = resolve(chr, now);
        if (!ctx.progressionAllowed(chr)) {
            return "You cannot buy Challenger Pass Points right now.";
        }
        if (points <= 0 || points % EXP_PER_LEVEL != 0) {
            return "Choose a multiple of 100 Challenger Pass Points.";
        }
        Account account = chr.getAccount();
        if (account == null) {
            return "Try again.";
        }
        if (ctx.governed()) {
            return buyPointsGoverned(chr, account, ctx, points, now);
        }
        synchronized (account) {
            resetWeek(chr);
            int lv = intValue(chr, MAIN_RECORD, "lv");
            if (lv >= MAX_LEVEL) {
                return "You have already reached the maximum Challenger Pass level.";
            }
            int bought = intValue(chr, PROGRESS_RECORD, "bp");
            int room = POINTS_PURCHASE_CAP - bought;
            if (points > room) {
                return String.format("You can buy %,d Challenger Pass Points a week: %,d left this week.",
                        POINTS_PURCHASE_CAP, Math.max(0, room));
            }
            int cost = points / EXP_PER_LEVEL * CASH_PER_100_POINTS;
            if (!AccountCash.has(account, cost)) {
                return String.format("That costs %,d Cash. You have %,d.", cost, AccountCash.available(account));
            }
            AccountCash.Deduction spent = AccountCash.deduct(account, cost);
            if (spent == null) {
                return "Not enough Cash.";
            }
            if (spent.total() > 0 && chr.getUser() != null) {
                chr.write(CCashShop.queryCashResult(chr));
            }
            set(chr, PROGRESS_RECORD, "bp", String.valueOf(bought + points));
            grantPurchasedPointsLegacy(chr, points);
            return formatBuyPointsSuccess(points, cost);
        }
    }

    private static String buyPointsGoverned(Char chr, Account account, Context ctx, int points, Instant now) {
        flushPendingKills(chr, ctx, now);
        Rules rules = ctx.rules();
        int weeklyCap = rules.buyPointsWeeklyCap();
        long costLong = (long) (points / EXP_PER_LEVEL) * rules.buyPointsPrice();
        if (costLong > Integer.MAX_VALUE) {
            return "Not enough Cash.";
        }
        int cost = (int) costLong;
        synchronized (account) {
            if (!AccountCash.has(account, cost)) {
                return String.format("That costs %,d Cash. You have %,d.", cost, AccountCash.available(account));
            }
            String weekKey = weekKey(rules.weeklyReset(), now);
            State rolled;
            try {
                rolled = store.update(ctx.run().id(), account.getId(), account.getWorldId(),
                        s -> rolloverIfNeeded(s, weekKey), now.toEpochMilli());
            } catch (SQLException e) {
                log.error("Challenger Pass: buyPoints rollover failed for char {}", chr.getId(), e);
                return "Try again.";
            }
            if (rolled.lv() >= MAX_LEVEL) {
                return "You have already reached the maximum Challenger Pass level.";
            }
            AccountCash.Deduction spent = AccountCash.deduct(account, cost);
            if (spent == null) {
                return "Not enough Cash.";
            }
            BuyPointsResult result;
            try {
                result = store.buyPoints(ctx.run().id(), account.getId(), account.getWorldId(), points, weeklyCap,
                        s -> rules.catchupMissedOnly() ? catchupAllowance(ctx, s, now) : Integer.MAX_VALUE,
                        now.toEpochMilli());
            } catch (SQLException e) {
                AccountCash.refund(account, spent);
                log.error("Challenger Pass: buyPoints failed for char {}", chr.getId(), e);
                return "Try again.";
            } catch (RuntimeException e) {
                AccountCash.refund(account, spent);
                throw e;
            }
            if (!result.bought()) {
                AccountCash.refund(account, spent);
                State current = result.state();
                if (current.lv() >= MAX_LEVEL) {
                    return "You have already reached the maximum Challenger Pass level.";
                }
                int weeklyRoom = Math.max(0, weeklyCap - current.bp());
                if (points > weeklyRoom) {
                    return String.format("You can buy %,d Challenger Pass Points a week: %,d left this week.",
                            weeklyCap, weeklyRoom);
                }
                int allowance = rules.catchupMissedOnly() ? catchupAllowance(ctx, current, now) : weeklyRoom;
                return String.format("You can only catch up on missed weekly mission points: %,d left to buy.",
                        Math.max(0, allowance));
            }
            if (spent.total() > 0 && chr.getUser() != null) {
                chr.write(CCashShop.queryCashResult(chr));
            }
            projectState(chr, ctx, result.state(), now);
            resend(chr, MAIN_RECORD);
            resend(chr, PROGRESS_RECORD);
            return formatBuyPointsSuccess(points, cost);
        }
    }

    private static String formatBuyPointsSuccess(int points, int cost) {
        return cost == 0
                ? String.format("Bought %,d Challenger Pass Points for free.", points)
                : String.format("Bought %,d Challenger Pass Points for %,d Cash.", points, cost);
    }

    /** Bought points raise lv/exp without inflating weekly mission thisWeekExp. */
    private static void grantPurchasedPointsLegacy(Char chr, int amount) {
        if (!started(chr) || amount <= 0) {
            return;
        }
        resetWeek(chr);
        int lv = intValue(chr, MAIN_RECORD, "lv");
        if (lv >= MAX_LEVEL) {
            return;
        }
        int exp = intValue(chr, MAIN_RECORD, "exp") + amount;
        while (exp >= EXP_PER_LEVEL && lv < MAX_LEVEL) {
            exp -= EXP_PER_LEVEL;
            lv++;
        }
        if (lv >= MAX_LEVEL) {
            lv = MAX_LEVEL;
            exp = 0;
        }
        set(chr, MAIN_RECORD, "lv", String.valueOf(lv));
        set(chr, MAIN_RECORD, "exp", String.valueOf(exp));
        int bp = intValue(chr, PROGRESS_RECORD, "bp");
        set(chr, MAIN_RECORD, KEY_CAN_BUY_EXP,
                inPeriod() && lv < MAX_LEVEL && POINTS_PURCHASE_CAP - bp >= EXP_PER_LEVEL ? "1" : "0");
    }

    private static void addExp(Char chr, int amount) {
        if (!started(chr) || amount <= 0) {
            return;
        }
        resetWeek(chr);
        int week = intValue(chr, MAIN_RECORD, "thisWeekExp");
        int room = WEEKLY_EXP_CAP - week;
        if (room <= 0) {
            return;
        }
        amount = Math.min(amount, room);
        int lv = intValue(chr, MAIN_RECORD, "lv");
        int exp = intValue(chr, MAIN_RECORD, "exp") + amount;
        week += amount;
        while (exp >= EXP_PER_LEVEL && lv < MAX_LEVEL) {
            exp -= EXP_PER_LEVEL;
            lv++;
        }
        if (lv >= MAX_LEVEL) {
            lv = MAX_LEVEL;
            exp = 0;
        }
        set(chr, MAIN_RECORD, "lv", String.valueOf(lv));
        set(chr, MAIN_RECORD, "exp", String.valueOf(exp));
        set(chr, MAIN_RECORD, "thisWeekExp", String.valueOf(week));
        if (lv >= MAX_LEVEL) {
            set(chr, MAIN_RECORD, KEY_CAN_BUY_EXP, "0");
        }
    }

    private static void resetWeek(Char chr) {
        String week = weekKey();
        String stored = chr.getScriptManager().getQRValue(PROGRESS_RECORD, "resetDate");
        if (week.equals(stored)) {
            return;
        }
        set(chr, PROGRESS_RECORD, "resetDate", week);
        for (String key : PROGRESS_KEYS) {
            set(chr, PROGRESS_RECORD, key, "0");
        }
        set(chr, PROGRESS_RECORD, "resetDate_da", "");
        set(chr, MAIN_RECORD, "thisWeekExp", "0");
        int lv = intValue(chr, MAIN_RECORD, "lv");
        set(chr, MAIN_RECORD, KEY_CAN_BUY_EXP, inPeriod() && lv < MAX_LEVEL ? "1" : "0");
    }

    private static String weekKey() {
        return ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(WEEK);
    }

    private static String weekKey(String resetRule, Instant at) {
        return ItemBurningMissions.weekStartOf(resetRule, at).toLocalDate().format(WEEK);
    }

    private static State ensureAndSyncStoreForLogin(Char chr, Context ctx, Instant now) {
        int accId = chr.getAccount().getId();
        int worldId = chr.getAccount().getWorldId();
        long nowMs = now.toEpochMilli();
        String weekKey = weekKey(ctx.rules().weeklyReset(), now);
        ChallengerPassPending pending = drainMatchingPending(chr, ctx);
        try {
            if (!ctx.phase().progressionOpen()) {
                if (pending.kills() > 0) {
                    return store.update(ctx.run().id(), accId, worldId,
                            current -> applyPendingKillsToState(current, pending, weekKey, ctx.rules()), nowMs);
                }
                return store.ensure(ctx.run().id(), accId, worldId, nowMs);
            }
            String today = ResetClock.dayOf(nowMs).toString();
            return store.update(ctx.run().id(), accId, worldId, current -> {
                State withPending = applyPendingKillsToState(current, pending, weekKey, ctx.rules());
                State base = rolloverIfNeeded(withPending, weekKey);
                if (!today.equals(base.lastLoginDate())) {
                    base = base.toBuilder().lastLoginDate(today).da(base.da() + 1).build();
                }
                return evaluateMissions(ctx.rules(), base);
            }, nowMs);
        } catch (SQLException e) {
            restorePending(chr, pending);
            log.error("Challenger Pass: login store sync failed for char {}", chr.getId(), e);
            return null;
        }
    }

    private static void applyProgress(Char chr, Context ctx, Instant now, UnaryOperator<State> updater) {
        int accId = chr.getAccount().getId();
        int worldId = chr.getAccount().getWorldId();
        String weekKey = weekKey(ctx.rules().weeklyReset(), now);
        ChallengerPassPending pending = drainMatchingPending(chr, ctx);
        try {
            State next = store.update(ctx.run().id(), accId, worldId, current -> {
                State withPending = applyPendingKillsToState(current, pending, weekKey, ctx.rules());
                State base = rolloverIfNeeded(withPending, weekKey);
                State progressed = updater.apply(base);
                return evaluateMissions(ctx.rules(), progressed);
            }, now.toEpochMilli());
            projectState(chr, ctx, next, now);
        } catch (SQLException e) {
            restorePending(chr, pending);
            log.error("Challenger Pass: progress update failed for char {}", chr.getId(), e);
        }
    }

    private static State rolloverIfNeeded(State current, String weekKey) {
        if (weekKey.equals(current.resetDate())) {
            return current;
        }
        int nextPrior = current.resetDate().isEmpty()
                ? current.priorEarned()
                : Math.addExact(current.priorEarned(), current.thisWeekExp());
        return current.toBuilder()
                .thisWeekExp(0)
                .priorEarned(nextPrior)
                .resetDate(weekKey)
                .lastLoginDate("")
                .da(0)
                .ed(0)
                .mp(0)
                .wb(0)
                .m0(0)
                .bp(0)
                .missionsMask(0)
                .build();
    }

    private static State evaluateMissions(Rules rules, State state) {
        int cap = rules.weeklyExpCap();
        int pointsPerMission = rules.pointsPerMission();
        int lv = state.lv();
        int exp = state.exp();
        int weekExp = state.thisWeekExp();
        int mask = state.missionsMask();
        boolean changed = false;
        for (int i = 0; i < MISSIONS.size(); i++) {
            int bit = 1 << i;
            if ((mask & bit) != 0) {
                continue;
            }
            Mission m = MISSIONS.get(i);
            if (m.value(state) < m.need()) {
                continue;
            }
            mask |= bit;
            changed = true;
            int room = Math.max(0, cap - weekExp);
            int gain = Math.min(pointsPerMission, room);
            if (gain > 0) {
                weekExp += gain;
                exp += gain;
                while (exp >= EXP_PER_LEVEL && lv < MAX_LEVEL) {
                    exp -= EXP_PER_LEVEL;
                    lv++;
                }
                if (lv >= MAX_LEVEL) {
                    lv = MAX_LEVEL;
                    exp = 0;
                }
            }
        }
        return !changed ? state : state.toBuilder()
                .lv(lv)
                .exp(exp)
                .thisWeekExp(weekExp)
                .missionsMask(mask)
                .build();
    }

    private static int catchupAllowance(Context ctx, State state, Instant now) {
        ZonedDateTime startWeek = ItemBurningMissions.weekStartOf(ctx.rules().weeklyReset(),
                ctx.run().config().start());
        ZonedDateTime currentWeek = ItemBurningMissions.weekStartOf(ctx.rules().weeklyReset(), now);
        long elapsedWeeks = Math.max(0L, ChronoUnit.WEEKS.between(startWeek, currentWeek));
        long totalAllowed = (long) ctx.rules().weeklyExpCap() * elapsedWeeks - state.priorEarned() - state.totalBought();
        if (totalAllowed <= 0L) {
            return 0;
        }
        return totalAllowed > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) totalAllowed;
    }

    private static boolean canBuyPoints(Context ctx, State state, Instant now) {
        if (!ctx.phase().progressionOpen() || state.lv() >= MAX_LEVEL) {
            return false;
        }
        int weeklyRoom = ctx.rules().buyPointsWeeklyCap() - state.bp();
        if (weeklyRoom < EXP_PER_LEVEL) {
            return false;
        }
        return !ctx.rules().catchupMissedOnly() || catchupAllowance(ctx, state, now) >= EXP_PER_LEVEL;
    }

    private static State loadOptional(Char chr, Context ctx) {
        if (chr == null || chr.getAccount() == null || ctx.run() == null) {
            return null;
        }
        try {
            return store.load(ctx.run().id(), chr.getAccount().getId(), chr.getAccount().getWorldId()).orElse(null);
        } catch (SQLException e) {
            log.error("Challenger Pass: store load failed for char {}", chr.getId(), e);
            return null;
        }
    }

    private static void projectState(Char chr, Context ctx, State s, Instant now) {
        ScriptManagerImpl sm = chr.getScriptManager();
        Map<String, String> main = new LinkedHashMap<>();
        main.put("start", "1");
        main.put("lv", String.valueOf(s.lv()));
        main.put("exp", String.valueOf(s.exp()));
        main.put("thisWeekExp", String.valueOf(s.thisWeekExp()));
        main.put(KEY_CAN_BUY_EXP, canBuyPoints(ctx, s, now) ? "1" : "0");
        writeQuestExIfChanged(sm, MAIN_RECORD, main);

        Map<String, String> progress = new LinkedHashMap<>();
        progress.put("resetDate", s.resetDate().isEmpty() ? weekKey(ctx.rules().weeklyReset(), now) : s.resetDate());
        progress.put("da", String.valueOf(s.da()));
        progress.put("ed", String.valueOf(s.ed()));
        progress.put("mp", String.valueOf(s.mp()));
        progress.put("wb", String.valueOf(s.wb()));
        progress.put("m0", String.valueOf(s.m0()));
        progress.put("bp", String.valueOf(s.bp()));
        for (int i = 0; i < MISSIONS.size(); i++) {
            progress.put(MISSIONS.get(i).flag(), s.isMissionCompleted(i) ? "1" : "0");
        }
        writeQuestExIfChanged(sm, PROGRESS_RECORD, progress);

        projectTrack(sm, NORMAL_RECORD, s, PassTrack.NORMAL);
        projectTrack(sm, EXP_RECORD, s, PassTrack.EXP);
        projectTrack(sm, PREMIUM_RECORD, s, PassTrack.PREMIUM);
        syncMissionQuests(chr, s.da(), s.ed(), s.mp(), s.wb(), s.m0());
    }

    private static void projectTrack(ScriptManagerImpl sm, int recordId, State s, PassTrack track) {
        Map<String, String> values = new LinkedHashMap<>();
        if (track != PassTrack.NORMAL) {
            values.put(KEY_ACTIVE, s.isTrackActive(track) ? "1" : "0");
            values.put(KEY_PURCHASED, s.isTrackPurchased(track) ? "1" : "0");
        }
        for (int lv = 1; lv <= MAX_LEVEL; lv++) {
            values.put("r" + lv, s.isClaimed(track, lv) ? "1" : "0");
        }
        writeQuestExIfChanged(sm, recordId, values);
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

    private static void syncLegacyMissionQuests(Char chr) {
        syncMissionQuests(chr,
                intValue(chr, PROGRESS_RECORD, "da"),
                intValue(chr, PROGRESS_RECORD, "ed"),
                intValue(chr, PROGRESS_RECORD, "mp"),
                intValue(chr, PROGRESS_RECORD, "wb"),
                intValue(chr, PROGRESS_RECORD, "m0"));
    }

    /** Creates, updates, completes, and weekly-resets mission quests 506179..506189 read by UI 1801. */
    private static void syncMissionQuests(Char chr, int da, int ed, int mp, int wb, int m0) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        for (Mission m : MISSIONS) {
            int val = switch (m.counter()) {
                case "da" -> da;
                case "ed" -> ed;
                case "mp" -> mp;
                case "wb" -> wb;
                default -> m0;
            };
            QuestStatus desiredStatus = val >= m.need() ? QuestStatus.Completed : QuestStatus.Started;
            String cappedStr = String.valueOf(Math.min(val, m.need()));
            Quest q = qm.getQuestById(m.questId());
            if (q == null) {
                q = QuestData.createQuestFromId(m.questId());
                if (q == null) {
                    q = new Quest(m.questId(), desiredStatus);
                }
                q.setStatus(desiredStatus);
                if (desiredStatus == QuestStatus.Completed) {
                    q.setCompletedTime(FileTime.currentTime());
                }
                if (m.mode() == CounterMode.RECORD) {
                    q.setQrValue(cappedStr);
                }
                qm.addRecord(q);
                if (m.mode() == CounterMode.EX) {
                    q.putPropertiesEx(Map.of(KEY_KILL_COUNTER, cappedStr));
                    chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
                }
                continue;
            }
            boolean statusChanged = q.getStatus() != desiredStatus;
            boolean valueChanged = false;
            if (statusChanged) {
                q.setStatus(desiredStatus);
                q.setCompletedTime(desiredStatus == QuestStatus.Completed ? FileTime.currentTime() : null);
            }
            if (m.mode() == CounterMode.RECORD) {
                if (!cappedStr.equals(q.getQRValue())) {
                    q.setQrValue(cappedStr);
                    valueChanged = true;
                }
            } else if (m.mode() == CounterMode.EX) {
                if (!cappedStr.equals(q.getPropertyEx(KEY_KILL_COUNTER))) {
                    q.putPropertiesEx(Map.of(KEY_KILL_COUNTER, cappedStr));
                    chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
                }
            }
            if (statusChanged || valueChanged) {
                qm.sendRecord(q);
            }
        }
    }

    /**
     * @return null when this character can participate in or open Challenger Pass, otherwise a user-facing refusal
     * reason (closed run, Challenger-only world, or below the minimum level)
     */
    public static String refusalReason(Char chr) {
        if (chr == null) {
            return "Challenger Pass is not currently open.";
        }
        return refusalReason(chr, resolve(chr, nowInstant()));
    }

    private static String refusalReason(Char chr, Context ctx) {
        return switch (ctx.mode()) {
            case GOVERNED -> {
                if (!ctx.phase().claimsOpen()) {
                    yield "Challenger Pass is not currently open.";
                }
                if (!ctx.worldAllowed(chr)) {
                    yield "Challenger Pass is only available in Challenger World.";
                }
                int minLevel = ctx.rules().minLevel();
                if (chr.getLevel() < minLevel) {
                    yield "Only Lv. " + minLevel + "+ characters can participate in Challenger Pass.";
                }
                yield null;
            }
            case CLOSED_BY_RUN -> "Challenger Pass is not currently open.";
            case LEGACY -> {
                if (!inPeriod()) {
                    yield "Challenger Pass is not currently open.";
                }
                if (!ChallengerWorld.isChallenger(chr)) {
                    yield "Challenger Pass is only available in Challenger World.";
                }
                if (chr.getLevel() < MIN_LEVEL) {
                    yield "Only Lv. " + MIN_LEVEL + "+ characters can participate in Challenger Pass.";
                }
                yield null;
            }
        };
    }

    /**
     * Whether the pass runs for this character: governed by an active/claim-only run matching its world scope and
     * min level, or legacy Challenger World at Lv. 260+ inside the period of Event List group 1, entry 1.
     */
    public static boolean eligible(Char chr) {
        if (chr == null) {
            return false;
        }
        return eligible(chr, resolve(chr, nowInstant()));
    }

    private static boolean eligible(Char chr, Context ctx) {
        return switch (ctx.mode()) {
            case GOVERNED -> ctx.phase().claimsOpen() && ctx.worldAllowed(chr)
                    && chr.getLevel() >= ctx.rules().minLevel();
            case CLOSED_BY_RUN -> false;
            case LEGACY -> ChallengerWorld.isChallenger(chr) && chr.getLevel() >= MIN_LEVEL && inPeriod();
        };
    }

    /** The Event List entry's period in the server's time zone; closed without the entry. */
    static boolean inPeriod() {
        EventList.Entry entry = EventList.find(EVENT_CATEGORY, EVENT_ID);
        if (entry == null) {
            return false;
        }
        String key = entry.start() + "|" + entry.end();
        if (!key.equals(cachedPeriod)) {
            // parsed once per entry: this runs on the kill path, next to every near-level mob that dies
            cachedStart = entry.start().isBlank() ? null : LocalDateTime.parse(entry.start(), EVENT_DATE);
            cachedEnd = entry.end().isBlank() ? null : LocalDateTime.parse(entry.end(), EVENT_DATE).plusMinutes(1);
            cachedPeriod = key;
        }
        LocalDateTime now = ResetClock.now().toLocalDateTime();
        return (cachedStart == null || !now.isBefore(cachedStart)) && (cachedEnd == null || now.isBefore(cachedEnd));
    }

    private static void ensure(Char chr) {
        ScriptManagerImpl sm = chr.getScriptManager();
        if (isEmpty(sm.getQRValue(MAIN_RECORD, "start"))) {
            sm.setQuestEx(MAIN_RECORD, Map.of(
                    "start", "1",
                    "lv", "0",
                    "exp", "0",
                    KEY_CAN_BUY_EXP, "1",
                    "thisWeekExp", "0"));
        }
        if (isEmpty(sm.getQRValue(PROGRESS_RECORD, "resetDate"))) {
            resetWeekForNewRecord(chr);
        }
        if (isEmpty(sm.getQRValue(EXP_RECORD, KEY_ACTIVE))) {
            sm.setQRValue(EXP_RECORD, KEY_ACTIVE, "0");
        }
        if (isEmpty(sm.getQRValue(PREMIUM_RECORD, KEY_ACTIVE))) {
            sm.setQRValue(PREMIUM_RECORD, KEY_ACTIVE, "0");
        }
        startMainRecord(chr);
    }

    private static void resetWeekForNewRecord(Char chr) {
        ScriptManagerImpl sm = chr.getScriptManager();
        Map<String, String> values = new LinkedHashMap<>();
        values.put("resetDate", weekKey());
        for (String key : PROGRESS_KEYS) {
            values.put(key, "0");
        }
        sm.setQuestEx(PROGRESS_RECORD, values);
    }

    private static boolean started(Char chr) {
        return "1".equals(chr.getScriptManager().getQRValue(MAIN_RECORD, "start"));
    }

    private static void resend(Char chr, int record) {
        String value = chr.getScriptManager().getQRValue(record);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(record, value, true);
        }
    }

    private static int intValue(Char chr, int record, String key) {
        String value = chr.getScriptManager().getQRValue(record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static PassTrack passTrackOf(String track) {
        return switch (track) {
            case TRACK_EXP -> PassTrack.EXP;
            case TRACK_PREMIUM -> PassTrack.PREMIUM;
            default -> PassTrack.NORMAL;
        };
    }

    private static String trackNameOf(PassTrack track) {
        return switch (track) {
            case EXP -> TRACK_EXP;
            case PREMIUM -> TRACK_PREMIUM;
            default -> TRACK_NORMAL;
        };
    }

    private static int recordForTrack(String track) {
        return switch (track) {
            case TRACK_EXP -> EXP_RECORD;
            case TRACK_PREMIUM -> PREMIUM_RECORD;
            default -> NORMAL_RECORD;
        };
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
