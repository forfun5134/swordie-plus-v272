package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.BossUiPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Champion Trials (quests 102241, 102187-102190): the champion clears the trial boss solo within 20 minutes, which
 * sets record 102198 clear=1 so the quest can be handed in, and then ranks up in the Legion window (1127 type 2).
 * Rank C -> B: Hard Lotus, B -> A: Hard Verus Hilla, A -> S: Hard Black Mage, S -> SS: Hard Chosen Seren,
 * SS -> SSS: Normal Kalos the Guardian (Quest.wz texts). The boss window offers a champion the trial boss's Champion
 * button (difficulty 7), enterable while that trial runs; it enters the same maps as the trial's difficulty, and any
 * solo clear by a champion with the trial running counts.
 */
public class ChampionTrials {

    public static final long TIME_LIMIT_MS = 20 * 60 * 1000L;
    /** v272 notes: Black Mage's Champion Mode clock is 20 minutes (the same as the others here). */
    public static final long BLACK_MAGE_TIME_LIMIT_MS = 20 * 60 * 1000L;
    /** Final Damage cut (%) per trial rank (ChampionModule.TRIAL_QUESTS): Lotus H, Verus Hilla H, Black Mage H, Seren H, Kalos N. */
    private static final int[] DAMAGE_CUT_PERCENT = {30, 30, 25, 30, 30};
    private static final int LOTUS_HARD = BossConstants.LOTUS_HARD_P3;
    private static final int VERUS_HILLA_HARD = BossConstants.VERUS_HILLA_HARD;
    private static final int BLACK_MAGE_HARD = 8880519; // the level 275 set's last phase (280 is Extreme)

    /** The boss window's Champion button. */
    public static final int CHAMPION_DIFFICULTY = 7;
    /** Boss window order (BossParty.img) and difficulty of each trial's boss, by trial rank. */
    private static final int[][] TRIAL_BOSSES = {{13, 2}, {24, 2}, {25, 2}, {28, 2}, {30, 1}};
    private static final String CLEARED = "1";

    private static final Map<Instance, Long> starts = Collections.synchronizedMap(new WeakHashMap<>());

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

    private static boolean canEnterChampionMode(Char chr, int trial) {
        return activeTrial(chr) == trial
                && !CLEARED.equals(chr.getScriptManager().getQRValue(ChampionModule.TRIAL_RECORD, "clear"));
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

    /** The trial whose boss fight holds this field, or -1 (Hard Lotus, Hard Verus Hilla, Hard Black Mage, Hard Seren, Normal Kalos). */
    static int trialOfField(int fieldId) {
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
     * Damage cut goes here. Champion Mode is a solo champion with the trial running on that trial's boss maps.
     */
    public static long onMobDamage(Mob mob, Char attacker, long damage) {
        if (attacker == null || damage <= 0 || mob.getField() == null || !mob.isBoss()) {
            return damage;
        }
        int trial = trialOfField(mob.getField().getId());
        if (trial < 0 || activeTrial(attacker) != trial) {
            return damage;
        }
        Instance inst = attacker.getInstance();
        if (inst == null || inst.getChars().size() != 1) {
            return damage;
        }
        return cutDamage(damage, trial);
    }

    private static void clear(Char chr, int trial) {
        Instance inst = chr.getInstance();
        if (inst == null || inst.getChars().size() != 1) {
            return; // solo only
        }
        Long start = starts.get(inst);
        if (start != null && System.currentTimeMillis() - start > timeLimitMs(trial)) {
            chr.chatMessage(ChatType.SystemNotice, String.format("Champion Trial: more than %d minutes passed, so it "
                    + "doesn't count.", TimeUnit.MILLISECONDS.toMinutes(timeLimitMs(trial))));
            return;
        }
        chr.getScriptManager().setQRValue(ChampionModule.TRIAL_RECORD, "clear", "1");
        chr.chatMessage(ChatType.SystemNotice, "Champion Trial cleared! Report to Sir Hamselot.");
    }

    /** Field.onMobDeath */
    public static void onMobDeath(Field field, Mob mob) {
        int id = mob.getTemplateId();
        int need = id == LOTUS_HARD ? 0 : id == VERUS_HILLA_HARD ? 1 : id == BLACK_MAGE_HARD ? 2 : -1;
        if (need < 0) {
            return;
        }
        for (Char chr : field.getChars()) {
            if (activeTrial(chr) == need) {
                clear(chr, need);
            }
        }
    }

    /** Char warp: remembers when a boss instance began, and the Seren/Kalos reward maps count as their clears. */
    public static void onFieldEnter(Char chr, Field field) {
        if (chr == null || field == null) {
            return;
        }
        Instance inst = chr.getInstance();
        if (inst != null) {
            starts.putIfAbsent(inst, System.currentTimeMillis());
        }
        int fid = field.getId();
        int need = fid == BossConstants.serenRewardField(1) ? 3 : fid == BossConstants.KALOS_REWARD_FIELDS[1] ? 4 : -1;
        if (need >= 0 && activeTrial(chr) == need) {
            clear(chr, need);
        }
    }
}
