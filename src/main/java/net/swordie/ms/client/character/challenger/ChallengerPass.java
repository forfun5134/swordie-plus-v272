package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.eventlist.EventList;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Challenger Pass (Event List category 1, event 1, window 1800; UI.wz/UIWindowEvent4.img/2606ChallengersPass).
 *
 * <p>Records: 506175 (start, lv, exp, thisWeekExp, canBuyExp, scrollPos), 506195 (mission progress: da, ed, mp, wb, m0,
 * c1..c11, resetDate) and the three reward tracks 506176 normal, 506177 exp support, 506178 premium (r1..r30).
 * The window's gauge max is 100, so one level is 100 pass exp; the weekly pass points cap is 500.
 *
 * <p>Reward items and claim button ids are in resources/data/challenger-pass-272.tsv, extracted from the window's
 * rewardSlot itemslots (normal/exp/premium, levels 1..30).
 */
public final class ChallengerPass {

    public static final int WINDOW = 1800;

    static final int MAIN_RECORD = 506175;
    static final int PROGRESS_RECORD = 506195;

    /**
     * The pass's weekly missions (Quest.wz 506179-506189): the counter they read from {@link #PROGRESS_RECORD},
     * the value it needs, and the flag that marks it paid. Each one pays {@link #MISSION_POINTS} once a week.
     */
    private record Mission(String counter, int need, String flag) {
    }

    private static final java.util.List<Mission> MISSIONS = java.util.List.of(
            new Mission("da", 1, "c1"), new Mission("da", 3, "c2"), new Mission("da", 5, "c3"),
            new Mission("ed", 1, "c4"), new Mission("mp", 7, "c5"),
            new Mission("wb", 6, "c6"), new Mission("wb", 12, "c7"),
            new Mission("m0", 10_000, "c8"), new Mission("m0", 20_000, "c9"),
            new Mission("m0", 30_000, "c10"), new Mission("m0", 40_000, "c11"));
    static final int MISSION_POINTS = 100;
    static final int NORMAL_RECORD = 506176;
    static final int EXP_RECORD = 506177;
    static final int PREMIUM_RECORD = 506178;

    private static final int EXP_PER_LEVEL = 100;
    private static final int WEEKLY_EXP_CAP = 500;
    /** Bought points are capped separately from earned ones: 1,000 a week, 100 points per 1,000 (GMS's dialog). */
    private static final int POINTS_PURCHASE_CAP = 1_000;
    private static final int CASH_PER_100_POINTS = 1_000;
    /** The pass's weekly mission list (UI.wz UIWindowEvent4.img/2606ChallengersPassMissionList). */
    public static final int MISSION_WINDOW = 1801;
    private static final int MAX_LEVEL = 30;
    private static final int NEAR_LEVEL = 20;
    /** Etc.wz Commodity 130000122/123: the two passes cost 19,800 Cash each. */
    private static final int SUPPORT_CASH_COST = 19800;
    private static final int SUPPORT_SKILL = 80000894;
    public static final int EXP_PASS_ITEM = 5681480;
    public static final int PREMIUM_PASS_ITEM = 5681481;
    /** The Cash Shop commodity serial numbers of the two pass items. */
    public static final int EXP_PASS_SN = 130000122;
    public static final int PREMIUM_PASS_SN = 130000123;

    private static final int BUTTON_MISSIONS = 1011;
    private static final int BUTTON_BUY_POINTS = 1012;
    private static final int BUTTON_CLAIM_ALL = 9999;
    private static final int BUTTON_BUY_EXP_SUPPORT = 3000;
    private static final int BUTTON_BUY_PREMIUM = 4000;
    private static final int BUTTON_NORMAL_TRACK = 2200;
    private static final int BUTTON_EXP_TRACK = 3200;
    private static final int BUTTON_PREMIUM_TRACK = 4200;
    private static final int NEAR_LEVEL_KILL_CAP = 40000;
    private static final int ADMIN_NPC = 9010000;

    private static final DateTimeFormatter WEEK = DateTimeFormatter.ofPattern("yy/MM/dd");
    private static final DateTimeFormatter EVENT_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    /** Challenger Pass, Lv. 260+ characters, 202611111400 to 202702092359 (server time). */
    private static final int EVENT_CATEGORY = 1;
    private static final int EVENT_ID = 1;
    private static final int MIN_LEVEL = 260;
    /** The entry's period, parsed once (blank/null when the entry has no bound). */
    private static volatile String cachedPeriod;
    private static volatile LocalDateTime cachedStart;
    private static volatile LocalDateTime cachedEnd;

    private static final String[] PROGRESS_KEYS = {"da", "ed", "mp", "wb", "m0", "bp",
            "c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8", "c9", "c10", "c11"};

    record Reward(String track, int level, int item, int count) {
    }

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("challenger-pass-272", t -> t.rows()
            .stream().map(r -> new Reward(r.str("track").trim(), r.i("level"), r.i("item"), r.i("count"))).toList());

    private ChallengerPass() {
    }

    public static void start(Char chr) {
        if (!eligible(chr)) {
            return;
        }
        ensure(chr);
        open(chr);
    }

    public static void open(Char chr) {
        if (!eligible(chr)) {
            return;
        }
        ensure(chr);
        sync(chr);
        chr.write(FieldPacket.openUI(WINDOW));
    }

    /** Channel entries re-send the records whole, as the client drops them on the new connection. */
    public static void sync(Char chr) {
        if (chr.getQuestManager() == null || !eligible(chr)) {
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
        if (chr.getQuestManager() == null || !eligible(chr)) {
            return;
        }
        ensure(chr);
        if (started(chr)) {
            startMainRecord(chr);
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
        if (ui != WINDOW || !started(chr) || !eligible(chr)) {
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
        if (!claimTrack(chr, button, BUTTON_NORMAL_TRACK, "normal")
                && !claimTrack(chr, button, BUTTON_EXP_TRACK, "exp")) {
            claimTrack(chr, button, BUTTON_PREMIUM_TRACK, "premium");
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

    /** Near-level kills fill the weekly pass points (500 a week); every 100 points is one level. */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (credited.size() != 1) {
            return;
        }
        Char chr = credited.get(0);
        if (!started(chr) || !eligible(chr)
                || Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL) {
            return;
        }
        // the window's "Enemies Near Your Level" reads 506195 m0; it is separate from the pass's own points
        int kills = Math.min(NEAR_LEVEL_KILL_CAP, intValue(chr, PROGRESS_RECORD, "m0") + 1);
        set(chr, PROGRESS_RECORD, "m0", String.valueOf(kills));
        checkMissions(chr);
    }

    private static int claimAll(Char chr) {
        int claimed = 0;
        for (Reward reward : REWARDS.get()) {
            if (claimInternal(chr, reward)) {
                claimed++;
            }
        }
        return claimed;
    }

    private static void claim(Char chr, String track, int level) {
        Reward reward = REWARDS.get().stream()
                .filter(r -> r.track().equals(track) && r.level() == level).findFirst().orElse(null);
        if (reward == null) {
            return;
        }
        if (!claimInternal(chr, reward)) {
            String reason = switch (track) {
                case "exp" -> isActive(chr, EXP_RECORD) ? "not reached yet or already claimed" : "EXP Support is not active";
                case "premium" -> isActive(chr, PREMIUM_RECORD) ? "not reached yet or already claimed" : "Premium Support is not active";
                default -> "not reached yet or already claimed";
            };
            chr.chatMessage("Challenger Pass reward unavailable: " + reason + ".");
        }
    }

    private static boolean claimInternal(Char chr, Reward reward) {
        if (!eligible(chr)) {
            return false;
        }
        int trackRecord = switch (reward.track()) {
            case "exp" -> EXP_RECORD;
            case "premium" -> PREMIUM_RECORD;
            default -> NORMAL_RECORD;
        };
        if ((reward.track().equals("exp") || reward.track().equals("premium")) && !isActive(chr, trackRecord)) {
            return false;
        }
        int lv = intValue(chr, MAIN_RECORD, "lv");
        String claimed = chr.getScriptManager().getQRValue(trackRecord, "r" + reward.level());
        if (lv < reward.level() || "1".equals(claimed)) {
            return false;
        }
        // the marker first: a gift box that fails to save must not leave the reward claimable again
        set(chr, trackRecord, "r" + reward.level(), "1");
        EventGifts.give(chr, reward.item(), reward.count(),
                String.format("Challenger Pass Lv.%d %s reward", reward.level(),
                        reward.track().equals("normal") ? "" : reward.track() + " "));
        return true;
    }

    /** The window's Purchase buttons: a confirmation dialog, then the direct Cash charge. */
    private static void purchase(Char chr, boolean premium) {
        chr.getScriptManager().startScript(ADMIN_NPC, "challengerPass2606_buy", ScriptType.Npc,
                Map.of("premium", premium ? 1 : 0));
    }

    /**
     * Charges 19,800 Cash for a pass and activates it. Both passes are also sold in the Cash Shop (commodities
     * 130000122/123); this is the window's shortcut and follows the same NX order as the Cash Shop.
     *
     * @return the line to show the player, whether it worked or not
     */
    public static String buyWithCash(Char chr, boolean premium) {
        int record = premium ? PREMIUM_RECORD : EXP_RECORD;
        String name = premium ? "Challenger Premium Pass" : "Challenger EXP Pass";
        if (isActive(chr, record) || isPurchased(chr, record)) {
            return name + " is already active.";
        }
        if (premium && !isActive(chr, EXP_RECORD)) {
            return "Buy the Challenger EXP Pass first.";
        }
        var account = chr.getAccount();
        if (account == null) {
            return "Try again.";
        }
        long have = (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
        if (have < SUPPORT_CASH_COST) {
            return String.format("The %s costs %,d Cash. You have %,d.", name, SUPPORT_CASH_COST, have);
        }
        boolean prepaidFirst = ServerFeatures.forAccount(account)
                .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID);
        int prepaid = Math.max(0, account.getNxPrepaid());
        int credit = Math.max(0, account.getNxCredit());
        int fromPrepaid = prepaidFirst ? Math.min(SUPPORT_CASH_COST, prepaid)
                : Math.max(0, SUPPORT_CASH_COST - credit);
        int fromCredit = SUPPORT_CASH_COST - fromPrepaid;
        if (fromPrepaid > prepaid || fromCredit > credit) {
            return "Not enough Cash.";
        }
        account.setNxPrepaid(prepaid - fromPrepaid);
        account.setNxCredit(credit - fromCredit);
        chr.write(CCashShop.queryCashResult(chr));
        activateTrack(chr, record, name);
        return name + " activated: Special Challenger Pass Support.";
    }

    /** Marks a pass bought from the Cash Shop, before the player double-clicks it in the Cash inventory. */
    public static void markPurchased(Char chr, int sn) {
        int record = recordForSn(sn);
        if (record != 0) {
            set(chr, record, "purchased", "1");
        }
    }

    /** @return whether this account already bought or activated the pass with this commodity serial number */
    public static boolean boughtBySn(Char chr, int sn) {
        int record = recordForSn(sn);
        return record != 0 && (isActive(chr, record) || isPurchased(chr, record));
    }

    /** Why the Cash Shop may not sell this pass now, or null when it may. */
    public static String cashShopRefusal(Char chr, int sn) {
        int record = recordForSn(sn);
        if (record == 0) {
            return null;
        }
        String name = record == EXP_RECORD ? "Challenger EXP Pass" : "Challenger Premium Pass";
        if (isActive(chr, record) || isPurchased(chr, record)) {
            return name + " is already active.";
        }
        if (record == PREMIUM_RECORD && !isActive(chr, EXP_RECORD)) {
            return "Buy the Challenger EXP Pass first.";
        }
        return null;
    }

    private static int recordForSn(int sn) {
        return switch (sn) {
            case EXP_PASS_SN -> EXP_RECORD;
            case PREMIUM_PASS_SN -> PREMIUM_RECORD;
            default -> 0;
        };
    }

    private static boolean isPurchased(Char chr, int record) {
        return "1".equals(chr.getScriptManager().getQRValue(record, "purchased"));
    }

    /** Double-clicking the Cash Shop pass item activates its track; the pass is kept when it can't be used yet. */
    public static void useCashPass(Char chr, Item item) {
        int record = item.getItemId() == EXP_PASS_ITEM ? EXP_RECORD : PREMIUM_RECORD;
        String name = item.getItemId() == EXP_PASS_ITEM ? "Challenger EXP Pass" : "Challenger Premium Pass";
        String refusal = useRefusal(chr, record, name);
        if (refusal != null) {
            chr.chatMessage(refusal);
            chr.dispose();
            return;
        }
        chr.consumeItem(item, 1);
        activateTrack(chr, record, name);
    }

    private static String useRefusal(Char chr, int record, String name) {
        if (!eligible(chr)) {
            return "The Challenger Pass is for Challenger World characters at Lv. " + MIN_LEVEL + " or higher while it runs.";
        }
        if (isActive(chr, record)) {
            return name + " is already active.";
        }
        if (record == PREMIUM_RECORD && !isActive(chr, EXP_RECORD)) {
            return "Use the Challenger EXP Pass first.";
        }
        return null;
    }

    private static void activateTrack(Char chr, int record, String name) {
        if (isActive(chr, record)) {
            chr.chatMessage(name + " is already active.");
            return;
        }
        set(chr, record, "purchased", "1");
        set(chr, record, "active", "1");
        // the Premium pass's Cash Shop CheckQuest is the EXP record and reads a quest in progress, not completed
        if (chr.getQuestManager() != null) {
            var quest = chr.getQuestManager().getQuestById(record);
            if (quest != null && quest.getStatus() != QuestStatus.Started) {
                quest.setStatus(QuestStatus.Started);
                chr.getQuestManager().sendRecord(quest);
            }
        }
        if (chr.getSkill(SUPPORT_SKILL) == null) {
            chr.addSkill(SUPPORT_SKILL, 1, 1);
        }
        chr.chatMessage(name + " activated: Special Challenger Pass Support.");
    }

    private static boolean isActive(Char chr, int record) {
        return "1".equals(chr.getScriptManager().getQRValue(record, "active"));
    }

    /**
     * Counts the character's login for the day (the pass's "Log In" missions read {@code da}), then pays every
     * mission whose counter has reached its need.
     */
    public static void onLoginDay(Char chr) {
        if (!started(chr)) {
            return;
        }
        resetWeek(chr);
        String today = java.time.LocalDate.now(java.time.ZoneId.of("UTC")).toString();
        if (!today.equals(chr.getScriptManager().getQRValue(PROGRESS_RECORD, "resetDate_da"))) {
            set(chr, PROGRESS_RECORD, "resetDate_da", today);
            set(chr, PROGRESS_RECORD, "da", String.valueOf(intValue(chr, PROGRESS_RECORD, "da") + 1));
        }
        checkMissions(chr);
    }

    /** a weekly boss clear counts for the two "Defeat a Weekly Boss" missions */
    public static void onWeeklyBoss(Char chr) {
        if (!started(chr)) {
            return;
        }
        resetWeek(chr);
        set(chr, PROGRESS_RECORD, "wb", String.valueOf(intValue(chr, PROGRESS_RECORD, "wb") + 1));
        checkMissions(chr);
    }

    /** Pays 100 points for every mission whose counter reached its need and whose flag is clear. */
    static void checkMissions(Char chr) {
        if (!started(chr)) {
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
            grantPoints(chr, MISSION_POINTS);
        }
    }

    /**
     * Buys Challenger Pass points. GMS charges Maple Points (1,000 for 100 points); this server has no Maple Points,
     * so it charges Cash, the same substitution the Weekly Progression Pass uses. Bought points are capped at 1,000 a
     * week, separately from the points the missions pay.
     *
     * @return the line to show the player, whether it worked or not
     */
    public static String buyPoints(Char chr, int points) {
        if (!started(chr)) {
            return "The Challenger Pass has not been started.";
        }
        if (points <= 0 || points % 100 != 0) {
            return "Choose a multiple of 100 Challenger Pass Points.";
        }
        resetWeek(chr);
        int bought = intValue(chr, PROGRESS_RECORD, "bp");
        int room = POINTS_PURCHASE_CAP - bought;
        if (points > room) {
            return String.format("You can buy %,d Challenger Pass Points a week: %,d left this week.",
                    POINTS_PURCHASE_CAP, Math.max(0, room));
        }
        int cost = points / 100 * CASH_PER_100_POINTS;
        Account account = chr.getAccount();
        if (account == null) {
            return "Try again.";
        }
        long have = (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
        if (have < cost) {
            return String.format("That costs %,d Cash. You have %,d.", cost, have);
        }
        int fromPrepaid = (int) Math.min(cost, Math.max(0, account.getNxPrepaid()));
        account.setNxPrepaid(account.getNxPrepaid() - fromPrepaid);
        account.setNxCredit(account.getNxCredit() - (cost - fromPrepaid));
        set(chr, PROGRESS_RECORD, "bp", String.valueOf(bought + points));
        grantPoints(chr, points);
        return String.format("Bought %,d Challenger Pass Points for %,d Cash.", points, cost);
    }

    /** Adds pass points without the weekly cap the kills use (missions and purchases are capped on their own). */
    private static void grantPoints(Char chr, int amount) {
        if (!started(chr) || amount <= 0) {
            return;
        }
        resetWeek(chr);
        int lv = intValue(chr, MAIN_RECORD, "lv");
        int exp = intValue(chr, MAIN_RECORD, "exp") + amount;
        while (exp >= EXP_PER_LEVEL && lv < MAX_LEVEL) {
            exp -= EXP_PER_LEVEL;
            lv++;
        }
        set(chr, MAIN_RECORD, "lv", String.valueOf(lv));
        set(chr, MAIN_RECORD, "exp", String.valueOf(exp));
        set(chr, MAIN_RECORD, "thisWeekExp", String.valueOf(intValue(chr, MAIN_RECORD, "thisWeekExp") + amount));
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
        set(chr, MAIN_RECORD, "lv", String.valueOf(lv));
        set(chr, MAIN_RECORD, "exp", String.valueOf(exp));
        set(chr, MAIN_RECORD, "thisWeekExp", String.valueOf(week));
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
        set(chr, MAIN_RECORD, "thisWeekExp", "0");
    }

    private static String weekKey() {
        return ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(WEEK);
    }

    /**
     * Whether the pass runs for this character: a Challenger World character at Lv. 260+, inside the
     * entry's period. A missing entry closes the pass, as it does for every event window.
     */
    static boolean eligible(Char chr) {
        return ChallengerWorld.isChallenger(chr) && chr.getLevel() >= MIN_LEVEL && inPeriod();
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
            sm.setQRValue(MAIN_RECORD, "start", "1");
            sm.setQRValue(MAIN_RECORD, "lv", "0");
            sm.setQRValue(MAIN_RECORD, "exp", "0");
            sm.setQRValue(MAIN_RECORD, "canBuyExp", "1");
            sm.setQRValue(MAIN_RECORD, "thisWeekExp", "0");
        }
        if (isEmpty(sm.getQRValue(PROGRESS_RECORD, "resetDate"))) {
            resetWeekForNewRecord(chr);
        }
        if (isEmpty(sm.getQRValue(EXP_RECORD, "active"))) {
            sm.setQRValue(EXP_RECORD, "active", "0");
        }
        if (isEmpty(sm.getQRValue(PREMIUM_RECORD, "active"))) {
            sm.setQRValue(PREMIUM_RECORD, "active", "0");
        }
        startMainRecord(chr);
    }

    private static void resetWeekForNewRecord(Char chr) {
        ScriptManagerImpl sm = chr.getScriptManager();
        sm.setQRValue(PROGRESS_RECORD, "resetDate", weekKey());
        for (String key : PROGRESS_KEYS) {
            sm.setQRValue(PROGRESS_RECORD, key, "0");
        }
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

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
