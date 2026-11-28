package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.ResetClock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/** Challenger World missions and tiers (challenger-missions.tsv, challenger-tiers.tsv), once per account. */
public final class ChallengerMissions {

    private static final Logger log = LogManager.getLogger(ChallengerMissions.class);

    public static final int CHALLENGER_COIN = 4310386;
    public static final int ADVANCED_CHALLENGER_COIN = 4310405;
    /** The window's and the Challenger Shop's currencies (the left panel reads 600535 point / 600536 point). */
    static final int CHALLENGER_POINT_RECORD = 600535;
    static final int ADVANCED_POINT_RECORD = 600536;
    /** The window's tier rewards: t0..t9 once that tier is reached. */
    static final int TIER_REWARD_RECORD = 600537;
    /** 600582 r<tierIndex*10 + slot> = the tier reward row was claimed (UIWindowEvent2 2606Challengers). */
    static final int TIER_CLAIM_RECORD = 600582;
    /** The items each reward row shows (UI.wz itemslot entries). */
    record TierReward(String tier, int slot, int item, int count) {
    }
    private static final Supplier<java.util.List<TierReward>> TIER_REWARDS = DataTable.cached("challenger-tier-rewards",
            t -> t.rows().stream().map(r -> new TierReward(r.str("tier").trim(), r.i("slot"), r.i("item"), r.i("count")))
                    .toList());
    /**
     * The window's main (level) mission rows: UI.wz mainMission gives every level the record 600212 under its level
     * key, and the points label reads 600212 point. GMS sends it as a quest-ex record (resources/data ex list).
     */
    static final int MAIN_MISSION_RECORD = 600212;
    /** "[Challenger] Challenger World Season 4 Missions": every mission quest needs it done (Event List: Participate) */
    public static final int PARTICIPATE_QUEST = 103060;
    /** Server-only record: the week (its first day) and this character's kills near its level that week. */
    static final int HUNT_RECORD = 89999927;
    static final int NEAR_LEVEL = 20;
    static final String SUCCESS_TEXT = "[Challenger World Mission] You succeeded in the Defeat %s mission.";

    enum Kind {LEVEL, BOSS, WEEKLY, SEASONAL}

    record Mission(Kind kind, String key, String also, int quest, int done, int points, int coins, int advanced,
                   String note) {
        boolean countsFor(String boss) {
            return key.equals(boss) || Arrays.asList(also.split(",")).contains(boss);
        }
    }

    record Tier(String id, String name, int points, int needs, int quest, int medal, boolean anywhere) {
    }

    private static final Supplier<List<Mission>> MISSIONS = DataTable.cached("challenger-missions", t -> {
        List<Mission> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            list.add(new Mission(Kind.valueOf(r.str("kind").trim().toUpperCase(Locale.ROOT)), r.str("key").trim(),
                    r.str("also").trim(), r.i("quest"), r.i("done", 0), r.i("pts", 0), r.i("coins", 0),
                    r.i("acc", 0), r.str("note").trim()));
        }
        return List.copyOf(list);
    });

    private static final Supplier<List<Tier>> TIERS = DataTable.cached("challenger-tiers", t -> {
        List<Tier> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            list.add(new Tier(r.str("tier").trim(), r.str("name").trim(), r.i("points"), r.i("needs", 0),
                    r.i("quest"), r.i("medal"), r.b("anywhere")));
        }
        return List.copyOf(list);
    });

    private static AccountLedger ledger = AccountLedger.DATABASE;

    private ChallengerMissions() {
    }

    static synchronized AccountLedger useLedger(AccountLedger next) {
        AccountLedger old = ledger;
        ledger = next;
        return old;
    }

    static List<Mission> missions() {
        return MISSIONS.get();
    }

    /** @return the mission's row index among the seasonal missions (the number 600551's s-key uses), or -1 */
    static int seasonalIndex(Mission mission) {
        int index = 0;
        for (Mission m : missions()) {
            if (m.kind() != Kind.SEASONAL) {
                continue;
            }
            if (m.quest() == mission.quest()) {
                return index;
            }
            index++;
        }
        return -1;
    }

    /** Marks a completed seasonal mission CLEAR in 600551; the window's badge reads that record, not the quest. */
    private static void markSeasonalClear(Char chr, Mission m) {
        if (m.kind() != Kind.SEASONAL) {
            return;
        }
        int index = seasonalIndex(m);
        if (index >= 0) {
            setRecord(chr, SEASONAL_CLEAR_RECORD, "s" + index, "1");
        }
    }

    static List<Tier> tiers() {
        return TIERS.get();
    }

    static String seasonKey(ChallengerSeason season, String key) {
        return "s" + season.number() + ":" + key;
    }

    /** @return the level missions of the levels from oldLevel (left out) to newLevel */
    static List<Mission> levelMissions(int oldLevel, int newLevel) {
        return missions().stream().filter(m -> m.kind() == Kind.LEVEL).filter(m -> {
            int level = Integer.parseInt(m.key());
            return level > oldLevel && level <= newLevel;
        }).toList();
    }

    /** @return the boss missions a clear of this boss and difficulty (BossFirstClearModule.Boss key) counts for */
    static List<Mission> bossMissions(String boss) {
        return missions().stream().filter(m -> m.kind() == Kind.BOSS && m.countsFor(boss)).toList();
    }

    /** @return the boss mission whose reward this quest claims (its Quest.wz start script), or null */
    static Mission bossClaim(int questId) {
        return missions().stream().filter(m -> m.kind() == Kind.BOSS && m.quest() == questId).findFirst().orElse(null);
    }

    public static boolean isBossClaim(int questId) {
        return bossClaim(questId) != null;
    }

    /** @return how many tiers these points reach, with done telling whether a tier's boss mission is done */
    static int tiersReached(int points, IntPredicate done) {
        int reached = 0;
        for (Tier tier : tiers()) {
            if (points < tier.points() || (tier.needs() != 0 && !done.test(tier.needs()))) {
                break;
            }
            reached++;
        }
        return reached;
    }

    private static ChallengerSeason runningSeason(Char chr) {
        if (!ChallengerWorld.isChallenger(chr)) {
            return null;
        }
        ChallengerSeason season = ChallengerSeason.current();
        return season != null && season.isRunning(ChallengerSeason.nowUtc()) ? season : null;
    }

    public static void onLogin(Char chr) {
        ChallengerSeason season = runningSeason(chr);
        if (season == null) {
            return;
        }
        try {
            completeQuest(chr, PARTICIPATE_QUEST);
            syncPhysicalCoins(chr);
            // the shop and the window read the quest-ex copy: send the stored balance in both copies, not only when
            // the coin items happen to exceed it (a record written before the ex copy had point otherwise shows 0)
            syncPointRecord(chr, CHALLENGER_POINT_RECORD);
            syncPointRecord(chr, ADVANCED_POINT_RECORD);
            syncPassCount(chr, season);
            checkTiers(chr, season);
            payCompletedLevels(chr, season);
            syncMainMissions(chr, season);
            ChallengerWorld.syncWeekly(chr);
            syncSeasonalDone(chr);
        } catch (Exception e) {
            log.error("Challenger World: login of " + chr.getName(), e);
        }
        checkSeasonal(chr);
    }

    /**
     * The shop and the Challenger World window read the point records, and the client can drop the login copy: send
     * them again right before the NPC shop or the window opens.
     */
    /** The window's seasonal rows show a mission done from its quest record: send each completed one again. */
    public static void syncSeasonalDone(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Map<String, String> clear = new java.util.LinkedHashMap<>();
        for (Mission m : missions()) {
            if (m.kind() != Kind.SEASONAL || !qm.hasQuestCompleted(m.quest())) {
                continue;
            }
            Quest quest = qm.getQuestById(m.quest());
            if (quest != null) {
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            }
            // a mission completed before 600551 was written still shows CLEAR: set its key here
            int index = seasonalIndex(m);
            if (index >= 0) {
                clear.put("s" + index, "1");
            }
        }
        if (!clear.isEmpty()) {
            setRecords(chr, SEASONAL_CLEAR_RECORD, clear);
        }
    }

    public static void syncShopPoints(Char chr) {
        syncPointRecord(chr, CHALLENGER_POINT_RECORD);
        syncPointRecord(chr, ADVANCED_POINT_RECORD);
        ChallengerSeason season = runningSeason(chr);
        if (season != null) {
            syncPassCount(chr, season); // the window's "Weekly Progression Pass <n>"
            checkTiers(chr, season); // the window's points and tier, not only the shop's coin balance
            payCompletedLevels(chr, season); // a level gained by a path that missed the level-up hook pays here
            syncMainMissions(chr, season); // the window's level rows and mission points
        }
    }

    /**
     * A field entry (login or channel change): pay the level missions whose quest is done but whose account was
     * never paid, then rewrite the window's rows. The level-up hook can miss a level committed by an item, a script
     * or another module; this catches those without a relog.
     */
    public static void catchUp(Char chr) {
        ChallengerSeason season = runningSeason(chr);
        if (season == null) {
            return;
        }
        try {
            payCompletedLevels(chr, season);
            syncMainMissions(chr, season);
        } catch (Exception e) {
            log.error("Challenger World: catch-up of " + chr.getName(), e);
        }
    }

    /**
     * The window's main missions (600212): every paid level under its level key, plus the account's mission points.
     * The client redraws a row from this record, so a level-up shows at once instead of after the next login.
     */
    static void syncMainMissions(Char chr, ChallengerSeason season) {
        if (chr.getAccount() == null || chr.getQuestManager() == null) {
            return;
        }
        int accId = chr.getAccount().getId();
        Map<String, String> values = new java.util.LinkedHashMap<>();
        for (Mission m : missions()) {
            if (m.kind() != Kind.LEVEL) {
                continue;
            }
            if (ledger.has(accId, ChallengerWorld.LEDGER_KIND, seasonKey(season, "m:" + m.quest()),
                    SwordieCoinRewards.EVER)) {
                values.put(m.key(), "1");
            }
        }
        int stored = ledger.read(accId, ChallengerWorld.LEDGER_KIND, seasonKey(season, "points"),
                SwordieCoinRewards.EVER);
        if (stored != Integer.MAX_VALUE) {
            values.put("point", String.valueOf(Math.max(0, stored)));
        }
        if (!values.isEmpty()) {
            setRecords(chr, MAIN_MISSION_RECORD, values);
        }
    }

    /**
     * A level mission's quest is completed by the level itself (the window shows it done) before this module's
     * level-up hook runs, e.g. after a save that only kept the quest. Pay the ones the account never got, once each.
     */
    private static void payCompletedLevels(Char chr, ChallengerSeason season) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null || chr.getAccount() == null) {
            return;
        }
        int accId = chr.getAccount().getId();
        for (Mission m : missions()) {
            if (m.kind() != Kind.LEVEL || !qm.hasQuestCompleted(m.quest())) {
                continue;
            }
            String key = seasonKey(season, "m:" + m.quest());
            if (ledger.has(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER)) {
                continue;
            }
            complete(chr, season, m);
        }
    }

    /** @return whether this record is one of the Challenger World's account-wide coin balances */
    public static boolean isCoinRecord(int record) {
        return record == CHALLENGER_POINT_RECORD || record == ADVANCED_POINT_RECORD;
    }

    /**
     * The account's Challenger Coins (600535) or Advanced Coins (600536), shared by its characters, as GMS's world
     * event has them. The first read seeds the ledger from the character that has the highest balance; later reads
     * use it, and a character whose own record is still higher (an older save) catches it up.
     */
    public static int coinBalance(Char chr, int record) {
        Integer stored = storedBalance(chr, record);
        return stored == null ? pointValue(chr, record) : stored;
    }

    /** The ledger key of this account's balance, or null when there is no account or season to key it by. */
    private static String coinKey(Char chr, int record) {
        ChallengerSeason season = ChallengerSeason.current();
        if (season == null || chr.getAccount() == null || !isCoinRecord(record)) {
            return null;
        }
        return seasonKey(season, record == CHALLENGER_POINT_RECORD ? "coins" : "acc");
    }

    /**
     * The account's stored balance, or null when it cannot be known: no account or season, or a read that failed
     * ({@link Integer#MAX_VALUE}, which the reward paths treat as "already paid"). Callers that write must not
     * overwrite the ledger with a guessed value.
     */
    private static Integer storedBalance(Char chr, int record) {
        if (!isCoinRecord(record)) {
            return null;
        }
        String key = coinKey(chr, record);
        if (key == null) {
            return null;
        }
        int accId = chr.getAccount().getId();
        int stored = ledger.read(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER);
        if (stored == Integer.MAX_VALUE) {
            return null;
        }
        if (stored != AccountLedger.NONE) {
            // the ledger is authoritative: a character that spent on another one must not resurrect the difference
            return stored;
        }
        // first read: the account's highest character balance is the shared one (the main has the missions)
        int balance = pointValue(chr, record);
        try {
            for (Char other : chr.getAccount().getCharacters()) {
                if (other != null && other.getId() != chr.getId()) {
                    balance = Math.max(balance, pointValue(other, record));
                }
            }
        } catch (Exception e) {
            log.warn("Challenger World: could not read the characters of account " + accId, e);
        }
        synchronized (ChallengerMissions.class) {
            ledger.write(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER, balance);
        }
        return balance;
    }

    /** Writes the account balance; false when there is no key or the write failed. */
    private static boolean writeBalance(Char chr, int record, int balance) {
        String key = coinKey(chr, record);
        if (key == null) {
            return false;
        }
        return ledger.write(chr.getAccount().getId(), ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER,
                balance);
    }

    /**
     * Spends the shared balance from an NPC shop and returns what is left, or -1 when it could not be spent (no
     * account balance, or the write failed): the shop must then refuse the sale.
     */
    public static int spendCoin(Char chr, int record, int cost) {
        if (!isCoinRecord(record)) {
            return -1;
        }
        synchronized (ChallengerMissions.class) {
            Integer stored = storedBalance(chr, record);
            if (stored == null) {
                log.error("Challenger World: balance of " + chr.getName() + " is unknown, so nothing was spent");
                return -1;
            }
            int balance = Math.max(0, stored - Math.max(0, cost));
            if (!writeBalance(chr, record, balance)) {
                log.error("Challenger World: spend of " + cost + " by " + chr.getName() + " was not saved");
                return -1;
            }
            setPoint(chr, record, balance);
            return balance;
        }
    }

    /** Sends a record's stored balance in both copies, where the client reads it and where the server keeps it. */
    private static void syncPointRecord(Char chr, int record) {
        if (chr.getQuestManager() == null || chr.getQuestManager().getQuestById(record) == null) {
            return;
        }
        setPoint(chr, record, isCoinRecord(record) ? coinBalance(chr, record) : pointValue(chr, record));
    }

    /**
     * The coins the older missions handed out as items still count: the record takes the larger of its points and
     * the items, then the items are used up. Only the first version paid coins as items; the missions now add them to
     * the point record directly, and leaving the items would show two different balances.
     */
    private static void syncPhysicalCoins(Char chr) {
        convertCoinItems(chr, CHALLENGER_COIN, CHALLENGER_POINT_RECORD);
        convertCoinItems(chr, ADVANCED_CHALLENGER_COIN, ADVANCED_POINT_RECORD);
    }

    private static void convertCoinItems(Char chr, int itemId, int record) {
        var inventory = chr.getInventoryByType(net.swordie.ms.enums.InvType.ETC);
        if (inventory == null) {
            return;
        }
        int count = itemCount(chr, itemId);
        if (count <= 0) {
            return;
        }
        // the items have to reach the account ledger before they are used up: a character whose record already
        // holds less would otherwise lose them to the stored balance on the next read
        synchronized (ChallengerMissions.class) {
            int balance = Math.max(count, coinBalance(chr, record));
            if (coinKey(chr, record) != null && !writeBalance(chr, record, balance)) {
                log.error("Challenger World: coin items of " + chr.getName() + " kept, the account balance was not saved");
                return;
            }
            setPoint(chr, record, balance);
        }
        // the coins were already converted: using them up keeps the bag from showing a second balance
        for (var item : new ArrayList<>(inventory.getItems())) {
            if (item.getItemId() == itemId) {
                chr.consumeItem(item, item.getQuantity());
            }
        }
    }

    private static int itemCount(Char chr, int itemId) {
        var inv = chr.getInventoryByType(net.swordie.ms.enums.InvType.ETC);
        return inv == null ? 0 : inv.getItems().stream().filter(i -> i.getItemId() == itemId)
                .mapToInt(net.swordie.ms.client.character.items.Item::getQuantity).sum();
    }

    private static int pointValue(Char chr, int record) {
        if (chr.getQuestManager() == null) {
            return 0;
        }
        var quest = chr.getQuestManager().getQuestById(record);
        if (quest == null) {
            return 0;
        }
        try {
            String value = quest.getProperty("point");
            if (value == null) {
                value = quest.getPropertyEx("point");
            }
            return Integer.parseInt(value);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static void setPoint(Char chr, int record, int value) {
        setRecord(chr, record, "point", String.valueOf(Math.max(0, value)));
    }

    /** The record every seasonal Quest.wz quest compares (Check/0 infoNumber): exVariable key, raw value. */
    static final int SEASONAL_CONDITION_RECORD = 600539;

    /**
     * The window's CLEAR badge: {@code s<row index> = 1} for each seasonal mission that is done (GMS sends e.g.
     * {@code s0=1;s1=1;s2=1;s18=1} with the completion). The index is the row's place among the seasonal missions,
     * the same order the window lists them in; it is not derived from the quest id.
     */
    static final int SEASONAL_CLEAR_RECORD = 600551;

    /** The window's 34 seasonal rows: condition key, the value its percentage caps at, the record and its rate key. */    private static final Object[][] SEASONAL_RATES = {
            {"abilG", 2, 600576, "r0"}, {"abilG", 3, 600576, "r1"}, {"abil", 1, 600576, "r2"},
            {"arc", 60, 600576, "r3"}, {"arc", 80, 600576, "r4"}, {"arc", 100, 600576, "r5"},
            {"arc", 120, 600576, "r6"},
            {"ath", 20, 600576, "r7"}, {"ath", 25, 600576, "r8"}, {"ath", 30, 600576, "r9"},
            {"ath", 35, 600576, "r10"}, {"ath", 40, 600576, "r11"},
            {"legEmb", 1, 600576, "r12"}, {"legSub", 1, 600576, "r13"},
            {"AddUniqEmb", 1, 600576, "r14"}, {"AddUniqSub", 1, 600576, "r15"},
            {"jobv", 2, 600576, "r16"},
            {"jobv", 4, 600586, "r17"}, {"enhv", 2, 600586, "r18"}, {"enhv", 4, 600586, "r19"},
            {"hexStat", 1, 600586, "r20"},
            {"erda", 300, 600586, "r21"}, {"erda", 600, 600586, "r22"}, {"erda", 900, 600586, "r23"},
            {"erda", 1200, 600586, "r24"}, {"erda", 1500, 600586, "r25"}, {"erda", 1800, 600586, "r26"},
            {"ap", 1, 600586, "r27"}, {"ap", 3, 600586, "r28"}, {"ap", 5, 600586, "r29"},
            {"ap", 7, 600586, "r30"}, {"ap", 10, 600586, "r31"},
            {"genesis1", 1, 600586, "r32"}, {"genesis2", 1, 600586, "r33"}};

    /**
     * The seasonal window shows a row's progress as the value its condition currently has; those values live in
     * 600576/600586 (r0..r33), not in the mission's quest. Write them whenever the conditions are checked. The
     * value is capped at the row's threshold so the window never shows more than 100%.
     */
    public static void syncSeasonalRates(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        Map<Integer, Map<String, String>> byRecord = new java.util.HashMap<>();
        Map<String, String> conditions = new java.util.LinkedHashMap<>();
        for (Object[] row : SEASONAL_RATES) {
            int threshold = (int) row[1];
            int record = (int) row[2];
            String key = (String) row[0];
            long value = "ap".equals(key) ? chr.getCombatPower() / 10_000_000L
                    : Math.max(0, ChallengerGoals.value(chr, key));
            long rate;
            if ("ap".equals(key)) {
                // combat power is compared against 10m per point; the window shows the rate in 1/100 %
                rate = chr.getCombatPower() * 10_000L / (threshold * 10_000_000L);
            } else {
                rate = value * 10_000L / threshold;
            }
            var values = byRecord.computeIfAbsent(record, k -> new java.util.LinkedHashMap<>());
            values.put((String) row[3], String.valueOf((int) Math.min(10_000L, rate)));
            // 600539 is the record the seasonal quests' Check/0 (infoNumber) compares: raw value, not the rate
            conditions.put(key, String.valueOf(value));
        }
        // every Quest.wz seasonal quest points its Check at 600539 with exVariable = the key above
        byRecord.put(SEASONAL_CONDITION_RECORD, conditions);
        byRecord.forEach((record, values) -> setRecords(chr, record, values));
    }

    /** Several keys of one record at once: both copies updated, one message each. */
    private static void setRecords(Char chr, int record, Map<String, String> values) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(record);
        if (quest == null) {
            quest = qm.newExRecord(record);
        }
        quest.convertQRValueToProperties();
        quest.convertQRExValueToPropertiesEx();
        Map<String, String> all = new java.util.LinkedHashMap<>();
        all.putAll(quest.getProperties());
        all.putAll(quest.getPropertiesEx());
        all.putAll(values);
        quest.replaceProperties(all);
        quest.putPropertiesEx(all);
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    /**
     * Writes a key of a record that the client reads as quest-ex. The record's normal and ex copies are both updated:
     * a Quest.wz record can switch to keeping its ex value separate (started with mob requirements), and the client
     * then reads only the ex copy.
     */
    private static void setRecord(Char chr, int record, String key, String value) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(record);
        if (quest == null) {
            quest = qm.newExRecord(record);
        }
        quest.convertQRValueToProperties();
        quest.convertQRExValueToPropertiesEx();
        Map<String, String> all = new java.util.LinkedHashMap<>();
        all.putAll(quest.getProperties());
        all.putAll(quest.getPropertiesEx());
        all.put(key, value);
        quest.replaceProperties(all);
        quest.putPropertiesEx(all);
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    /**
     * The seasonal missions whose condition the character meets now (ChallengerGoals): checked at login, on each map
     * and level change and after a HEXA Matrix change. One the account already has is shown done on this character.
     */
    public static void checkSeasonal(Char chr) {
        ChallengerSeason season = runningSeason(chr);
        QuestManager qm = chr.getQuestManager();
        if (season == null || qm == null || chr.getAccount() == null) {
            return;
        }
        for (Mission m : missions()) {
            if (m.kind() != Kind.SEASONAL || qm.hasQuestCompleted(m.quest())) {
                continue;
            }
            try {
                if (!ChallengerGoals.reached(chr, m.key(), m.also())) {
                    continue;
                }
                if (ledger.has(chr.getAccount().getId(), ChallengerWorld.LEDGER_KIND, seasonKey(season, "m:" + m.quest()),
                        SwordieCoinRewards.EVER)) {
                    // the account was paid for this mission already: this character only completes it, shows the
                    // balances and the notice GMS sends with the completion (no coins are given again)
                    completeQuest(chr, m.quest());
                    markSeasonalClear(chr, m);
                    syncPointRecord(chr, CHALLENGER_POINT_RECORD);
                    syncPointRecord(chr, ADVANCED_POINT_RECORD);
                    chr.chatMessage(ChatType.Notice2, String.format("You completed the [Challenger World Mission] %s mission.",
                            m.note()));
                } else {
                    complete(chr, season, m);
                }
            } catch (Exception e) {
                log.error("Challenger World: seasonal mission " + m.quest() + " of " + chr.getName(), e);
            }
        }
        syncSeasonalRates(chr);
    }

    public static void onLevelUp(Char chr, int oldLevel, int newLevel) {
        ChallengerSeason season = runningSeason(chr);
        if (season == null) {
            return;
        }
        // every reached level the account was not paid for, not only the range: a level committed by a path that
        // did not pass its old value here still gets its mission, coins and window row
        for (Mission m : missions()) {
            if (m.kind() != Kind.LEVEL || Integer.parseInt(m.key()) > newLevel) {
                continue;
            }
            complete(chr, season, m);
        }
        syncMainMissions(chr, season);
        checkSeasonal(chr);
    }

    /**
     * A monster died: the boss missions of a clear made alone outside practice (the monster that ends the fight, at
     * its difficulty), and the weekly hunt of the ones who fought it.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null
                || !ChallengerWorld.isChallenger(ServerFeatures.forField(mob.getField()))) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        BossFirstClearModule.Boss boss = BossFirstClearModule.clearOf(mob.getTemplateId(), mob.getField().getId());
        if (boss != null && credited.size() == 1 && isAlone(credited.get(0)) && !credited.get(0).isBossPractice()) {
            Char chr = credited.get(0);
            ChallengerSeason season = runningSeason(chr);
            if (season != null) {
                for (Mission m : bossMissions(boss.key())) {
                    markDone(chr, m);
                }
            }
        }
        for (Char chr : credited) {
            if (Math.abs(chr.getLevel() - mob.getLevel()) <= NEAR_LEVEL) {
                countHunt(chr);
                ChallengerWorld.onKill(chr); // the window's weekly Enemies Near Your Level (505654 m0)
            }
        }
    }

    /** The clear's record, in GMS's order: IsPracticeMode=0 on the Defeat quest, its completion, the success line. */
    static void markDone(Char chr, Mission m) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null || !qm.hasQuestInProgress(m.done())) {
            return;
        }
        Quest quest = qm.getQuestById(m.done());
        quest.convertQRValueToProperties();
        quest.setProperty(QuanahBossMissions.PRACTICE_MODE, "0");
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        if (qm.completeQuestSilently(m.done())) {
            chr.write(WvsContext.message(MessagePacket.systemMessage(String.format(SUCCESS_TEXT, m.note()))));
        }
    }

    /**
     * The client's start-script request for a boss mission quest, once its Defeat quest is done: the quest completes
     * without a started record and the mission's points and coins go to the account once.
     *
     * @return whether the reward was given now
     */
    public static boolean claim(Char chr, int questId) {
        Mission m = bossClaim(questId);
        QuestManager qm = chr.getQuestManager();
        ChallengerSeason season = runningSeason(chr);
        if (m == null || qm == null || season == null || chr.getAccount() == null
                || !qm.hasQuestCompleted(m.done()) || !DimensionalMissions.markCompleted(qm, questId)) {
            return false;
        }
        boolean credited = false;
        try {
            credited = credit(chr, season, m);
        } catch (Exception e) {
            log.error("Challenger World: claim of mission " + questId + " by " + chr.getName(), e);
        }
        if (credited) {
            // each on its own: a coin payout that fails must not stop the tier (or the other way round)
            try {
                if (!giveCoins(chr, m)) {
                    log.error("Challenger World: coins of mission " + questId + " of " + chr.getName() + " not paid");
                }
            } catch (Exception e) {
                log.error("Challenger World: coins of mission " + questId + " of " + chr.getName(), e);
            }
            try {
                checkTiers(chr, season);
            } catch (Exception e) {
                log.error("Challenger World: tiers after mission " + questId + " of " + chr.getName(), e);
            }
        }
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        return credited;
    }

    static boolean isAlone(Char chr) {
        Party party = chr.getParty();
        return party == null || Arrays.stream(party.getPartyMembers()).filter(Objects::nonNull).count() <= 1;
    }

    static String week() {
        return ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    private static void countHunt(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        String week = week();
        String rec = qm.getHiddenRecord(HUNT_RECORD);
        int kills = 0;
        if (rec != null && rec.startsWith(week + ";")) {
            kills = Integer.parseInt(rec.substring(week.length() + 1));
        }
        kills++;
        qm.setHiddenRecord(HUNT_RECORD, week + ";" + kills);
        for (Mission m : missions()) {
            if (m.kind() == Kind.WEEKLY && m.key().equals("hunt") && kills == Integer.parseInt(m.also())) {
                ChallengerSeason season = runningSeason(chr);
                if (season != null) {
                    completeWeekly(chr, season, m);
                }
            }
        }
    }

    /** One weekly mission a week per account: the first one done that week pays. */
    private static void completeWeekly(Char chr, ChallengerSeason season, Mission m) {
        if (!claimWeekly(chr, season)) {
            return;
        }
        // the week's claim and its coins belong together: without the coins the week stays open
        if (!giveCoins(chr, m)) {
            releaseWeekly(chr, season);
            log.error("Challenger World: coins of the weekly mission of " + chr.getName()
                    + " were not saved, so the week stays open");
            return;
        }
        pay(chr, m);
    }

    /** The week's world reward is paid once per account: true the first time, false after (or when it cannot be saved). */
    static boolean claimWeekly(Char chr, ChallengerSeason season) {
        if (chr.getAccount() == null) {
            return false;
        }
        int accId = chr.getAccount().getId();
        String key = seasonKey(season, "week:" + week());
        synchronized (ChallengerMissions.class) {
            if (ledger.has(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER)) {
                return false;
            }
            return ledger.write(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER, 1);
        }
    }

    /** Gives the week key back after its reward could not be paid, so a retry can still pay it. */
    static void releaseWeekly(Char chr, ChallengerSeason season) {
        if (chr.getAccount() == null) {
            return;
        }
        ledger.write(chr.getAccount().getId(), ChallengerWorld.LEDGER_KIND, seasonKey(season, "week:" + week()),
                SwordieCoinRewards.EVER, AccountLedger.NONE);
    }

    /** A mission done: its points and coins once per account, its quest shown done on this character. */
    static void complete(Char chr, ChallengerSeason season, Mission m) {
        try {
            if (!credit(chr, season, m)) {
                return;
            }
            pay(chr, m);
            if (m.kind() == Kind.LEVEL) {
                // the window's own main-mission record, so the row shows done at once
                syncMainMissions(chr, season);
            }
            checkTiers(chr, season);
        } catch (Exception e) {
            log.error("Challenger World: mission " + m.quest() + " of " + chr.getName(), e);
        }
    }

    /**
     * Marks the mission done for the account and pays it: the ledger key, the season's points and the coins are
     * written together. If the coins cannot be paid, every value this call changed is put back, so a later check pays
     * the whole mission instead of finding it marked done with the coins missing.
     *
     * @return whether the mission was new for the account and was paid now
     */
    private static boolean credit(Char chr, ChallengerSeason season, Mission m) {
        int accId = chr.getAccount().getId();
        String key = seasonKey(season, "m:" + m.quest());
        String pointsKey = seasonKey(season, "points");
        synchronized (ChallengerMissions.class) {
            if (ledger.has(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER)) {
                return false;
            }
            int pointsBefore = m.points() > 0
                    ? Math.max(0, ledger.read(accId, ChallengerWorld.LEDGER_KIND, pointsKey, SwordieCoinRewards.EVER))
                    : 0;
            Integer coinsBefore = storedBalance(chr, CHALLENGER_POINT_RECORD);
            Integer advancedBefore = storedBalance(chr, ADVANCED_POINT_RECORD);
            if (!ledger.write(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER, 1)) {
                log.error("Challenger World: mission " + m.quest() + " of account " + accId + " not saved");
                return false;
            }
            if (m.points() > 0 && !ledger.write(accId, ChallengerWorld.LEDGER_KIND, pointsKey,
                    SwordieCoinRewards.EVER, pointsBefore + m.points())) {
                // no points, no mission: give the key back so the claim can be paid later
                ledger.write(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER, AccountLedger.NONE);
                log.error("Challenger World: points of mission " + m.quest() + " of account " + accId
                        + " not saved");
                return false;
            }
            if (!giveCoins(chr, m)) {
                // the coins are part of the payment: without them the mission stays unpaid
                restoreBalance(chr, CHALLENGER_POINT_RECORD, coinsBefore);
                restoreBalance(chr, ADVANCED_POINT_RECORD, advancedBefore);
                if (m.points() > 0) {
                    ledger.write(accId, ChallengerWorld.LEDGER_KIND, pointsKey, SwordieCoinRewards.EVER, pointsBefore);
                }
                ledger.write(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER, AccountLedger.NONE);
                log.error("Challenger World: coins of mission " + m.quest() + " of account " + accId
                        + " were not saved, so the mission stays unpaid");
                return false;
            }
        }
        return true;
    }

    /** Puts a balance back after a failed payment (the coin write already reached the ledger and the record). */
    private static void restoreBalance(Char chr, int record, Integer before) {
        if (before == null) {
            return;
        }
        try {
            writeBalance(chr, record, before);
            setPoint(chr, record, before);
        } catch (Exception e) {
            log.error("Challenger World: could not restore the " + record + " balance of " + chr.getName(), e);
        }
    }

    /** The display half of a paid mission: the coins were already added by {@link #credit}. */
    private static void pay(Char chr, Mission m) {
        completeQuest(chr, m.quest());
        markSeasonalClear(chr, m);
        if (m.kind() == Kind.WEEKLY) {
            // the weekly rows grey out on 506011/506012/506013 state=1 (UIWindowEvent2 2606Challengers)
            setRecord(chr, m.quest(), "state", "1");
        }
        chr.chatMessage(ChatType.Notice2, String.format("Challenger mission done: %s (%,d points, %,d coins%s).",
                m.note(), m.points(), m.coins(), m.advanced() > 0 ? ", " + m.advanced() + " Advanced Challenger Coins" : ""));
    }

    private static boolean giveCoins(Char chr, Mission m) {
        boolean coins = addPoints(chr, CHALLENGER_POINT_RECORD, m.coins());
        boolean advanced = addPoints(chr, ADVANCED_POINT_RECORD, m.advanced());
        return coins && advanced;
    }

    /**
     * @return whether the account may still buy this week's Weekly Progression Pass (the window shows 1 or 0)
     */
    public static boolean weeklyPassAvailable(Char chr) {
        ChallengerSeason season = runningSeason(chr);
        if (season == null || chr.getAccount() == null) {
            return false;
        }
        int bought = Math.max(0, ledger.read(chr.getAccount().getId(), ChallengerWorld.LEDGER_KIND,
                seasonKey(season, "weeklyPass:" + week()), SwordieCoinRewards.EVER));
        return bought < 1;
    }

    /** The window's "Weekly Progression Pass <n>": 600535 passCnt, one a week per account (600535 is per character). */
    static void syncPassCount(Char chr, ChallengerSeason season) {
        if (season == null || chr.getQuestManager() == null || chr.getAccount() == null) {
            return;
        }
        int bought = Math.max(0, ledger.read(chr.getAccount().getId(), ChallengerWorld.LEDGER_KIND,
                seasonKey(season, "weeklyPass:" + week()), SwordieCoinRewards.EVER));
        setRecord(chr, CHALLENGER_POINT_RECORD, "passWeek", week());
        setRecord(chr, CHALLENGER_POINT_RECORD, "passCnt", bought >= 1 ? "0" : "1");
    }

    /** Adds Challenger Coins to the account's shared balance (the weekly reward and other event gifts). */
    public static boolean grantCoins(Char chr, int amount) {
        return addPoints(chr, CHALLENGER_POINT_RECORD, amount);
    }

    /** @return the tier's index in the window's order (bronze 0 … challenger 8), or -1 */
    static int tierIndex(String tierId) {
        java.util.List<Tier> tiers = tiers();
        for (int i = 0; i < tiers.size(); i++) {
            if (tiers.get(i).id().equals(tierId)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Claims one row of a reached tier: marks 600582 r&lt;tier*10 + slot&gt; and sends the row's item once.
     *
     * @return whether the row paid now
     */
    public static boolean claimTierReward(Char chr, String tierId, int slot) {
        int tier = tierIndex(tierId);
        if (tier < 0 || chr.getScriptManager() == null) {
            return false;
        }
        if (!"1".equals(chr.getScriptManager().getQRValue(TIER_REWARD_RECORD, "t" + tier))) {
            return false;
        }
        int key = tier * 10 + slot;
        // the window greys a claim button by its own record and key: 600537 r<tier><slot> for bronze to platinum,
        // 600582 r<tier><slot> above (UIWindowEvent2 button:reward:*)
        int claimRecord = tier <= 3 ? TIER_REWARD_RECORD : TIER_CLAIM_RECORD;
        String claimKey = "r" + tier + slot;
        TierReward reward = TIER_REWARDS.get().stream()
                .filter(r -> r.tier().equals(tierId) && r.slot() == slot).findFirst().orElse(null);
        if (reward == null) {
            return false;
        }
        // the window's row stays claimable while its record is below its count (the row's threshold is the count)
        String claimed = chr.getScriptManager().getQRValue(claimRecord, claimKey);
        if (claimedCount(claimed) >= reward.count()) {
            return false;
        }
        if (tier <= 3 && "1".equals(chr.getScriptManager().getQRValue(TIER_CLAIM_RECORD, "r" + key))) {
            // paid before the window's key was matched: mark the window's key, pay nothing again
            setRecord(chr, claimRecord, claimKey, String.valueOf(reward.count()));
            return false;
        }
        // the marker first: a gift that fails to save must not leave the reward claimable again
        setRecord(chr, claimRecord, claimKey, String.valueOf(reward.count()));
        EventGifts.give(chr, reward.item(), reward.count(), "Challenger World " + tierId + " tier reward");
        return true;
    }

    private static int claimedCount(String value) {
        try {
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The tier's slot count, for the button range the window sends. */
    static int tierSlots(String tierId) {
        return (int) TIER_REWARDS.get().stream().filter(r -> r.tier().equals(tierId)).count();
    }

    /** The window's "Weekly Progression Pass": 10,000 Cash each, one a week (CSS 2026-11-22, Cassandra). */
    public static final int WEEKLY_PASS_COST = 10_000;
    /** What the pass pays: the weekly mission's 1,500 Challenger Coins. */
    public static final int WEEKLY_PASS_REWARD = 1_500;

    /**
     * Buys the week's Weekly Progression Pass with Cash and completes the weekly mission with it.
     *
     * @return the line to show the player, whether it worked or not
     */
    public static String buyWeeklyPass(Char chr) {
        ChallengerSeason season = runningSeason(chr);
        if (season == null) {
            return "The Challenger World season is not running.";
        }
        var account = chr.getAccount();
        if (account == null) {
            return "Try again.";
        }
        int accId = account.getId();
        String passKey = seasonKey(season, "weeklyPass:" + week());
        int bought = Math.max(0, ledger.read(accId, ChallengerWorld.LEDGER_KIND, passKey, SwordieCoinRewards.EVER));
        if (bought >= 1) {
            return "You can buy one Weekly Progression Pass a week.";
        }
        long have = (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
        if (have < WEEKLY_PASS_COST) {
            return String.format("The Weekly Progression Pass costs %,d Cash. You have %,d.", WEEKLY_PASS_COST,
                    have);
        }
        boolean prepaidFirst = net.swordie.ms.constants.ServerFeatures.forAccount(account)
                .on(net.swordie.ms.constants.ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID);
        int prepaid = Math.max(0, account.getNxPrepaid());
        int credit = Math.max(0, account.getNxCredit());
        int fromPrepaid = prepaidFirst ? Math.min(WEEKLY_PASS_COST, prepaid)
                : Math.max(0, WEEKLY_PASS_COST - credit);
        int fromCredit = WEEKLY_PASS_COST - fromPrepaid;
        if (fromPrepaid > prepaid || fromCredit > credit) {
            return "Not enough Cash.";
        }
        account.setNxPrepaid(prepaid - fromPrepaid);
        account.setNxCredit(credit - fromCredit);
        if (!claimWeekly(chr, season)) {
            account.setNxPrepaid(account.getNxPrepaid() + fromPrepaid);
            account.setNxCredit(account.getNxCredit() + fromCredit);
            return "This week's weekly mission is already complete.";
        }
        if (!ledger.write(accId, ChallengerWorld.LEDGER_KIND, passKey, SwordieCoinRewards.EVER, bought + 1)) {
            log.error("Challenger World: the Weekly Progression Pass of " + chr.getName() + " was not saved");
        }
        setRecord(chr, CHALLENGER_POINT_RECORD, "passWeek", week());
        setRecord(chr, CHALLENGER_POINT_RECORD, "passCnt", "0");
        if (!grantCoins(chr, WEEKLY_PASS_REWARD)) {
            releaseWeekly(chr, season);
            return "The reward could not be paid. Please try again.";
        }
        return String.format("Weekly Progression Pass used: the weekly mission is complete. You received %,d "
                + "Challenger Coins.", WEEKLY_PASS_REWARD);
    }

    /** @return whether the balance was saved: a failed write leaves the record untouched so a retry can pay it */
    private static boolean addPoints(Char chr, int record, int delta) {
        if (delta <= 0) {
            return true;
        }
        if (!isCoinRecord(record)) {
            setPoint(chr, record, pointValue(chr, record) + delta);
            return true;
        }
        synchronized (ChallengerMissions.class) {
            Integer stored = storedBalance(chr, record);
            if (stored == null) {
                if (coinKey(chr, record) != null) {
                    log.error("Challenger World: balance of " + chr.getName() + " is unknown, so nothing was added");
                    return false;
                }
                setPoint(chr, record, pointValue(chr, record) + delta);
                return true;
            }
            int balance = stored + delta;
            if (!writeBalance(chr, record, balance)) {
                log.error("Challenger World: " + delta + " coins of " + chr.getName() + " were not saved");
                return false;
            }
            setPoint(chr, record, balance);
            return true;
        }
    }

    /**
     * @return how many tiers the account reached this season (0 … 9), or -1 when its points can't be read; 0 for a
     * character outside a running Challenger season
     */
    public static int reachedTier(Char chr) {
        ChallengerSeason season = runningSeason(chr);
        if (season == null) {
            return 0;
        }
        if (chr.getAccount() == null) {
            return -1;
        }
        int accId = chr.getAccount().getId();
        int points = ledger.read(accId, ChallengerWorld.LEDGER_KIND, seasonKey(season, "points"),
                SwordieCoinRewards.EVER);
        if (points == Integer.MAX_VALUE) {
            return -1;
        }
        return tiersReached(Math.max(0, points), doneMissions(season, accId));
    }

    /** @return whether a tier's boss mission is done for this account, as {@link #tiersReached} asks */
    private static IntPredicate doneMissions(ChallengerSeason season, int accId) {
        return defeat -> missions().stream().filter(m -> m.done() == defeat)
                .anyMatch(m -> {
                    int done = ledger.read(accId, ChallengerWorld.LEDGER_KIND, seasonKey(season, "m:" + m.quest()),
                            SwordieCoinRewards.EVER);
                    return done != AccountLedger.NONE && done != Integer.MAX_VALUE;
                });
    }

    private static void checkTiers(Char chr, ChallengerSeason season) {
        int accId = chr.getAccount().getId();
        int points = Math.max(0, ledger.read(accId, ChallengerWorld.LEDGER_KIND, seasonKey(season, "points"),
                SwordieCoinRewards.EVER));
        if (points == Integer.MAX_VALUE) {
            return;
        }
        int reached = tiersReached(points, doneMissions(season, accId));
        setRecord(chr, CHALLENGER_POINT_RECORD, "score", String.valueOf(points));
        if (reached > 0) {
            setRecord(chr, CHALLENGER_POINT_RECORD, "tier", String.valueOf(reached));
        }
        // every reached tier stays visible with a claim button: 600537 t0..t<reached-1>, not only the newly reached
        for (int i = 0; i < reached; i++) {
            setRecord(chr, TIER_REWARD_RECORD, "t" + i, "1");
        }
        String tierKey = seasonKey(season, "tier");
        int given;
        synchronized (ChallengerMissions.class) {
            given = Math.max(0, ledger.read(accId, ChallengerWorld.LEDGER_KIND, tierKey, SwordieCoinRewards.EVER));
            if (given == Integer.MAX_VALUE || reached <= given
                    || !ledger.write(accId, ChallengerWorld.LEDGER_KIND, tierKey, SwordieCoinRewards.EVER, reached)) {
                return;
            }
        }
        List<Tier> tiers = tiers();
        for (int i = given; i < reached; i++) {
            Tier tier = tiers.get(i);
            setRecord(chr, TIER_REWARD_RECORD, "t" + i, "1");
            chr.chatMessage(ChatType.Notice2, String.format("Challenger World: you reached %s (%,d points).",
                    tier.name(), points));
            EventGifts.give(chr, tier.medal(), 1, "Challenger World Season " + season.number() + " " + tier.name()
                    + " medal");
            completeQuest(chr, tier.quest());
        }
        // the tier's passive follows at once, not only at the next field entry
        ChallengerWorld.syncWorldPassiveAndSend(chr);
    }

    /** The quest done on this character as Quest.wz completes it (its Act: the weekly ones' state=1 record). */
    private static void completeQuest(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null || qm.hasQuestCompleted(questId)) {
            return;
        }
        Quest started = qm.getQuestById(questId);
        if (started == null || started.getStatus() != net.swordie.ms.enums.QuestStatus.Started) {
            // the client's own flow starts a mission quest (autoStart) before it completes; the record goes out as Started
            chr.getScriptManager().startQuestNoCheck(questId);
        }
        if (!qm.completeQuest(questId)) {
            // the quest data may not carry this event quest: write the completed record the client reads directly
            Quest quest = qm.getQuestById(questId);
            if (quest == null) {
                quest = new Quest(questId, net.swordie.ms.enums.QuestStatus.Started);
                qm.addQuest(quest);
            }
            if (quest.getStatus() != net.swordie.ms.enums.QuestStatus.Completed) {
                quest.setStatus(net.swordie.ms.enums.QuestStatus.Completed);
                quest.setCompletedTime(net.swordie.ms.util.FileTime.currentTime());
                qm.sendRecord(quest);
            }
        }
    }

    /** @return the account's points this season, or -1 when unknown */
    public static int points(Char chr) {
        ChallengerSeason season = ChallengerSeason.current();
        if (season == null || chr.getAccount() == null) {
            return -1;
        }
        int p = ledger.read(chr.getAccount().getId(), ChallengerWorld.LEDGER_KIND, seasonKey(season, "points"),
                SwordieCoinRewards.EVER);
        return p == Integer.MAX_VALUE ? -1 : Math.max(0, p);
    }
}
