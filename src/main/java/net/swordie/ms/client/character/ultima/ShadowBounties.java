package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ResetClock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Operation Ultima Shadow Bounties (window 1726; UI.wz UIWindowEvent4.img/2512BossEvent): Bounty Coins for a boss
 * cleared in a 1-person party.
 *
 * <p>The window draws everything from quest records, read back by its own labels: {@code 506229} {@code wPoint},
 * {@code wPoint2} and {@code wPoint3} (the coins earned this week, against the window's own 3000/2000/100 limits),
 * and {@code 506230}, {@code 506231} and {@code 506232} {@code point} (the three balances the Bounty Coin Shop
 * 9063985 spends). {@code 506229} also carries GMS's own row state: {@code bossPic} (the selected boss),
 * {@code prac} and {@code reward} (50-character bitmaps, one character per entry), {@code hide}, {@code tuto},
 * {@code lastWeek} and {@code past}. This class never writes those: it does not know the boss-to-character order
 * (see the note in {@code onBossClear}), and {@code lastWeek} is GMS's week number, so the server's own week marker
 * lives in a separate key.
 *
 * <p>{@code 506229} also keeps this module's own keys: {@code lastReset} (the week the counters belong to) and
 * {@code b<boss>} (the best payout that boss has paid this week, {@code basic/intermediate/advanced}), which is what
 * a harder clear's difference is measured against. The window never reads them, so their names only have to be
 * stable; no key contains {@code =} or {@code ;}.
 *
 * <p>A clear pays the difference over the best payout that boss already paid this week, per tier, up to the weekly
 * caps, on the reset clock's Wednesday 00:00 week. Practice runs pay too: the event page says so, and the clear table
 * ({@link BossFirstClearModule#clearOf}) does not care whether the run was practice.
 *
 * <p>The counters are the character's own records, because that is what the window shows and what the shop spends
 * ({@code ShopModule} reads the buying character's {@code point}). A cap shared by every character of a world would
 * need an account ledger like {@code ChallengerMissions}' and would show a different number from the one the
 * character earned.
 *
 * <p>Amounts are resources/data/ultima-bounties-272.tsv, from docs/v272-event-rewards.md.
 */
public final class ShadowBounties {

    public static final int WINDOW = UltimaEvent.BOUNTIES;

    private static final Logger log = LogManager.getLogger();

    /** 1726's buttons (UI.wz 2512BossEvent's own int id): the payout table and the Bounty Coin Shop. */
    static final int BUTTON_REWARD = 2000; // button:reward
    static final int BUTTON_SHOP = 2001;   // button:shop
    /** 1725's own OK (button:confirm); the client waits for CLOSE_UI before it puts the window away. */
    static final int BUTTON_REWARD_CONFIRM = 2000;
    /** 1725 (2512BossEventReward): the reward list, parentUINum 1726. It draws the fixed payout table and nothing else. */
    static final int REWARD_TABLE = 1725;
    /** scripts/npc/2606BossEvent_OpenShop.py: sm.openShop(9063985), the shop the coins are spent in. */
    static final String SHOP_SCRIPT = "2606BossEvent_OpenShop";

    static final int TOTAL_RECORD = 506229;        // wPoint, wPoint2, wPoint3, lastReset and the per-boss bests
    static final int BASIC_RECORD = 506230;        // point
    static final int INTERMEDIATE_RECORD = 506231; // point
    static final int ADVANCED_RECORD = 506232;     // point

    /** The window's own limits (label:weekLimitLesser/weekLimit/weekLimitExtreme). */
    static final int BASIC_CAP = 3000;
    static final int INTERMEDIATE_CAP = 2000;
    static final int ADVANCED_CAP = 100;

    static final int BASIC = 0;
    static final int INTERMEDIATE = 1;
    static final int ADVANCED = 2;
    private static final int[] CAPS = {BASIC_CAP, INTERMEDIATE_CAP, ADVANCED_CAP};
    private static final String[] WEEKLY_KEYS = {"wPoint", "wPoint2", "wPoint3"};
    private static final int[] BALANCE_RECORDS = {BASIC_RECORD, INTERMEDIATE_RECORD, ADVANCED_RECORD};
    private static final String[] TIER_NAMES = {"Basic", "Intermediate", "Advanced"};

    private static final String KEY_WEEK = "lastReset";
    private static final String BEST_PREFIX = "b";
    /** 506229:reward is 50 characters, one per entry of the window's boss list (capture: 50 '0's at login). */
    static final int REWARD_BITMAP = 50;

    /** One boss and difficulty: its three coin amounts and the clear monsters that report it. */
    record Row(String boss, String difficulty, List<Integer> mobs, int basic, int intermediate, int advanced) {

        String key() {
            return bossKey(boss, difficulty);
        }

        int amount(int tier) {
            return tier == BASIC ? basic : tier == INTERMEDIATE ? intermediate : advanced;
        }

        String display() {
            return difficulty.isEmpty() ? boss : boss + " (" + difficulty + ")";
        }
    }

    private static final Supplier<Map<String, Row>> ROWS = DataTable.cached("ultima-bounties-272", t -> {
        Map<String, Row> rows = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            List<Integer> mobs = new ArrayList<>();
            for (int mob : r.ints("mobs")) {
                mobs.add(mob);
            }
            Row row = new Row(r.str("boss").trim(), r.str("difficulty").trim(), List.copyOf(mobs),
                    r.i("basic"), r.i("intermediate"), r.i("advanced"));
            rows.put(row.key(), row);
        }
        return Map.copyOf(rows);
    });

    /** 506229:bossPic per boss and difficulty: the picture and name "This Week's Boss Clear" shows. */
    private static final Supplier<Map<String, Integer>> PICS = DataTable.cached("ultima-boss-pics-272", t -> {
        Map<String, Integer> pics = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            pics.put(bossKey(r.str("boss").trim(), r.str("difficulty").trim()), r.i("pic"));
        }
        return Map.copyOf(pics);
    });

    private ShadowBounties() {
    }

    static List<Row> rows() {
        return List.copyOf(ROWS.get().values());
    }

    /** The table's row for a boss and difficulty, or null when that clear pays nothing. */
    static Row row(String boss, String difficulty) {
        return ROWS.get().get(bossKey(boss, difficulty));
    }

    /** Opens 1726; the event's sub-windows send 1794 first, as the Event List's own script does. */
    public static void open(Char chr) {
        UltimaEvent.open(chr, WINDOW);
    }

    /**
     * A click in 1726: {@code 2000} shows the payout table (1725), {@code 2001} opens the Bounty Coin Shop. The close
     * button (1000) and the help box (1001, whose text the client holds) never reach the server.
     *
     * <p>1725's own OK (its {@code button:confirm}, 2000) does reach the server and the client keeps the window up
     * until it is told to close it.
     */
    public static void onButton(Char chr, int ui, int button) {
        if (ui == REWARD_TABLE) {
            if (button == BUTTON_REWARD_CONFIRM) {
                chr.write(FieldPacket.closeUI(REWARD_TABLE));
            }
            return;
        }
        if (ui != WINDOW) {
            return;
        }
        if (!UltimaEvent.inPeriod()) {
            chr.chatMessage("The Operation Ultima event has ended.");
            return;
        }
        if (!UltimaEvent.started(chr) || chr.getLevel() < UltimaEvent.MIN_LEVEL) {
            chr.chatMessage("The Operation Ultima Shadow Bounties are not available to you.");
            return;
        }
        switch (button) {
            case BUTTON_REWARD -> chr.write(FieldPacket.openUI(REWARD_TABLE));
            case BUTTON_SHOP -> chr.getScriptManager().startScript(0, SHOP_SCRIPT, ScriptType.Npc);
            default -> {
            }
        }
    }

    /**
     * A monster died: the coins of a boss clear made alone. Practice runs count (the event page says so), so this does
     * not filter them the way the neighbouring modules do.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        // the clear's own table decides the boss and the difficulty: the monster that ends the fight, in that map
        BossFirstClearModule.Boss boss = BossFirstClearModule.clearOf(mob.getTemplateId(), mob.getField().getId());
        if (boss == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (credited.size() != 1 || !isAlone(credited.get(0))) {
            return; // 1-person party only
        }
        onBossClear(credited.get(0), boss);
    }

    /** A clear of the boss this monster ends, as the clear table names it, in the map it ended in. */
    public static int[] onBossClear(Char chr, int clearMobId, int fieldId) {
        return onBossClear(chr, BossFirstClearModule.clearOf(clearMobId, fieldId));
    }

    /**
     * Pays one clear: this boss and difficulty's coins less the best payout that boss already paid this week, tier by
     * tier, up to the weekly caps.
     *
     * @return what was paid, by tier ({@link #BASIC}, {@link #INTERMEDIATE}, {@link #ADVANCED}); all zero when nothing
     * was due
     */
    public static int[] onBossClear(Char chr, BossFirstClearModule.Boss boss) {
        int[] none = new int[3];
        if (boss == null || !eligible(chr)) {
            return none;
        }
        Row row = row(boss.name(), boss.difficulty());
        if (row == null) {
            // a boss the table has no amount for: say so, so an added boss reads as a data gap and not as a
            // clear that paid nothing for some other reason
            log.warn("Shadow Bounties: no payout row for " + boss.key());
            chr.chatMessage(String.format("%s pays no Bounty Coins: this boss has no payout amount yet.",
                    boss.display()));
            return none;
        }
        ensure(chr);
        resetWeek(chr);
        // a bounty clear is a weekly boss clear for the Challenger Pass missions
        net.swordie.ms.client.character.challenger.ChallengerPass.onWeeklyBoss(chr);
        // the window's "This Week's Boss Clear" shows this boss's picture and name (506229:bossPic), paid or capped
        Integer pic = PICS.get().get(row.key());
        if (pic != null) {
            set(chr, TOTAL_RECORD, "bossPic", String.valueOf(pic));
        }
        int[] best = best(chr, row.boss());
        int[] due = new int[3];
        for (int tier = 0; tier < 3; tier++) {
            due[tier] = Math.max(0, Math.min(row.amount(tier) - best[tier],
                    CAPS[tier] - weekly(chr, tier)));
        }
        int total = due[BASIC] + due[INTERMEDIATE] + due[ADVANCED];
        if (total == 0) {
            chr.chatMessage(capped(chr, row)
                    ? String.format("%s pays nothing more: your weekly Bounty Coin cap is reached.", row.display())
                    : String.format("%s pays nothing: you already earned that many Bounty Coins from this boss this "
                            + "week.", row.display()));
            return none;
        }
        // the markers first: this week's totals and the boss's best payout are written before the balances, so a
        // lost write cannot pay the same clear twice
        Map<String, String> values = new LinkedHashMap<>();
        for (int tier = 0; tier < 3; tier++) {
            if (due[tier] > 0) {
                values.put(WEEKLY_KEYS[tier], String.valueOf(weekly(chr, tier) + due[tier]));
            }
        }
        values.put(bestKey(row.boss()), best(due, best, row));
        chr.getScriptManager().setQuestEx(TOTAL_RECORD, values);
        for (int tier = 0; tier < 3; tier++) {
            if (due[tier] > 0) {
                setBalance(chr, tier, balance(chr, tier) + due[tier]);
            }
        }
        // 506229:reward, the window's 50-character bitmap of the entries paid this week ('1' paid, '0' not), is NOT
        // written: the capture shows the key is 50 characters (reward=000...0 at login), but the boss-to-character
        // order is not in any data this repo or the client reaches. The window (UIWindowEvent4.img/2512BossEvent)
        // reads no reward condition at all (client code reads the bitmap), the ordered list its reward page 1725
        // carries has 45 ctrlCanvas:<boss>_<difficulty> entries plus emptyN placeholders, not 50, and bossPic runs
        // 0..62. A guessed order would light the wrong rows, so it stays as GMS left it until a capture of one paid
        // solo clear shows which character moved.
        chr.chatMessage(String.format("%s: %s.", row.display(), paid(due)));
        return due;
    }

    /**
     * Creates the records a fresh character lacks and re-sends them, as the neighbouring events do on login and on a
     * channel change: the client drops them on the new connection.
     */
    public static void sync(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getScriptManager() == null) {
            return;
        }
        ensure(chr);
        resetWeek(chr);
        resend(chr, TOTAL_RECORD);
        for (int record : BALANCE_RECORDS) {
            resend(chr, record);
        }
    }

    /** @return the coins earned this week, as the window's label:week/weekLesser/weekExtreme read them */
    static int weekly(Char chr, int tier) {
        return intValue(chr, TOTAL_RECORD, WEEKLY_KEYS[tier]);
    }

    /** @return a tier's balance, what the window's label:coin/LesserCoin/ExtremeCoin read */
    static int balance(Char chr, int tier) {
        return intValue(chr, BALANCE_RECORDS[tier], "point");
    }

    /** @return the best payout this boss has paid this week, by tier */
    static int[] best(Char chr, String boss) {
        String value = chr.getScriptManager().getQRValue(TOTAL_RECORD, bestKey(boss));
        int[] best = new int[3];
        if (value == null || value.isBlank()) {
            return best;
        }
        String[] parts = value.split("/", -1);
        for (int tier = 0; tier < 3 && tier < parts.length; tier++) {
            try {
                best[tier] = Integer.parseInt(parts[tier].trim());
            } catch (NumberFormatException e) {
                best[tier] = 0;
            }
        }
        return best;
    }

    /** Creates the record a fresh character lacks; a record that already exists is left as it is. */
    private static void ensure(Char chr) {
        for (int tier = 0; tier < 3; tier++) {
            if (isEmpty(chr.getScriptManager().getQRValue(TOTAL_RECORD, WEEKLY_KEYS[tier]))) {
                set(chr, TOTAL_RECORD, WEEKLY_KEYS[tier], "0");
            }
        }
    }

    /**
     * Wednesday 00:00 in the server's reset clock, as ChallengerPass and UltimaTraining reset. A record that has never
     * carried the marker (a character from before this key, or one whose record came from GMS with {@code lastWeek}) only
     * gains it: the first sight of a week must not wipe the counters the character already earned.
     */
    private static void resetWeek(Char chr) {
        String week = weekKey();
        String stored = chr.getScriptManager().getQRValue(TOTAL_RECORD, KEY_WEEK);
        if (week.equals(stored)) {
            return;
        }
        boolean firstSight = stored == null || stored.isEmpty();
        Map<String, String> values = new LinkedHashMap<>();
        values.put(KEY_WEEK, week);
        if (!firstSight) {
            for (String key : WEEKLY_KEYS) {
                values.put(key, "0");
            }
        }
        chr.getScriptManager().setQuestEx(TOTAL_RECORD, values);
    }

    private static String weekKey() {
        return ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    /** The boss's best payout after this clear: each paid tier moves up to the row's amount, the rest stay. */
    private static String best(int[] due, int[] before, Row row) {
        StringBuilder sb = new StringBuilder();
        for (int tier = 0; tier < 3; tier++) {
            if (tier > 0) {
                sb.append('/');
            }
            sb.append(due[tier] > 0 ? Math.max(before[tier], row.amount(tier)) : before[tier]);
        }
        return sb.toString();
    }

    /** @return whether the caps, not the boss's own payout, are why this clear paid nothing */
    private static boolean capped(Char chr, Row row) {
        int[] best = best(chr, row.boss());
        for (int tier = 0; tier < 3; tier++) {
            if (row.amount(tier) > best[tier] && CAPS[tier] - weekly(chr, tier) <= 0) {
                return true;
            }
        }
        return false;
    }

    private static String paid(int[] due) {
        List<String> parts = new ArrayList<>();
        for (int tier = 0; tier < 3; tier++) {
            if (due[tier] > 0) {
                parts.add(String.format("%,d %s", due[tier], TIER_NAMES[tier]));
            }
        }
        return String.join(" + ", parts) + " Bounty Coins";
    }

    /** A 1-person party: no party, or a party of this character alone. */
    private static boolean isAlone(Char chr) {
        var party = chr.getParty();
        return party == null || Arrays.stream(party.getPartyMembers()).filter(java.util.Objects::nonNull).count() <= 1;
    }

    private static boolean eligible(Char chr) {
        return chr != null && chr.getQuestManager() != null && chr.getScriptManager() != null
                && UltimaEvent.started(chr) && chr.getLevel() >= UltimaEvent.MIN_LEVEL && UltimaEvent.inPeriod();
    }

    /** The table's key: boss name and difficulty as the clear reports them. */
    static String bossKey(String boss, String difficulty) {
        return difficulty == null || difficulty.isEmpty() ? boss : boss + "|" + difficulty;
    }

    /** The record key of the best payout: the boss alone, since a harder difficulty pays the difference. */
    private static String bestKey(String boss) {
        return BEST_PREFIX + boss.replaceAll("[^A-Za-z0-9]", "_");
    }

    private static void setBalance(Char chr, int tier, int value) {
        set(chr, BALANCE_RECORDS[tier], "point", String.valueOf(value));
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }

    private static int intValue(Char chr, int record, String key) {
        String value = chr.getScriptManager().getQRValue(record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void resend(Char chr, int record) {
        String value = chr.getScriptManager().getQRValue(record);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(record, value, true);
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
