package net.swordie.ms.life

import net.swordie.ms.client.character.skills.info.SkillInfo
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.SkillData
import org.apache.logging.log4j.LogManager
import java.util.function.Supplier

/** The client closes on a summon whose skill has no summon node in Skill.wz, so none is created for it. */
object SummonNode {

    private val log = LogManager.getLogger(SummonNode::class.java)

    private val EXEMPT: Supplier<Set<Int>> = DataTable.cached("summon-without-node") { t: DataTable ->
        val ids = HashSet<Int>()
        for (r in t.rows()) {
            ids.add(r.i("skill"))
        }
        ids
    }

    private val warned: MutableSet<Int> = HashSet()

    /** False for a known skill without a summon node (one warning per skill); non-skill ids pass. */
    @JvmStatic
    fun canSpawn(skillId: Int): Boolean {
        val ok = canSpawn(SkillData.getSkillInfoById(skillId), skillId, EXEMPT.get())
        if (!ok) {
            synchronized(warned) {
                if (warned.add(skillId)) {
                    log.warn("No summon created for skill {}: Skill.wz has no summon node", skillId)
                }
            }
        }
        return ok
    }

    internal fun canSpawn(si: SkillInfo?, skillId: Int, exempt: Set<Int>): Boolean =
        si == null || si.isSummon() || exempt.contains(skillId)
}
