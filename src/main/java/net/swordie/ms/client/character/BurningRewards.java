package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
            if (r.kind() == Kind.HYPER) {
                continue;
            }
            try {
                synchronized (BurningRewards.class) {
                    if (ledger.has(accId, LEDGER_KIND, r.key(), SwordieCoinRewards.EVER)
                            || !ledger.write(accId, LEDGER_KIND, r.key(), SwordieCoinRewards.EVER, r.count())) {
                        continue;
                    }
                }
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
}
