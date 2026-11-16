package net.swordie.ms.life;

import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/** The client closes on a summon whose skill has no summon node in Skill.wz, so none is created for it. */
public final class SummonNode {
    private static final Logger log = LogManager.getLogger(SummonNode.class);
    private static final Supplier<Set<Integer>> EXEMPT = DataTable.cached("summon-without-node", t -> {
        Set<Integer> ids = new HashSet<>();
        for (DataTable.Row r : t.rows()) {
            ids.add(r.i("skill"));
        }
        return ids;
    });
    private static final Set<Integer> warned = new HashSet<>();

    private SummonNode() {
    }

    /** False for a known skill without a summon node (one warning per skill); non-skill ids pass. */
    public static boolean canSpawn(int skillId) {
        boolean ok = canSpawn(SkillData.getSkillInfoById(skillId), skillId, EXEMPT.get());
        if (!ok) {
            synchronized (warned) {
                if (warned.add(skillId)) {
                    log.warn("No summon created for skill {}: Skill.wz has no summon node", skillId);
                }
            }
        }
        return ok;
    }

    static boolean canSpawn(SkillInfo si, int skillId, Set<Integer> exempt) {
        return si == null || si.isSummon() || exempt.contains(skillId);
    }
}
