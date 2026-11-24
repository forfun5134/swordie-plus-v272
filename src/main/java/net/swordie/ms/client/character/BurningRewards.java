package net.swordie.ms.client.character;

import java.util.LinkedHashSet;
import java.util.Set;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Burning level rewards (burning-level-rewards.tsv, setting burning_level_rewards), once per account. Hyper Burning MAX's
 * are claimed in its gift window and Beyond's in the Beyond window (BurningGifts), as on GMS v272; the others come with
 * the level. Under a run the run's gift table, cap and level_rewards switch decide.
 */
public final class BurningRewards {

    private static final Logger log = LogManager.getLogger(BurningRewards.class);

    static final String SOL_ERDA = "sol_erda";
    public static final String LEDGER_KIND = "burning_reward";

    /** @param symbolLevel the level a symbol is given at, or the level its coupon names; 0 for any other item */
    public record Reward(Kind kind, int level, int item, int count, int slot, int needsQuest, int symbolLevel,
                         String note) {
        public boolean isSolErda() {
            return item == 0;
        }

        public String key() {
            return kind.name().toLowerCase(Locale.ROOT) + ":" + level + ":" + item;
        }
    }

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("burning-level-rewards", t -> {
        List<Reward> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            String reward = r.str("reward").trim();
            list.add(new Reward(Kind.valueOf(r.str("kind").trim().toUpperCase(Locale.ROOT)), r.i("level"),
                    SOL_ERDA.equals(reward) ? 0 : Integer.parseInt(reward), r.i("count"), intOr(r.str("slot"), -1),
                    intOr(r.str("needs"), 0), intOr(r.str("symbol_level"), 0), r.str("note").trim()));
        }
        return List.copyOf(list);
    });

    private static int intOr(String value, int fallback) {
        String v = value == null ? "" : value.trim();
        return v.isEmpty() ? fallback : Integer.parseInt(v);
    }

    private static AccountLedger ledger = AccountLedger.DATABASE;

    private BurningRewards() {
    }

    static synchronized AccountLedger useLedger(AccountLedger next) {
        AccountLedger old = ledger;
        ledger = next;
        return old;
    }

    public static List<Reward> all() {
        return REWARDS.get();
    }

    /** @return the event the character burns in when it reaches this level, or null */
    static Kind kindAt(CharacterStat cs, int level) {
        if (cs.getBurningType() == BurningModule.TYPE_NONE || cs.isBurningEnded()
                || BurningModule.isExcludedJob(cs.getJob()) || level > BurningModule.finalLevel(cs)) {
            return null;
        }
        if (cs.getBurningType() == BurningModule.TYPE_TERA) {
            return Kind.TERA;
        }
        Window hyper = BurningWindows.of(BurningModule.hyperKind(cs.getBurningType()));
        if (BurningModule.isHyper(cs.getBurningType()) && hyper != null && level <= hyper.maxLevel()) {
            return Kind.HYPER;
        }
        return Kind.BEYOND;
    }

    /**
     * @return the event a run's burn pays the rewards of at this level: the run's track, up to the run's cap, whatever
     * v272's windows say; null when it is none
     */
    static Kind kindAt(CharacterStat cs, int level, EventContext run) {
        if (cs.getBurningType() == BurningModule.TYPE_NONE || cs.isBurningEnded()
                || BurningModule.isExcludedJob(cs.getJob()) || level > RunBurns.cap(run.profile(), run.track())) {
            return null;
        }
        return run.track() == Track.BEYOND ? Kind.BEYOND : Kind.HYPER;
    }

    /** @return the rewards of the levels from oldLevel (left out) to newLevel, each for the event of its level */
    static List<Reward> due(CharacterStat cs, int oldLevel, int newLevel) {
        return due(cs, oldLevel, newLevel, Optional.empty());
    }

    static List<Reward> due(CharacterStat cs, int oldLevel, int newLevel, Optional<EventContext> run) {
        List<Reward> res = new ArrayList<>();
        for (Reward r : RunRewards.all(run)) {
            Kind kind = run.isPresent() ? kindAt(cs, r.level(), run.get()) : kindAt(cs, r.level());
            if (r.level() > oldLevel && r.level() <= newLevel && r.kind() == kind) {
                res.add(r);
            }
        }
        return res;
    }

    /** @return whether the character's burn pays its level rewards: the run's switch under a run, else the world's */
    static boolean enabled(Char chr, Optional<EventContext> run) {
        if (run.isPresent()) {
            return RunBurns.on(run.get(), RunBurns.LEVEL_REWARDS);
        }
        return !BurningModule.isRunBurn(chr) && ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.BURNING_LEVEL_REWARDS);
    }

    /** Whether the account already has this reward. */
    static boolean claimed(int accId, Reward r) {
        return ledger.has(accId, LEDGER_KIND, r.key(), SwordieCoinRewards.EVER);
    }

    /** Records the reward for the account; false when it was already there. */
    static synchronized boolean claim(int accId, Reward r) {
        return !claimed(accId, r) && ledger.write(accId, LEDGER_KIND, r.key(), SwordieCoinRewards.EVER, r.count());
    }

    public static void onLevelUp(Char chr, int oldLevel, int newLevel) {
        Optional<EventContext> run = BurningModule.runOfBurn(chr);
        if (chr.getAccount() == null || !enabled(chr, run)) {
            return;
        }
        int accId = chr.getAccount().getId();
        for (Reward r : due(chr.getAvatarData().getCharacterStat(), oldLevel, newLevel, run)) {
            // Hyper Burning MAX's gifts and Beyond's are claimed in their windows (BurningGifts), as on GMS v272
            if (r.kind() == Kind.HYPER || r.kind() == Kind.BEYOND) {
                continue;
            }
            if (claim(accId, r)) {
                grant(chr, r);
            }
        }
    }

    /** The Beyond Burning window's claim record (UI.wz burningBeyond qrexKey 611..803). */
    public static final int BEYOND_RECORD = 600524;
    static final int BEYOND_FIRST_LEVEL = 261;
    static final int BEYOND_LAST_LEVEL = 280;
    private static final int BEYOND_KEY_BASE = 600;
    private static final int BEYOND_KEYS_PER_STEP = 10;

    /**
     * @return the run whose Beyond gifts the character claims: the run its Beyond burn is in, else a run still taking
     * claims in which it is the designated Beyond burner; empty for v272's own Beyond Burning
     */
    static Optional<EventContext> beyondRun(Char chr) {
        Optional<EventContext> run = BurningModule.runOfBurn(chr).filter(r -> r.track() == Track.BEYOND);
        if (run.isPresent() || chr.getAccount() == null || !BurningModule.isRunBurn(chr)) {
            return run;
        }
        return BurningEventService.get().held(chr, Track.BEYOND, BurningModule.now()).stream().findFirst();
    }

    /**
     * @return the last Beyond gift level the character may claim from the window, 0 when it may claim none: under a run
     * the run's cap, while the run's level rewards are on and the burn is the run's (also once it ended at the cap, not
     * when the player ended it early); otherwise while v272's Beyond Burning lasts
     */
    static int beyondClaimLevel(Char chr, Optional<EventContext> run) {
        if (chr.getAvatarData() == null || chr.getAccount() == null) {
            return 0;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (run.isPresent()) {
            if (!enabled(chr, run) || BurningModule.endedEarly(chr)) {
                return 0;
            }
            return Math.min(BEYOND_LAST_LEVEL, RunBurns.cap(run.get().profile(), run.get().track()));
        }
        if (!enabled(chr, run) || kindAt(cs, BEYOND_FIRST_LEVEL) != Kind.BEYOND) {
            return 0;
        }
        return Math.min(BEYOND_LAST_LEVEL, BurningModule.finalLevel(cs));
    }

    /** @return the last Beyond gift level the character has reached and may claim, below 261 when none */
    public static int beyondReachedLevel(Char chr) {
        return Math.min(beyondLastLevel(chr), chr.getLevel());
    }

    /** @return the last Beyond gift level the character may claim once reached, 0 when it may claim none */
    public static int beyondLastLevel(Char chr) {
        return beyondClaimLevel(chr, beyondRun(chr));
    }

    /**
     * @return the first Beyond gift level the character may claim: from the level its burn started at (inclusive, as
     * the window counts the step reached), so a character set as Beyond at a higher level gets no gift of the levels
     * it reached before
     */
    public static int beyondFirstLevel(Char chr) {
        int start = chr.getAvatarData() == null ? 0 : chr.getAvatarData().getCharacterStat().getBurningStartLevel();
        return Math.max(BEYOND_FIRST_LEVEL, start);
    }

    /** @return whether the character may use the Beyond window's claim buttons */
    public static boolean canClaimBeyond(Char chr) {
        return beyondClaimLevel(chr, beyondRun(chr)) >= BEYOND_FIRST_LEVEL;
    }

    /** A Beyond gift level's rewards as the run gives them (the shipped ones with no run), in the window's slot order. */
    static List<Reward> beyondRewardsOf(Optional<EventContext> run, int level) {
        List<Reward> list = new ArrayList<>();
        for (Reward r : RunRewards.of(run, Kind.BEYOND)) {
            if (r.level() == level) {
                list.add(r);
            }
        }
        list.sort(Comparator.comparingInt(Reward::slot));
        return list;
    }

    /** Creates the Beyond claim record before the window checks it (an absent record can disable its buttons). */
    public static void ensureBeyondRecord(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        syncBeyondRecord(chr);
    }

    /**
     * Writes every Beyond reward's 600524 key as the window's HBM counterpart does: 0 when it can be claimed, 1 when
     * the account has it. The client's Claim button checks these keys, not only the step quests.
     */
    public static void syncBeyondRecord(Char chr) {
        if (chr.getAccount() == null || chr.getQuestManager() == null) {
            return;
        }
        int accId = chr.getAccount().getId();
        Optional<EventContext> run = beyondRun(chr);
        Map<String, String> values = new LinkedHashMap<>();
        for (Reward r : RunRewards.of(run, Kind.BEYOND)) {
            if (r.slot() > 0) {
                values.put(beyondKey(r.level(), r.slot()), claimed(accId, r) ? "1" : "0");
            }
        }
        String sel = chr.getScriptManager().getQRValue(BEYOND_RECORD, "sel");
        values.put("sel", sel == null || sel.isEmpty() ? String.valueOf(BEYOND_FIRST_LEVEL) : sel);
        setRecords(chr, BEYOND_RECORD, values);
    }

    /** The first reached gift level that still has an unclaimed reward (the window opens on the first step), or 0. */
    public static int currentBeyondLevel(Char chr) {
        if (chr.getAccount() == null) {
            return 0;
        }
        Optional<EventContext> run = beyondRun(chr);
        int last = Math.min(beyondClaimLevel(chr, run), chr.getLevel());
        for (int level = beyondFirstLevel(chr); level <= last; level++) {
            if (hasUnclaimedBeyond(chr, run, level)) {
                return level;
            }
        }
        return 0;
    }

    /** The step the window last selected (its step buttons 10..30), or 0. */
    public static int selectedBeyondLevel(Char chr) {
        return chr.getQuestManager() == null ? 0 : parseInt(
                chr.getScriptManager().getQRValue(BEYOND_RECORD, "sel"), 0);
    }

    /** @return whether this level still has a reward the account can claim */
    public static boolean hasUnclaimedBeyond(Char chr, int level) {
        return hasUnclaimedBeyond(chr, beyondRun(chr), level);
    }

    private static boolean hasUnclaimedBeyond(Char chr, Optional<EventContext> run, int level) {
        if (chr.getAccount() == null || level < beyondFirstLevel(chr)) {
            return false;
        }
        int accId = chr.getAccount().getId();
        return beyondRewardsOf(run, level).stream().anyMatch(r -> !claimed(accId, r));
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * Claims one gift level, as the window's Receive button (button 0, the level shown) does.
     *
     * @return how many were claimed, 0 when none are left, -1 when the inventory can't take them
     */
    public static int claimBeyondStep(Char chr, int level) {
        if (chr.getAccount() == null || level < BEYOND_FIRST_LEVEL || level > BEYOND_LAST_LEVEL) {
            return 0;
        }
        return claimBeyond(chr, List.of(level));
    }

    /**
     * Claims every reached gift, as the window's Claim All (button 3000) does.
     *
     * @return how many were claimed, 0 when none are left, -1 when the inventory can't take them
     */
    public static int claimBeyond(Char chr) {
        if (chr.getAccount() == null) {
            return 0;
        }
        return claimBeyond(chr, null);
    }

    /**
     * Claims the reached gifts of the levels (all of them with null): once per account, in the ledger the run's reward
     * counts read; under a run its gift table and cap decide which.
     */
    private static int claimBeyond(Char chr, List<Integer> levels) {
        int accId = chr.getAccount().getId();
        Optional<EventContext> run = beyondRun(chr);
        int first = beyondFirstLevel(chr);
        int last = Math.min(beyondClaimLevel(chr, run), chr.getLevel());
        List<Reward> due = new ArrayList<>();
        for (Reward r : RunRewards.of(run, Kind.BEYOND)) {
            if (r.level() < first || r.level() > last || (levels != null && !levels.contains(r.level()))
                    || claimed(accId, r)) {
                continue;
            }
            due.add(r);
        }
        if (due.isEmpty()) {
            return 0;
        }
        // Sol Erda goes to the HEXA gauge, not the inventory
        if (!BurningGifts.fits(chr, due.stream().filter(r -> !r.isSolErda()).toList())) {
            return -1;
        }
        int claimed = 0;
        for (Reward r : due) {
            if (claim(accId, r)) {
                grant(chr, r);
                claimed++;
            }
            markBeyond(chr, r);
        }
        Set<Integer> claimedLevels = new LinkedHashSet<>();
        for (Reward r : due) {
            claimedLevels.add(r.level());
        }
        for (int level : claimedLevels) {
            if (beyondRewardsOf(run, level).stream().allMatch(r -> claimed(accId, r))) {
                BurningGifts.completeStepQuest(chr, level);
            }
        }
        return claimed;
    }

    /** The window shows a claimed step from record 600524's key: 600 + (level - 260) * 10 + the reward's place (1..). */
    static String beyondKey(int level, int slot) {
        return String.valueOf(BEYOND_KEY_BASE + (level - BurningModule.HYPER_MAX_LEVEL) * BEYOND_KEYS_PER_STEP + slot);
    }

    private static void markBeyond(Char chr, Reward r) {
        if (r.slot() <= 0 || chr.getQuestManager() == null) {
            return;
        }
        setRecord(chr, BEYOND_RECORD, beyondKey(r.level(), r.slot()), "1");
    }

    /**
     * Writes a key of a record the client reads as quest-ex, in both copies: the window's qrex checks and the
     * server's own reads then tell the same story.
     */
    private static void setRecord(Char chr, int record, String key, String value) {
        setRecords(chr, record, Map.of(key, value));
    }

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
        Map<String, String> all = new LinkedHashMap<>();
        all.putAll(quest.getProperties());
        all.putAll(quest.getPropertiesEx());
        all.putAll(values);
        quest.replaceProperties(all);
        quest.putPropertiesEx(all);
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    private static void grant(Char chr, Reward r) {
        try {
            String reason = String.format("Burning level %d reward: %s x%d", r.level(), r.note(), r.count());
            if (r.isSolErda()) {
                HexaModule.addSolErda(chr, r.count());
                chr.chatMessage(String.format("You received a reward: %s.", reason));
            } else {
                EventGifts.give(chr, r.item(), r.count(), reason);
            }
        } catch (Exception e) {
            log.error(String.format("Burning: level %d reward %d of %s", r.level(), r.item(), chr.getName()), e);
        }
    }
}
