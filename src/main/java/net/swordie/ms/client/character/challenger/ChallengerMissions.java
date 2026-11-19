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
import java.util.Objects;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/** Challenger World missions and tiers (challenger-missions.tsv, challenger-tiers.tsv), once per account. */
public final class ChallengerMissions {

    private static final Logger log = LogManager.getLogger(ChallengerMissions.class);

    public static final int CHALLENGER_COIN = 4310386;
    public static final int ADVANCED_CHALLENGER_COIN = 4310405;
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
            checkTiers(chr, season);
        } catch (Exception e) {
            log.error("Challenger World: login of " + chr.getName(), e);
        }
        checkSeasonal(chr);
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
                    completeQuest(chr, m.quest());
                } else {
                    complete(chr, season, m);
                }
            } catch (Exception e) {
                log.error("Challenger World: seasonal mission " + m.quest() + " of " + chr.getName(), e);
            }
        }
    }

    public static void onLevelUp(Char chr, int oldLevel, int newLevel) {
        ChallengerSeason season = runningSeason(chr);
        if (season == null) {
            return;
        }
        for (Mission m : levelMissions(oldLevel, newLevel)) {
            complete(chr, season, m);
        }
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
            if (credited) {
                giveCoins(chr, m);
                checkTiers(chr, season);
            }
        } catch (Exception e) {
            log.error("Challenger World: claim of mission " + questId + " by " + chr.getName(), e);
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
        int accId = chr.getAccount().getId();
        String key = seasonKey(season, "week:" + week());
        synchronized (ChallengerMissions.class) {
            if (ledger.has(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER)
                    || !ledger.write(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER, m.quest())) {
                return;
            }
        }
        pay(chr, m);
    }

    /** A mission done: its points and coins once per account, its quest shown done on this character. */
    static void complete(Char chr, ChallengerSeason season, Mission m) {
        try {
            if (!credit(chr, season, m)) {
                return;
            }
            pay(chr, m);
            checkTiers(chr, season);
        } catch (Exception e) {
            log.error("Challenger World: mission " + m.quest() + " of " + chr.getName(), e);
        }
    }

    /** @return whether the mission was new for the account: then it is marked done and its points added */
    private static boolean credit(Char chr, ChallengerSeason season, Mission m) {
        int accId = chr.getAccount().getId();
        String key = seasonKey(season, "m:" + m.quest());
        synchronized (ChallengerMissions.class) {
            if (ledger.has(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER)) {
                return false;
            }
            if (!ledger.write(accId, ChallengerWorld.LEDGER_KIND, key, SwordieCoinRewards.EVER, 1)) {
                log.error("Challenger World: mission " + m.quest() + " of account " + accId + " not saved");
                return false;
            }
            if (m.points() > 0) {
                String pointsKey = seasonKey(season, "points");
                int points = Math.max(0, ledger.read(accId, ChallengerWorld.LEDGER_KIND, pointsKey,
                        SwordieCoinRewards.EVER));
                ledger.write(accId, ChallengerWorld.LEDGER_KIND, pointsKey, SwordieCoinRewards.EVER,
                        points + m.points());
            }
        }
        return true;
    }

    private static void pay(Char chr, Mission m) {
        completeQuest(chr, m.quest());
        chr.chatMessage(ChatType.Notice2, String.format("Challenger mission done: %s (%,d points, %,d coins%s).",
                m.note(), m.points(), m.coins(), m.advanced() > 0 ? ", " + m.advanced() + " Advanced Challenger Coins" : ""));
        giveCoins(chr, m);
    }

    private static void giveCoins(Char chr, Mission m) {
        EventGifts.give(chr, CHALLENGER_COIN, m.coins(), m.coins() + " Challenger Coins");
        EventGifts.give(chr, ADVANCED_CHALLENGER_COIN, m.advanced(), m.advanced() + " Advanced Challenger Coins");
    }

    private static void checkTiers(Char chr, ChallengerSeason season) {
        int accId = chr.getAccount().getId();
        int points = Math.max(0, ledger.read(accId, ChallengerWorld.LEDGER_KIND, seasonKey(season, "points"),
                SwordieCoinRewards.EVER));
        if (points == Integer.MAX_VALUE) {
            return;
        }
        int reached = tiersReached(points, defeat -> missions().stream().filter(m -> m.done() == defeat)
                .anyMatch(m -> {
                    int done = ledger.read(accId, ChallengerWorld.LEDGER_KIND, seasonKey(season, "m:" + m.quest()),
                            SwordieCoinRewards.EVER);
                    return done != AccountLedger.NONE && done != Integer.MAX_VALUE;
                }));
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
            chr.chatMessage(ChatType.Notice2, String.format("Challenger World: you reached %s (%,d points).",
                    tier.name(), points));
            EventGifts.give(chr, tier.medal(), 1, "Challenger World Season " + season.number() + " " + tier.name()
                    + " medal");
            completeQuest(chr, tier.quest());
        }
    }

    /** The quest done on this character as Quest.wz completes it (its Act: the weekly ones' state=1 record). */
    private static void completeQuest(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        if (qm != null && !qm.hasQuestCompleted(questId)) {
            qm.completeQuest(questId);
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
