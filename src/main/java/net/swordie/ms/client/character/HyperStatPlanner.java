package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Picks the Hyper Stat level worth the most per point, judged by the same gear score as @upgrades
 * ({@link UpgradeFinder#statScorer}): what the next level adds, divided by its SP cost.
 */
final class HyperStatPlanner {

    private static final int CRIT_RATE_CAP = 100;

    /** What a Hyper Stat gives at a level (empty at level 0). */
    interface Effects {
        Map<BaseStat, Integer> at(int skillId, int level);
    }

    private HyperStatPlanner() {
    }

    /**
     * @param requiredArc the Arcane Force the character's area asks for (0 = none: Arcane Power is worth nothing)
     * @param ownArc      the Arcane Force it has, guild bonus included
     * @return the Hyper Stat to raise next, or 0 when none adds anything within {@code available} points
     */
    static int next(Char chr, Collection<Integer> candidates, int available, Effects effects, int ownArc,
                    int requiredArc) {
        ToDoubleFunction<Map<BaseStat, Integer>> score = UpgradeFinder.statScorer(chr);
        int critRoom = Math.max(0, CRIT_RATE_CAP - chr.getTotalStat(BaseStat.cr));
        int best = 0;
        double bestValue = 0;
        for (int id : candidates) {
            Skill sk = chr.getSkill(id, true);
            if (sk == null || sk.getCurrentLevel() >= sk.getMaxLevel()) {
                continue;
            }
            int level = sk.getCurrentLevel();
            int cost = SkillConstants.getNeededSpForHyperStatSkill(level + 1);
            if (cost > available) {
                continue;
            }
            Map<BaseStat, Integer> gain = id == Job.HYPER_STAT_ARCANE_FORCE
                    ? arcGain(level, ownArc, requiredArc)
                    : difference(effects.at(id, level + 1), effects.at(id, level));
            gain.computeIfPresent(BaseStat.cr, (k, v) -> Math.min(v, critRoom));
            double value = score.applyAsDouble(gain) / cost;
            if (value > bestValue) {
                best = id;
                bestValue = value;
            }
        }
        return best;
    }

    private static Map<BaseStat, Integer> difference(Map<BaseStat, Integer> next, Map<BaseStat, Integer> now) {
        Map<BaseStat, Integer> res = new HashMap<>();
        for (var e : next.entrySet()) {
            int d = e.getValue() - now.getOrDefault(e.getKey(), 0);
            if (d != 0) {
                res.put(e.getKey(), d);
            }
        }
        return res;
    }

    /** Arcane Power is worth the damage the area's Arcane Force rating gains, and only while it is short of it. */
    private static Map<BaseStat, Integer> arcGain(int level, int ownArc, int requiredArc) {
        Map<BaseStat, Integer> res = new HashMap<>();
        if (requiredArc <= 0 || ownArc >= requiredArc) {
            return res;
        }
        int added = Job.getHyperArcaneForce(level + 1) - Job.getHyperArcaneForce(level);
        int before = GameConstants.getArcaneForceMultiplier(ownArc * 100 / requiredArc);
        int after = GameConstants.getArcaneForceMultiplier((ownArc + added) * 100 / requiredArc);
        if (after > before) {
            res.put(BaseStat.damR, after - before);
        }
        return res;
    }
}
