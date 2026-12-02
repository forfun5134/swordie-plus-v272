package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.BossUiPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Champion Trials (quests 102241, 102187-102190): the champion clears the trial boss solo within 20 minutes and then
 * ranks up in the Legion window (1127 type 2). Rank C -> B: Hard Lotus, B -> A: Hard Verus Hilla, A -> S: Hard Black
 * Mage, S -> SS: Hard Chosen Seren, SS -> SSS: Normal Kalos the Guardian (Quest.wz texts). The boss window offers a
 * champion the trial boss's Champion button (difficulty 7), enterable while that trial runs; it enters the same maps as
 * the trial's difficulty. Going in that way is Champion Mode: GMS v272 starts the trial's hidden run quest (102242,
 * 102203-102206) as the champion goes in. Its Quest.wz end asks for one kill of the boss (Lotus's phase 3, Verus Hilla,
 * or the Black Mage, Seren and Kalos treasure chests), the client completes it by itself once the kill counts, and its
 * Act sets 102198 clear to the trial's number (1-5), which the trial quest's hand-in asks for.
 */
public class ChampionTrials {

    public static final long TIME_LIMIT_MS = 20 * 60 * 1000L;
    /** v272 notes: Black Mage's Champion Mode clock is 20 minutes (the same as the others here). */
    public static final long BLACK_MAGE_TIME_LIMIT_MS = 20 * 60 * 1000L;
    /** Final Damage cut (%) per trial rank (ChampionModule.TRIAL_QUESTS): Lotus H, Verus Hilla H, Black Mage H, Seren H, Kalos N. */
    private static final int[] DAMAGE_CUT_PERCENT = {30, 30, 25, 30, 30};
    /** The hidden run quest of each trial (Quest.wz "... Champion Trial"), by trial rank. */
    public static final int[] RUN_QUESTS = {102242, 102203, 102204, 102205, 102206};

    /** The boss window's Champion button. */
    public static final int CHAMPION_DIFFICULTY = 7;
    /** Boss window order (BossParty.img) and difficulty of each trial's boss, by trial rank. */
    private static final int[][] TRIAL_BOSSES = {{13, 2}, {24, 2}, {25, 2}, {28, 2}, {30, 1}};
    /**
     * The waiting room the boss window's Enter of each trial's difficulty goes to (boss-ui-entries.tsv), where GMS v272
     * starts the run quest; Kalos (Normal) has none there, so its run starts on its first fight map.
     */
    private static final int[] WAITING_ROOMS = {350069700, 450020900, 450021200, 410030100};
    /** The instance property holding the characters a boss instance has seen go in. */
    private static final String ENTERED_KEY = "championTrialEntered";

    /** A champion's Champion Mode state for this session (Char.getChampionTrialSession). */
    public static final class Session {
        /** The trial whose Champion button was picked, until the champion goes into that boss's maps, or -1. */
        private volatile int pick = -1;
        /** When the current run began, so an old run's clock leaves a newer run alone; 0 for none. */
        private volatile long runStart;
    }

    /** The trial (index into ChampionModule.TRIAL_QUESTS) this character is on, or -1. */
    private static int activeTrial(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return -1;
        }
        int slot = ChampionModule.getSlotOf(chr);
        if (slot < 0) {
            return -1;
        }
        int rank = ChampionModule.getSlots(chr.getAccount())[slot].rank;
        if (rank < 0 || rank >= ChampionModule.TRIAL_QUESTS.length) {
            return -1;
        }
        QuestManager qm = chr.getQuestManager();
        int quest = ChampionModule.TRIAL_QUESTS[rank];
        return qm.hasQuestInProgress(quest) ? rank : -1;
    }

    /** The trial whose boss the boss window shows for this boss (window order), or -1. */
    static int trialOfBoss(int boss) {
        for (int i = 0; i < TRIAL_BOSSES.length; i++) {
            if (TRIAL_BOSSES[i][0] == boss) {
                return i;
            }
        }
        return -1;
    }

    /** The 102198 clear value the trial's run quest sets (Quest.wz Act setEx) and its hand-in asks for. */
    public static String clearValue(int trial) {
        return String.valueOf(trial + 1);
    }

    private static boolean canEnterChampionMode(Char chr, int trial) {
        return activeTrial(chr) == trial
                && !clearValue(trial).equals(chr.getScriptManager().getQRValue(ChampionModule.TRIAL_RECORD, "clear"));
    }

    /** Whether this champion fights its trial's boss in Champion Mode: the trial runs and so does its run quest. */
    static boolean inChampionMode(Char chr, int trial) {
        return trial >= 0 && activeTrial(chr) == trial && chr.getQuestManager().hasQuestInProgress(RUN_QUESTS[trial]);
    }

    /**
     * The Champion button of the boss window for a champion on a trial boss, or null (not a champion, or a boss
     * without a trial): enterable while that boss's trial runs and isn't cleared yet.
     */
    public static BossUiPacket.Entry championEntry(Char chr, int boss, boolean practice) {
        int trial = trialOfBoss(boss);
        if (trial < 0 || chr.getAccount() == null || ChampionModule.getSlotOf(chr) < 0) {
            return null;
        }
        return new BossUiPacket.Entry(CHAMPION_DIFFICULTY, canEnterChampionMode(chr, trial)
                ? BossUiPacket.EntryState.ENTERABLE : BossUiPacket.EntryState.CONDITIONS_NOT_MET, practice);
    }

    /** @return the trial difficulty of the boss its Champion button enters, or -1 for any other button */
    public static int championBaseDifficulty(int boss, int difficulty) {
        int trial = trialOfBoss(boss);
        return difficulty == CHAMPION_DIFFICULTY && trial >= 0 ? TRIAL_BOSSES[trial][1] : -1;
    }

    /**
     * The difficulty an Enter of the boss window goes in at: the Champion button enters the trial's difficulty while
     * the trial runs; otherwise the difficulty pressed (the Champion button then has no entry and is refused).
     */
    public static int entryDifficulty(Char chr, int boss, int difficulty) {
        int base = championBaseDifficulty(boss, difficulty);
        if (base < 0 || chr.getAccount() == null || !canEnterChampionMode(chr, trialOfBoss(boss))) {
            return difficulty;
        }
        return base;
    }

    /** BOSS_UI_REQUEST Enter: remembers whether a champion picked its trial boss's Champion button. */
    public static void onBossUiEnter(Char chr, int boss, int difficulty) {
        int trial = trialOfBoss(boss);
        if (trial < 0 || chr.getAccount() == null) {
            return;
        }
        chr.getChampionTrialSession().pick = difficulty == CHAMPION_DIFFICULTY && canEnterChampionMode(chr, trial)
                ? trial : -1;
    }

    /** The trial whose waiting room or boss fight holds this field, or -1 (Hard Lotus, Hard Verus Hilla, Hard Black Mage, Hard Seren, Normal Kalos). */
    static int trialOfField(int fieldId) {
        for (int i = 0; i < WAITING_ROOMS.length; i++) {
            if (WAITING_ROOMS[i] == fieldId) {
                return i;
            }
        }
        if (BossConstants.getLotusV265Mode(fieldId) == 1) {
            return 0;
        }
        if (fieldId == BossConstants.VERUS_HILLA_HARD_FIELD) {
            return 1;
        }
        if (BossConstants.getBlackMageMode(fieldId) == 0) {
            return 2;
        }
        if (BossConstants.getSerenMode(fieldId) == 1) {
            return 3;
        }
        if (BossConstants.getKalosMode(fieldId) == 1) {
            return 4;
        }
        return -1;
    }

    /** The clock of a trial. */
    static long timeLimitMs(int trial) {
        return trial == 2 ? BLACK_MAGE_TIME_LIMIT_MS : TIME_LIMIT_MS;
    }

    /** A hit after the trial's Final Damage cut, never below 1 while the hit did damage. */
    static long cutDamage(long damage, int trial) {
        if (damage <= 0 || trial < 0 || trial >= DAMAGE_CUT_PERCENT.length) {
            return damage;
        }
        return Math.max(1, damage - damage / 100 * DAMAGE_CUT_PERCENT[trial]);
    }

    /**
     * Mob.damage: the client computes player damage and the server applies it here, so the Champion Mode Final
     * Damage cut goes here. Champion Mode is a solo champion with its trial's run quest going on that boss's maps.
     */
    public static long onMobDamage(Mob mob, Char attacker, long damage) {
        if (attacker == null || damage <= 0 || mob.getField() == null || !mob.isBoss()) {
            return damage;
        }
        int trial = trialOfField(mob.getField().getId());
        if (!inChampionMode(attacker, trial)) {
            return damage;
        }
        Instance inst = attacker.getInstance();
        if (inst == null || inst.getChars().size() != 1) {
            return damage;
        }
        return cutDamage(damage, trial);
    }

    /** Starts the trial's run quest afresh and its clock: a run still going when the clock ends no longer counts. */
    static void startRun(Char chr, int trial) {
        QuestManager qm = chr.getQuestManager();
        int id = RUN_QUESTS[trial];
        if (qm.getQuestById(id) != null) {
            qm.removeQuest(id);
        }
        Quest run = QuestData.createQuestFromId(id);
        if (run == null) {
            return;
        }
        qm.addQuest(run);
        startRunClock(chr, trial);
    }

    private static void startRunClock(Char chr, int trial) {
        Session session = chr.getChampionTrialSession();
        long start = Math.max(System.currentTimeMillis(), session.runStart + 1);
        session.runStart = start;
        EventManager.addEvent(() -> endRunClock(chr, trial, start), timeLimitMs(trial), TimeUnit.MILLISECONDS);
    }

    /**
     * The waiting room's Yes: Champion Mode is fought on a 20 minute fight clock that starts here, and the run's clock
     * starts again with it. GMS sends 1200 s at the first fight map, where the waiting room showed Hard's 1800 s, though
     * the run quest started at the room's entry.
     *
     * @return the fight clock (s) the party leaves this waiting room with
     */
    public static int fightClock(Char chr, int room, int clock) {
        int trial = trialOfField(room);
        if (!inChampionMode(chr, trial)) {
            return clock;
        }
        startRunClock(chr, trial);
        int limit = (int) TimeUnit.MILLISECONDS.toSeconds(timeLimitMs(trial));
        return clock > 0 ? Math.min(clock, limit) : limit;
    }

    private static void endRunClock(Char chr, int trial, long start) {
        Session session = chr.getChampionTrialSession();
        if (session.runStart != start) {
            return;
        }
        session.runStart = 0;
        if (chr.getQuestManager().hasQuestInProgress(RUN_QUESTS[trial])) {
            chr.getQuestManager().removeQuest(RUN_QUESTS[trial]);
            chr.chatMessage(ChatType.SystemNotice, String.format("Champion Trial: more than %d minutes passed, so "
                    + "this run doesn't count.", TimeUnit.MILLISECONDS.toMinutes(timeLimitMs(trial))));
        }
    }

    /** @return whether this is the character's first map of this boss instance */
    @SuppressWarnings("unchecked")
    private static boolean firstEntry(Instance inst, Char chr) {
        Set<Integer> seen = (Set<Integer>) inst.getProperties()
                .computeIfAbsent(ENTERED_KEY, k -> ConcurrentHashMap.newKeySet());
        return seen.add(chr.getId());
    }

    /** Ends a run that didn't finish, when the champion goes into its trial's boss another way. */
    static void dropRun(Char chr, int trial) {
        if (chr.getQuestManager().hasQuestInProgress(RUN_QUESTS[trial])) {
            chr.getChampionTrialSession().runStart = 0;
            chr.getQuestManager().removeQuest(RUN_QUESTS[trial]);
        }
    }

    /**
     * Char warp: the first map of a boss instance of the champion's trial starts Champion Mode when the champion picked
     * the Champion button and goes in alone; going in otherwise ends an unfinished run.
     */
    public static void onFieldEnter(Char chr, Field field) {
        if (chr == null || field == null || chr.getAccount() == null) {
            return;
        }
        int trial = trialOfField(field.getId());
        Instance inst = chr.getInstance();
        if (trial < 0 || inst == null || activeTrial(chr) != trial || !firstEntry(inst, chr)) {
            return;
        }
        Session session = chr.getChampionTrialSession();
        int pick = session.pick;
        session.pick = -1;
        if (pick == trial && inst.getChars().size() == 1) {
            startRun(chr, trial);
        } else {
            if (pick == trial) {
                chr.chatMessage(ChatType.SystemNotice, "Champion Mode can only be challenged solo.");
            }
            dropRun(chr, trial);
        }
    }
}
