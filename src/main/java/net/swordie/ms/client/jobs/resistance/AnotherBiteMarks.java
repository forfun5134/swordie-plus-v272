package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/** The Another Bite stacks on the mobs a Wild Hunter's attacks reached: each Crossbow hit spends one on a mob it hits. */
class AnotherBiteMarks {

    private static final int HIT_DELAY_STEP_MS = 70;
    private static final int HIT_DELAY_MAX_MS = 280;

    private static final class Mark {
        int stacks;
        long lastGainMs;
    }

    private final Map<Integer, Mark> marks = new LinkedHashMap<>();

    void gain(Collection<Integer> mobObjectIds, int stacks, int maxStacks, long nowMs) {
        for (int mobObjectId : mobObjectIds) {
            Mark mark = marks.computeIfAbsent(mobObjectId, id -> new Mark());
            mark.stacks = Math.min(maxStacks, mark.stacks + stacks);
            mark.lastGainMs = nowMs;
        }
    }

    /** Takes one stack from each hit mob that has any; the bonus hits for them, one after another. */
    List<AdventurerMark.Hit> spend(Collection<Integer> hitMobObjectIds) {
        List<AdventurerMark.Hit> hits = new ArrayList<>();
        for (int mobObjectId : hitMobObjectIds) {
            Mark mark = marks.get(mobObjectId);
            if (mark != null && mark.stacks > 0) {
                mark.stacks--;
                hits.add(new AdventurerMark.Hit(mobObjectId, Math.min(hits.size() * HIT_DELAY_STEP_MS, HIT_DELAY_MAX_MS)));
            }
        }
        return hits;
    }

    /** Drops the marks of mobs that are gone and those older than the mark's time. */
    void prune(IntPredicate isGone, long nowMs, long durationMs) {
        Iterator<Map.Entry<Integer, Mark>> it = marks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Mark> entry = it.next();
            if (isGone.test(entry.getKey()) || nowMs - entry.getValue().lastGainMs > durationMs) {
                it.remove();
            }
        }
    }

    List<AdventurerMark.Stacked> entries(long nowMs) {
        List<AdventurerMark.Stacked> entries = new ArrayList<>();
        for (Map.Entry<Integer, Mark> entry : marks.entrySet()) {
            entries.add(new AdventurerMark.Stacked(entry.getKey(), entry.getValue().stacks,
                    (int) (nowMs - entry.getValue().lastGainMs)));
        }
        return entries;
    }

    boolean isEmpty() {
        return marks.isEmpty();
    }

    void clear() {
        marks.clear();
    }
}
