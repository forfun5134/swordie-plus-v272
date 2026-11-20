package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Burning level rewards (burning-level-rewards.tsv, setting burning_level_rewards), once per account. Hyper Burning MAX's
 * are claimed in its gift window (BurningGifts), as on GMS v272; the others come with the level.
 */
public final class BurningRewards {

    private static final Logger log = LogManager.getLogger(BurningRewards.class);

    static final String SOL_ERDA = "sol_erda";
    private static final String LEDGER_KIND = "burning_reward";

    record Reward(Kind kind, int level, int item, int count, int slot, int needsQuest, String note) {
        boolean isSolErda() {
            return item == 0;
        }

        String key() {
            return kind.name().toLowerCase(Locale.ROOT) + ":" + level + ":" + item;
        }
    }

    private static final Supplier<List<Reward>> REWARDS = DataTable.cached("burning-level-rewards", t -> {
        List<Reward> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            String reward = r.str("reward").trim();
            list.add(new Reward(Kind.valueOf(r.str("kind").trim().toUpperCase(Locale.ROOT)), r.i("level"),
                    SOL_ERDA.equals(reward) ? 0 : Integer.parseInt(reward), r.i("count"), intOr(r.str("slot"), -1),
                    intOr(r.str("needs"), 0), r.str("note").trim()));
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

    static List<Reward> all() {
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

    /** @return the rewards of the levels from oldLevel (left out) to newLevel, each for the event of its level */
    static List<Reward> due(CharacterStat cs, int oldLevel, int newLevel) {
        List<Reward> res = new ArrayList<>();
        for (Reward r : all()) {
            if (r.level() > oldLevel && r.level() <= newLevel && r.kind() == kindAt(cs, r.level())) {
                res.add(r);
            }
        }
        return res;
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
        if (chr.getAccount() == null || !ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.BURNING_LEVEL_REWARDS)) {
            return;
        }
        int accId = chr.getAccount().getId();
        for (Reward r : due(chr.getAvatarData().getCharacterStat(), oldLevel, newLevel)) {
            if (r.kind() == Kind.HYPER || r.kind() == Kind.BEYOND) {
                continue;
            }
            if (claim(accId, r)) {
                grant(chr, r);
            }
        }
    }

    /** The Beyond Burning window's claim record (UI.wz qrexKey 611..803). */
    public static final int BEYOND_RECORD = 600524;
    private static final int BEYOND_FIRST_LEVEL = 261;
    private static final int BEYOND_LAST_LEVEL = 280;

    /** A Beyond gift level's rewards, in the window's slot order. */
    static List<Reward> beyondRewardsOf(int level) {
        List<Reward> list = new ArrayList<>();
        for (Reward r : all()) {
            if (r.kind() == Kind.BEYOND && r.level() == level) {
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
        if (chr.getAccount() == null) {
            return;
        }
        int accId = chr.getAccount().getId();
        Map<String, String> values = new LinkedHashMap<>();
        for (Reward r : all()) {
            if (r.kind() == Kind.BEYOND && r.slot() >= 0) {
                values.put(beyondKey(r.level(), r.slot()), claimed(accId, r) ? "1" : "0");
            }
        }
        String sel = chr.getScriptManager().getQRValue(BEYOND_RECORD, "sel");
        values.put("sel", sel == null || sel.isEmpty() ? "261" : sel);
        setRecords(chr, BEYOND_RECORD, values);
    }

    /** The first reached gift level that still has an unclaimed reward (the window opens on the first step), or 0. */
    public static int currentBeyondLevel(Char chr) {
        if (chr.getAccount() == null) {
            return 0;
        }
        int accId = chr.getAccount().getId();
        for (int level = BEYOND_FIRST_LEVEL; level <= Math.min(BEYOND_LAST_LEVEL, chr.getLevel()); level++) {
            for (Reward r : beyondRewardsOf(level)) {
                if (!claimed(accId, r)) {
                    return level;
                }
            }
        }
        return 0;
    }

    /** The step the window last selected (its step buttons 10..30), or 0. */
    public static int selectedBeyondLevel(Char chr) {
        return chr.getQuestManager() == null ? 0 : parseInt(
                chr.getScriptManager().getQRValue(BEYOND_RECORD, "sel"), 0);
    }

    static void selectBeyondLevel(Char chr, int level) {
        setRecord(chr, BEYOND_RECORD, "sel", String.valueOf(level));
    }

    /** @return whether this level still has a reward the account can claim */
    public static boolean hasUnclaimedBeyond(Char chr, int level) {
        if (chr.getAccount() == null) {
            return false;
        }
        int accId = chr.getAccount().getId();
        return beyondRewardsOf(level).stream().anyMatch(r -> !claimed(accId, r));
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
        if (chr.getAccount() == null || level < BEYOND_FIRST_LEVEL || level > BEYOND_LAST_LEVEL
                || level > chr.getLevel()) {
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

    private static int claimBeyond(Char chr, List<Integer> levels) {
        int accId = chr.getAccount().getId();
        List<Reward> due = new ArrayList<>();
        for (Reward r : all()) {
            if (r.kind() != Kind.BEYOND || r.level() > chr.getLevel()
                    || (levels != null && !levels.contains(r.level())) || claimed(accId, r)) {
                continue;
            }
            due.add(r);
        }
        if (due.isEmpty()) {
            return 0;
        }
        if (!BurningGifts.fits(chr, due)) {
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
        java.util.Set<Integer> claimedLevels = new java.util.LinkedHashSet<>();
        for (Reward r : due) {
            claimedLevels.add(r.level());
        }
        for (int level : claimedLevels) {
            boolean all = beyondRewardsOf(level).stream().allMatch(r -> claimed(accId, r));
            if (all) {
                BurningGifts.completeStepQuest(chr, level);
            }
        }
        return claimed;
    }

    /** The window shows a claimed step from record 600524's key: 600 + (level - 260) * 10 + slot + 1. */
    static String beyondKey(int level, int slot) {
        return String.valueOf(600 + (level - 260) * 10 + slot + 1);
    }

    private static void markBeyond(Char chr, Reward r) {
        if (r.slot() < 0 || chr.getQuestManager() == null) {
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
        quest.getProperties().clear();
        quest.getProperties().putAll(all);
        quest.getPropertiesEx().clear();
        quest.getPropertiesEx().putAll(all);
        quest.setQRValueToProperties();
        quest.setQRExValueToPropertiesEx();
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
