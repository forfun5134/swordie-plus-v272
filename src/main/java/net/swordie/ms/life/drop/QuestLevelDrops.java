package net.swordie.ms.life.drop;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/**
 * Quest items that any monster around the player's level drops while the quest is in progress, as Quest.wz asks for
 * with "gather X by defeating monsters around your level" (resources/data/quest-level-drops.tsv).
 */
public final class QuestLevelDrops {

    public record Rule(int quest, int item, int need, int chance, int below, int above) {
    }

    private static final Supplier<List<Rule>> RULES = DataTable.cached("quest-level-drops", t -> {
        List<Rule> rules = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rules.add(new Rule(r.i("quest"), r.i("item"), r.i("need"), r.i("chance"), r.i("below"), r.i("above")));
        }
        return List.copyOf(rules);
    });

    private QuestLevelDrops() {
    }

    /** The rules that apply to a kill: quest in progress, monster inside the level window, fewer than `need` held. */
    static List<Rule> applicable(int charLevel, int mobLevel, IntPredicate questInProgress, IntUnaryOperator held) {
        List<Rule> out = new ArrayList<>();
        for (Rule r : RULES.get()) {
            if (mobLevel >= charLevel - r.below() && mobLevel <= charLevel + r.above()
                    && questInProgress.test(r.quest()) && held.applyAsInt(r.item()) < r.need()) {
                out.add(r);
            }
        }
        return out;
    }

    /** Adds this kill's quest item rows for the player who gets the drops. */
    public static void add(Set<DropInfo> drops, Char killer, int mobLevel) {
        if (killer == null || killer.getQuestManager() == null) {
            return;
        }
        var qm = killer.getQuestManager();
        IntUnaryOperator held = item -> killer.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                .filter(i -> i.getItemId() == item).mapToInt(i -> i.getQuantity()).sum();
        for (Rule r : applicable(killer.getLevel(), mobLevel, qm::hasQuestInProgress, held)) {
            drops.add(new DropInfo(r.item(), r.chance(), 1, 1));
        }
    }
}
