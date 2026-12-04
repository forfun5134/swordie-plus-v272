package net.swordie.ms.loaders

/** resources/data/final-attack-skills.tsv: Skill.wz finalAttack nodes, the final attacks that can follow an attack. */
object FinalAttackData {

    private val BY_ATTACK: java.util.function.Supplier<Map<Int, Set<Int>>> =
        DataTable.cached("final-attack-skills") { t ->
            val byAttack = HashMap<Int, MutableSet<Int>>()
            for (r in t.rows()) {
                byAttack.computeIfAbsent(r.i("skill")) { HashSet() }.add(r.i("finalAttack"))
            }
            byAttack.replaceAll { _, finalAttacks -> java.util.Set.copyOf(finalAttacks) }
            java.util.Map.copyOf(byAttack)
        }

    /** The final attacks the attack's finalAttack node names; empty when it has none. */
    @JvmStatic
    fun after(attackSkillId: Int): Set<Int> = BY_ATTACK.get().getOrDefault(attackSkillId, emptySet())
}
