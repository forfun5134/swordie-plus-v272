package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.LuxeSaunaPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.function.Supplier;

/**
 * Luxe Sauna (VIP Sauna), a GMS v272 event (UIVipSauna/info/eventDate): charged time is spent in the Luxe Sauna Room
 * (993263300), which gives a fixed EXP every 5 seconds. Read from the 272.3 client (code 0x145DBC000-0x145DD3500):
 *
 * <ul>
 *   <li>The windows have no packet of their own: they read quest-ex records. 600190 holds the time (bonusCoupon ticks
 *       charged, bonusUsed ticks spent; time left = their difference x 5 s), weekCnt (Maple Point charges this week,
 *       shown as 48 - weekCnt / 48) and useItemID (the coupon the coupon window counts). 600191 holds bonusTotal (total
 *       charged ticks) and the total charge time rewards (keys 30/100/200/500 = 1 once claimed, UIVipSauna/info/reward).
 *       102109 exitLevel is the Auto-Exit level; 102967 is the result window's record, shown on the next map entry
 *       while exist=1 (then the client sends In 1221).</li>
 *   <li>Windows: 1874 main, 1875 the room's own, 1876 result, 1877 rewards, 1878 Maple Point charge, 1879 coupon
 *       charge. Buttons with btnScript come as UI_BUTTON_REQUEST: 2000 enter, 2001 exit, 2006/2007 rewards, 2008
 *       charge, 1001 help, and 10000 + n a reward in 1877.</li>
 *   <li>Charge: In 1215 (int count, 3,000 Maple Points for 720 ticks, 48 a week) and In 1216 (int count of the
 *       useItemID coupon, 360 ticks each). The client lets a charge pass the event's end by at most one unit.</li>
 *   <li>The room (Etc.wz AutoIncField.img/2): a tick each 5 s gives exp/bonusTable at the level (table is 0), and Out
 *       2717 tells the room window the EXP gained so far. It ends when the time runs out, at Lv. 300, or at the
 *       Auto-Exit level.</li>
 * </ul>
 *
 * <p>The account shares the total charge time (UIVipSauna/VIPSaunaReward/top/button:timeDesc) and the time left as
 * well (GMS: the coupon question says so, and every character of one account logs in with the same 600190). Both are
 * kept in luxe_sauna_account: copied into the character's 600190 and 600191 at login, saved on each charge and stay.
 */
public final class LuxeSauna {

    private static final Logger log = LogManager.getLogger(LuxeSauna.class);

    public static final int ROOM = 993263300;

    public static final int UI_MAIN = 1874;
    public static final int UI_ROOM = 1875;
    public static final int UI_REWARD = 1877;
    public static final int UI_CHARGE_MP = 1878;
    public static final int UI_CHARGE_COUPON = 1879;

    static final int BUTTON_HELP = 1001;
    static final int BUTTON_ENTER = 2000;
    static final int BUTTON_EXIT = 2001;
    static final int BUTTON_REWARD_LOCKED = 2006;
    static final int BUTTON_REWARD = 2007;
    static final int BUTTON_CHARGE = 2008;
    static final int BUTTON_CLAIM = 10000;

    static final int RECORD = 600190;
    static final int TOTAL_RECORD = 600191;
    static final int EXIT_RECORD = 102109;
    static final int RESULT_RECORD = 102967;
    /** Server-only: the map to go back to from the room. */
    static final int RETURN_RECORD = 89999977;

    static final String COUPON = "bonusCoupon";
    static final String USED = "bonusUsed";
    static final String WEEK_COUNT = "weekCnt";
    static final String USE_ITEM = "useItemID";
    /** Ours, beside the client's keys: the week weekCnt counts (its first day, yyyyMMdd). */
    static final String WEEK = "week";
    static final String TOTAL = "bonusTotal";
    static final String EXIT_LEVEL = "exitLevel";

    static final int TICK_SECONDS = 5;
    /** How long a character the room refuses stays before being sent back. */
    private static final long REFUSED_LEAVE_DELAY_MS = 3000;
    static final int MP_PRICE = 3000;
    static final int MP_TICKS = 720;
    static final int COUPON_TICKS = 360;
    static final int WEEKLY_MP_CHARGES = 48;
    static final int MIN_LEVEL = 101;
    static final int MAX_LEVEL = 300;
    static final LocalDateTime START = LocalDateTime.of(2026, 11, 11, 0, 0);
    static final LocalDateTime END = LocalDateTime.of(2027, 6, 8, 23, 59);
    /** "Every Wednesday at 12:00 AM UTC" (v264 32522.txt:5669, v272 47132.txt:6829). */
    static final DayOfWeek WEEK_RESET = DayOfWeek.WEDNESDAY;
    static final int[] COUPONS = {2638457, 2831211};
    static final int SPEAKER = 9063353;
    static final int DEFAULT_RETURN = FieldConstants.HENESYS_FIELD_ID;
    private static final DateTimeFormatter END_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
    private static final DateTimeFormatter QUESTION_END_FORMAT = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) h:mm a",
            Locale.US);

    /** A total charge time reward: its 600191 key, the ticks it needs, its item. */
    record Reward(String key, int ticks, int itemId) {
        String name() {
            return "Luxe Sauna " + key + " Hours Reward";
        }
    }

    static final Supplier<List<Reward>> REWARDS = DataTable.cached("luxe-sauna-rewards-272", t -> t.rows().stream()
            .map(r -> new Reward(r.str("key"), r.i("ticks"), r.i("item"))).toList());

    private static final Supplier<Map<Integer, Long>> EXP = DataTable.cached("luxe-sauna-exp-272", t -> {
        Map<Integer, Long> m = new HashMap<>();
        t.rows().forEach(r -> m.put(r.i("level"), r.l("exp")));
        return m;
    });

    /** A stay in the room: where it started and what it gave so far (the result window's record). */
    public static final class Stay {
        final int startLevel;
        final long startExp;
        final int startRemain;
        long incedExp;
        int incedTick;
        ScheduledFuture<?> tick;

        Stay(int startLevel, long startExp, int startRemain) {
            this.startLevel = startLevel;
            this.startExp = startExp;
            this.startRemain = startRemain;
        }
    }

    /** Guards the read-modify-write of the time record (the tick runs beside the charge requests) and the stays. */
    private static final Object LOCK = new Object();

    private LuxeSauna() {
    }

    // ------------------------------------------------------------------------------------------------ rules

    static boolean isOpen(LocalDateTime now) {
        return !now.isBefore(START) && !now.isAfter(END);
    }

    static long secondsToEnd(LocalDateTime now) {
        return Math.max(0, Duration.between(now, END).getSeconds());
    }

    /**
     * Units of unitTicks that may still be charged (client 0x145DC9B90): the time left and the charge may pass the
     * event's end by less than one unit, the part the window warns will be lost.
     */
    static int chargeableUnits(long secondsToEnd, int remainingTicks, int unitTicks) {
        long free = secondsToEnd - (long) remainingTicks * TICK_SECONDS;
        if (free <= 0 || unitTicks <= 0) {
            return 0;
        }
        long unitSeconds = (long) unitTicks * TICK_SECONDS;
        return (int) Math.min(Integer.MAX_VALUE, (free + unitSeconds - 1) / unitSeconds);
    }

    /** EXP a tick gives at the level: AutoIncField.img/2/exp/bonusTable, 0 outside Lv. 101-299. */
    static long expPerTick(int level) {
        Long exp = EXP.get().get(level);
        return exp == null ? 0 : exp;
    }

    /** now is wall time in the reset zone; the week turns at 00:00 UTC, not at the reset zone's midnight. */
    static String week(LocalDateTime now) {
        LocalDate utcDay = now.atZone(ResetClock.zone()).withZoneSameInstant(ZoneOffset.UTC).toLocalDate();
        return ResetClock.weekStart(utcDay, WEEK_RESET).format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    /** The reward of a button in window 1877 (10000 + its index), or null. */
    static Reward rewardOfButton(int button) {
        List<Reward> rewards = REWARDS.get();
        int i = button - BUTTON_CLAIM;
        return i >= 0 && i < rewards.size() ? rewards.get(i) : null;
    }

    /** 102967 as the result window reads it (0x145DBC840; eventEndDate as "%04hu/%02hu/%02hu %02hu:%02hu:%02hu"). */
    static Map<String, String> resultRecord(Stay s, int endLevel, long endExp) {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("exist", "1");
        v.put("startLevel", String.valueOf(s.startLevel));
        v.put("startExp", String.valueOf(s.startExp));
        v.put("startRemainTick", String.valueOf(s.startRemain));
        v.put("eventEndDate", END.format(END_FORMAT));
        v.put("incedExp", String.valueOf(s.incedExp));
        v.put("incedExpRedPC", "0");
        v.put("incedTick", String.valueOf(s.incedTick));
        v.put("ended", "1");
        v.put("endLevel", String.valueOf(endLevel));
        v.put("endExp", String.valueOf(endExp));
        return v;
    }

    private static LocalDateTime now() {
        return ResetClock.now().toLocalDateTime();
    }

    // ------------------------------------------------------------------------------------------------ records

    static String str(Char chr, int record, String key) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm == null ? null : qm.getQuestById(record);
        String value = quest == null ? null : quest.getProperty(key);
        return value == null ? "" : value;
    }

    static int num(Char chr, int record, String key) {
        try {
            return Integer.parseInt(str(chr, record, key));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void put(Char chr, int record, Map<String, ?> values) {
        Quest quest = chr.getQuestManager().putExKeys(record, values);
        if (chr.isOnline() && chr.getClient() != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }
    }

    static int remainingTicks(Char chr) {
        return Math.max(0, num(chr, RECORD, COUPON) - num(chr, RECORD, USED));
    }

    static int weekCount(Char chr, LocalDateTime now) {
        return week(now).equals(str(chr, RECORD, WEEK)) ? num(chr, RECORD, WEEK_COUNT) : 0;
    }

    /** The coupon the coupon window counts: the one set by double-clicking, else one the character has. */
    static int couponItem(Char chr) {
        int set = num(chr, RECORD, USE_ITEM);
        for (int id : COUPONS) {
            if (id == set) {
                return id;
            }
        }
        for (int id : COUPONS) {
            if (chr.hasItem(id)) {
                return id;
            }
        }
        return COUPONS[0];
    }

    private static void popup(Char chr, String text) {
        chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(text)));
    }

    // ------------------------------------------------------------------------------------------------ login

    /**
     * After the character's own records (MigrationHandler): a new week clears weekCnt, the account's total and
     * claimed rewards go into 600191, and the event records are sent whole again (the client drops event records
     * on connecting, see NewRecruitMissions#sync).
     */
    public static void sync(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        LuxeSaunaAccount.State state = LuxeSaunaAccount.load(accountId(chr));
        mirrorTime(chr, state);
        resetWeek(chr, now());
        mirrorAccount(chr, state);
        for (int record : new int[]{RECORD, TOTAL_RECORD, EXIT_RECORD, RESULT_RECORD}) {
            Quest quest = chr.getQuestManager().getQuestById(record);
            if (quest != null && !quest.exMessageValue().isEmpty()) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            }
        }
    }

    /** A new week shows the 48 Maple Point charges again. */
    private static void resetWeek(Char chr, LocalDateTime now) {
        synchronized (LOCK) {
            if (!week(now).equals(str(chr, RECORD, WEEK)) && num(chr, RECORD, WEEK_COUNT) != 0) {
                put(chr, RECORD, Map.of(WEEK_COUNT, "0", WEEK, week(now)));
                saveTime(chr);
            }
        }
    }

    private static int accountId(Char chr) {
        Account account = chr.getAccount();
        return account == null ? 0 : account.getId();
    }

    /** At login: the account's time into 600190 where it differs; nothing while the account has no row yet. */
    static void mirrorTime(Char chr, LuxeSaunaAccount.State state) {
        if (state == null || !state.saved()) {
            return;
        }
        Map<String, String> values = new LinkedHashMap<>();
        if (num(chr, RECORD, COUPON) != state.coupon()) {
            values.put(COUPON, String.valueOf(state.coupon()));
        }
        if (num(chr, RECORD, USED) != state.used()) {
            values.put(USED, String.valueOf(state.used()));
        }
        if (num(chr, RECORD, WEEK_COUNT) != state.weekCnt()) {
            values.put(WEEK_COUNT, String.valueOf(state.weekCnt()));
        }
        if (!state.week().equals(str(chr, RECORD, WEEK))) {
            values.put(WEEK, state.week());
        }
        if (!values.isEmpty()) {
            put(chr, RECORD, values);
        }
    }

    /** The character's 600190 time into the account's row (an account plays one character at a time). */
    private static void saveTime(Char chr) {
        LuxeSaunaAccount.saveTime(accountId(chr), num(chr, RECORD, COUPON), num(chr, RECORD, USED),
                num(chr, RECORD, WEEK_COUNT), str(chr, RECORD, WEEK));
    }

    /** Copies the account's total and claims into 600191 where they differ. */
    static void mirrorAccount(Char chr, LuxeSaunaAccount.State state) {
        if (state == null) {
            return;
        }
        Map<String, String> values = new LinkedHashMap<>();
        if (num(chr, TOTAL_RECORD, TOTAL) != state.total()) {
            values.put(TOTAL, String.valueOf(state.total()));
        }
        for (Reward r : REWARDS.get()) {
            boolean claimed = state.claimed().contains(r.key());
            if (claimed != "1".equals(str(chr, TOTAL_RECORD, r.key()))) {
                values.put(r.key(), claimed ? "1" : "0");
            }
        }
        if (!values.isEmpty()) {
            put(chr, TOTAL_RECORD, values);
        }
    }

    // ------------------------------------------------------------------------------------------------ buttons

    /** UI_BUTTON_REQUEST of the sauna windows; false for any other window. */
    public static boolean onButton(Char chr, int ui, int button) {
        if (ui == UI_REWARD) {
            Reward reward = rewardOfButton(button);
            if (reward != null) {
                claim(chr, reward);
            }
            return true;
        }
        if (ui != UI_MAIN && ui != UI_ROOM) {
            return false;
        }
        switch (button) {
            case BUTTON_ENTER -> enter(chr);
            case BUTTON_EXIT -> {
                if (chr.getFieldID() == ROOM) {
                    leave(chr);
                }
            }
            case BUTTON_CHARGE -> chr.getScriptManager().startScript(SPEAKER, "luxeSaunaCharge", ScriptType.Npc);
            case BUTTON_HELP -> chr.getScriptManager().startScript(SPEAKER, "luxeSaunaHelp", ScriptType.Npc);
            case BUTTON_REWARD, BUTTON_REWARD_LOCKED -> {
                mirrorAccount(chr, LuxeSaunaAccount.load(accountId(chr)));
                chr.write(FieldPacket.openUI(UI_REWARD));
            }
            default -> log.debug("Luxe Sauna: {} pressed button {} of window {}", chr.getName(), button, ui);
        }
        return true;
    }

    /** The charge script's choice: the Maple Point window or the coupon window. */
    public static void openCharge(Char chr, boolean coupons) {
        if (coupons) {
            openCouponWindow(chr, couponItem(chr));
        } else {
            resetWeek(chr, now());
            chr.write(FieldPacket.openUI(UI_CHARGE_MP));
        }
    }

    /** A Luxe Sauna Coupon double-clicked (item info notConsume): the coupon window, counting that coupon. */
    public static void openCouponWindow(Char chr, int itemId) {
        if (!isOpen(now())) {
            popup(chr, "The Luxe Sauna event is over, so its coupons can no longer be used.");
            return;
        }
        put(chr, RECORD, Map.of(USE_ITEM, String.valueOf(itemId)));
        chr.write(FieldPacket.openUI(UI_CHARGE_COUPON));
    }

    // ------------------------------------------------------------------------------------------------ charge

    /**
     * In 1215: count x 1 hour for 3,000 Maple Points each. The window's "Maple Points Owned" is the client's Maple
     * Point balance, which in the field is the account's NX Prepaid (SET_MAPLE_POINT at login, Char#addNx), the one
     * Maple Point vouchers and Maple Point rewards fill; so that is what pays.
     */
    public static void chargeMaplePoints(Char chr, int count) {
        LocalDateTime now = now();
        if (count < 1) {
            return;
        }
        if (!isOpen(now)) {
            popup(chr, "The Luxe Sauna event is over.");
            return;
        }
        Account account = chr.getAccount();
        int weekCount;
        synchronized (LOCK) {
            weekCount = weekCount(chr, now);
            if (count > WEEKLY_MP_CHARGES - weekCount) {
                popup(chr, String.format("You can charge with Maple Points %d more time(s) this week.",
                        WEEKLY_MP_CHARGES - weekCount));
                return;
            }
            if (count > chargeableUnits(secondsToEnd(now), remainingTicks(chr), MP_TICKS)) {
                popup(chr, "You can't charge more time than the event has left.");
                return;
            }
            long cost = (long) MP_PRICE * count;
            if (account == null || account.getNxPrepaid() < cost) {
                popup(chr, String.format("You need %,d Maple Points.", cost));
                return;
            }
            account.deductNXPrepaid((int) cost);
            addTicks(chr, MP_TICKS * count, Map.of(WEEK_COUNT, String.valueOf(weekCount + count), WEEK, week(now)));
        }
        chr.write(WvsContext.setMaplePoints(account.getNxPrepaid()));
        addTotal(chr, MP_TICKS * count);
        log.info("[Luxe Sauna] {} ({}) charged {} hour(s) for {} Maple Points", chr.getName(), chr.getId(), count,
                (long) MP_PRICE * count);
        chr.chatMessage(String.format("You charged %d hour(s) of Luxe Sauna time.", count));
    }

    /**
     * In 1216: count of the useItemID coupon, 30 minutes each. As on GMS, useItemID is cleared and Ms. Refreshe asks
     * first (scripts/npc/luxeSaunaCoupon.py); her Yes takes the coupons ({@link #chargeCoupons}).
     */
    public static void askCoupons(Char chr, int count) {
        if (count < 1) {
            return;
        }
        int item = couponItem(chr);
        String refusal = couponRefusal(chr, item, count, now());
        if (refusal != null) {
            popup(chr, refusal);
            return;
        }
        put(chr, RECORD, Map.of(USE_ITEM, "0"));
        chr.getScriptManager().startScript(SPEAKER, "luxeSaunaCoupon", ScriptType.Npc,
                Map.<String, Object>of("count", count, "item", item));
    }

    static String couponRefusal(Char chr, int item, int count, LocalDateTime now) {
        if (!isOpen(now)) {
            return "The Luxe Sauna event is over.";
        }
        if (!chr.hasItemCount(item, count)) {
            return "You don't have that many Luxe Sauna Coupons.";
        }
        if (count > chargeableUnits(secondsToEnd(now), remainingTicks(chr), COUPON_TICKS)) {
            return "You can't charge more time than the event has left.";
        }
        return null;
    }

    static boolean isCoupon(int itemId) {
        for (int id : COUPONS) {
            if (id == itemId) {
                return true;
            }
        }
        return false;
    }

    /** The coupon question's Yes: takes the coupons and adds their time. @return whether it charged */
    public static boolean chargeCoupons(Char chr, int item, int count) {
        if (count < 1 || !isCoupon(item)) {
            return false;
        }
        synchronized (LOCK) {
            String refusal = couponRefusal(chr, item, count, now());
            if (refusal != null) {
                popup(chr, refusal);
                return false;
            }
            chr.consumeItem(item, count);
            addTicks(chr, COUPON_TICKS * count, Map.of());
        }
        chr.write(FieldPacket.closeUI(UI_CHARGE_COUPON));
        addTotal(chr, COUPON_TICKS * count);
        log.info("[Luxe Sauna] {} ({}) charged {} coupon(s) of {}", chr.getName(), chr.getId(), count, item);
        return true;
    }

    /** The minutes count coupons charge. */
    public static int couponMinutes(int count) {
        return count * COUPON_TICKS * TICK_SECONDS / 60;
    }

    /** GMS's question before a coupon charge (In 1216). Its breaks are \r\n on the wire; a bare \n cut the client's text. */
    public static String couponQuestion(int item, int count) {
        return String.format("\nDo you want to use #e#b%d#n#k#i%d:# #b#t%d:##k now\nto charge Luxe Sauna usage time "
                        + "#e#b%d#n#k minute(s)?\n\n#r#e[Event Period]#n\n - Until %s #k\n\n"
                        + "#r* When the Luxe Sauna event ends, any remaining charged time will be lost.#k\n\n"
                        + "#r* The charged Luxe Sauna usage time is shared with all characters within your account.#k",
                count, item, item, couponMinutes(count), END.format(QUESTION_END_FORMAT)).replace("\n", "\r\n");
    }

    /** GMS's Say after a coupon charge, with the time left (\r\n breaks, as on the wire). */
    public static String chargedText(Char chr, int minutes) {
        Duration left = Duration.ofSeconds((long) remainingTicks(chr) * TICK_SECONDS);
        return String.format("#bLuxe Sauna usage time has been charged by\n#e%d minute(s)#n#k.\n\n"
                        + "#eLuxe Sauna Usage Time: #b%d hour(s) %d minute(s)  %d second(s) #k#n", minutes,
                left.toHours(), left.toMinutesPart(), left.toSecondsPart()).replace("\n", "\r\n");
    }

    /**
     * Adds charged ticks to bonusCoupon, which only grows, as on GMS (a coupon took it from 2160 to 2520 with bonusUsed
     * kept at 6). Under the lock.
     */
    private static void addTicks(Char chr, int ticks, Map<String, String> extra) {
        Map<String, String> values = new LinkedHashMap<>(extra);
        int used = num(chr, RECORD, USED);
        values.put(COUPON, String.valueOf(used + remainingTicks(chr) + ticks));
        values.put(USED, String.valueOf(used));
        put(chr, RECORD, values);
        saveTime(chr);
    }

    private static void addTotal(Char chr, int ticks) {
        LuxeSaunaAccount.State state = LuxeSaunaAccount.add(accountId(chr), ticks);
        if (state != null) {
            mirrorAccount(chr, state);
        } else {
            // the database didn't take it: the window still shows the charge
            put(chr, TOTAL_RECORD, Map.of(TOTAL, String.valueOf(num(chr, TOTAL_RECORD, TOTAL) + ticks)));
        }
    }

    /** In 1217: the Auto-Exit level, 0 when off. */
    public static void setExitLevel(Char chr, int level) {
        if (level < 0 || level > MAX_LEVEL) {
            return;
        }
        put(chr, EXIT_RECORD, Map.of(EXIT_LEVEL, String.valueOf(level)));
    }

    /** In 1221: the result window was shown. */
    public static void resultSeen(Char chr) {
        if (num(chr, RESULT_RECORD, "exist") != 0) {
            put(chr, RESULT_RECORD, Map.of("exist", "0"));
        }
    }

    // ------------------------------------------------------------------------------------------------ rewards

    static void claim(Char chr, Reward reward) {
        int accountId = accountId(chr);
        LuxeSaunaAccount.State state = LuxeSaunaAccount.load(accountId);
        if (state == null || state.total() < reward.ticks()) {
            popup(chr, String.format("You haven't reached a total charge time of %s hours yet.", reward.key()));
            return;
        }
        if (!LuxeSaunaAccount.claim(accountId, reward.key(), reward.ticks())) {
            mirrorAccount(chr, LuxeSaunaAccount.load(accountId));
            popup(chr, String.format("You've already claimed the total charge time reward for %s hours.", reward.key()));
            return;
        }
        put(chr, TOTAL_RECORD, Map.of(reward.key(), "1"));
        EventGifts.give(chr, reward.itemId(), 1, reward.name());
        log.info("[Luxe Sauna] {} ({}), account {}, claimed the {} hours reward", chr.getName(), chr.getId(),
                accountId, reward.key());
    }

    // ------------------------------------------------------------------------------------------------ room

    static String enterRefusal(Char chr, LocalDateTime now) {
        if (!isOpen(now)) {
            return "The Luxe Sauna event is over.";
        }
        if (chr.getLevel() < MIN_LEVEL) {
            return "The Luxe Sauna Room is for characters of Lv. 101 or higher.";
        }
        if (chr.getLevel() >= MAX_LEVEL) {
            return "Characters at Lv. 300 can't use the Luxe Sauna Room.";
        }
        if (remainingTicks(chr) <= 0) {
            return "You have no Luxe Sauna time left. Charge it first.";
        }
        return null;
    }

    /** Button 2000: to the room, remembering the map to come back to. */
    static void enter(Char chr) {
        if (chr.getFieldID() == ROOM) {
            return;
        }
        String refusal = enterRefusal(chr, now());
        if (refusal == null && (chr.getInstance() != null || chr.getField() == null)) {
            refusal = "You can't enter the Luxe Sauna Room from here.";
        }
        if (refusal != null) {
            popup(chr, refusal);
            return;
        }
        Field field = chr.getField();
        int back = field.getId();
        int forced = field.getInfo() == null ? 0 : field.getInfo().getForcedReturn();
        if (forced > 0 && forced != GameConstants.NO_MAP_ID && forced != back) {
            back = forced;
        }
        chr.getQuestManager().setHiddenRecord(RETURN_RECORD, String.valueOf(back));
        chr.warp(ROOM);
    }

    /** The room's field script: a stay starts (also after a login or channel change inside the room). */
    public static void onRoomEnter(Char chr) {
        if (chr.getFieldID() != ROOM) {
            return;
        }
        String refusal = enterRefusal(chr, now());
        if (refusal != null) {
            chr.chatMessage(refusal);
            EventManager.addEvent(() -> leave(chr), REFUSED_LEAVE_DELAY_MS);
            return;
        }
        Stay s = new Stay(chr.getLevel(), chr.getAvatarData().getCharacterStat().getExp(), remainingTicks(chr));
        Stay old;
        synchronized (LOCK) {
            old = chr.getLuxeSaunaStay();
            chr.setLuxeSaunaStay(s);
        }
        stop(old);
        s.tick = EventManager.addFixedRateEvent(() -> tick(chr, s), TICK_SECONDS * 1000L, TICK_SECONDS * 1000L);
    }

    private static void stop(Stay s) {
        if (s != null && s.tick != null) {
            s.tick.cancel(false);
        }
    }

    private static void tick(Char chr, Stay s) {
        try {
            if (chr.getLuxeSaunaStay() != s) {
                stop(s);
                return;
            }
            if (!chr.isOnline() || chr.getFieldID() != ROOM) {
                finish(chr);
                return;
            }
            int level = chr.getLevel();
            long exp = expPerTick(level);
            int left;
            boolean spend;
            synchronized (LOCK) {
                left = remainingTicks(chr);
                spend = left > 0 && exp > 0 && isOpen(now());
                if (spend) {
                    put(chr, RECORD, Map.of(USED, String.valueOf(num(chr, RECORD, USED) + 1)));
                    s.incedTick++;
                }
            }
            if (!spend) {
                stop(s);
                leave(chr);
                return;
            }
            chr.addExactExp(exp, false);
            s.incedExp += exp;
            chr.write(LuxeSaunaPacket.exp(s.incedExp, 0));
            int now = chr.getLevel();
            int exitLevel = num(chr, EXIT_RECORD, EXIT_LEVEL);
            if (left - 1 <= 0) {
                chr.chatMessage("Your Luxe Sauna time ran out.");
            } else if (now >= MAX_LEVEL) {
                chr.chatMessage("You reached Lv. 300 and left the Luxe Sauna Room.");
            } else if (exitLevel > 0 && now > level && now >= exitLevel) {
                chr.chatMessage(String.format("You reached Lv. %d and left the Luxe Sauna Room (Auto-Exit).", now));
            } else {
                return;
            }
            stop(s);
            leave(chr);
        } catch (RuntimeException e) {
            log.error("Luxe Sauna tick failed for " + chr.getName(), e);
        }
    }

    /** Back to the map the room was entered from; leaving the map ends the stay (see {@link #onFieldLeave}). */
    public static void leave(Char chr) {
        if (chr.getFieldID() != ROOM || !chr.isOnline()) {
            finish(chr);
            return;
        }
        int back = chr.getQuestManager().getHiddenRecordInt(RETURN_RECORD, DEFAULT_RETURN);
        if (back == ROOM || chr.getOrCreateFieldByCurrentInstanceType(back) == null) {
            back = DEFAULT_RETURN;
        }
        chr.warp(back);
    }

    /** Char#warp, before SET_FIELD: leaving the room writes the result record the next map's entry shows. */
    public static void onFieldLeave(Char chr, Field from, Field to) {
        if (from != null && from.getId() == ROOM && (to == null || to.getId() != ROOM)) {
            finish(chr);
        }
    }

    /** Events#onWarp without a new field: logout, channel change, Cash Shop. */
    public static void onDisconnect(Char chr) {
        finish(chr);
    }

    static void finish(Char chr) {
        Stay s;
        synchronized (LOCK) {
            s = chr.getLuxeSaunaStay();
            chr.setLuxeSaunaStay(null);
        }
        if (s == null) {
            return;
        }
        stop(s);
        put(chr, RESULT_RECORD, resultRecord(s, chr.getLevel(), chr.getAvatarData().getCharacterStat().getExp()));
        saveTime(chr);
        log.info("[Luxe Sauna] {} ({}) left the room: Lv. {} -> {}, {} EXP in {} tick(s)", chr.getName(), chr.getId(),
                s.startLevel, chr.getLevel(), s.incedExp, s.incedTick);
    }
}
