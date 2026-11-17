package net.swordie.ms.loaders;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** resources/data/final-attack-skills.tsv: Skill.wz finalAttack nodes, the final attacks that can follow an attack. */
public final class FinalAttackData {

    private static final Supplier<Map<Integer, Set<Integer>>> BY_ATTACK = DataTable.cached("final-attack-skills", t -> {
        Map<Integer, Set<Integer>> byAttack = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            byAttack.computeIfAbsent(r.i("skill"), attack -> new HashSet<>()).add(r.i("finalAttack"));
        }
        byAttack.replaceAll((attack, finalAttacks) -> Set.copyOf(finalAttacks));
        return Map.copyOf(byAttack);
    });

    private FinalAttackData() {
    }

    /** The final attacks the attack's finalAttack node names; empty when it has none. */
    public static Set<Integer> after(int attackSkillId) {
        return BY_ATTACK.get().getOrDefault(attackSkillId, Set.of());
    }
}
