package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The marks Lethe's vassals leave on mobs (Assize). A vassal's own attack leaves its kind as the mob's magical mark;
 * an Edict or Dominus attack adds one stacked mark of its vassal kind. GMS keeps a mark until the client reports the
 * mob gone and lists the mobs in object id order.
 */
public class AssizeMarks {
    public static final int IMP = 0;
    public static final int VARGR = 1;
    public static final int DREAD_KNIGHT = 2;
    public static final int AZRATH = 3;
    private static final int KINDS = 4;
    private static final int NO_KIND = -1;

    private static final class Mark {
        private int kind = NO_KIND;
        private int[] stacks;
        private long hitAt;
        private int shownDelay;
    }

    private final Map<Integer, Mark> marks = new TreeMap<>();

    private synchronized Mark hit(int mobObjectId, int hitDelayMs, long now) {
        Mark mark = marks.get(mobObjectId);
        if (mark == null) {
            mark = new Mark();
            mark.shownDelay = hitDelayMs;
            marks.put(mobObjectId, mark);
        }
        mark.hitAt = now;
        return mark;
    }

    /** A hit that leaves no mark of its own (a charging imp): the mob is listed and its time starts again. */
    public synchronized void touch(int mobObjectId, long now) {
        hit(mobObjectId, 0, now);
    }

    /** A vassal's own attack. @return whether the mob carried another vassal kind's mark */
    public synchronized boolean mark(int mobObjectId, int kind, int hitDelayMs, long now) {
        Mark mark = hit(mobObjectId, hitDelayMs, now);
        boolean changed = mark.kind != NO_KIND && mark.kind != kind;
        mark.kind = kind;
        return changed;
    }

    /** An Edict or Dominus attack: one more stacked mark of the kind. @return whether another kind has marks to consume */
    public synchronized boolean stack(int mobObjectId, int kind, int hitDelayMs, long now) {
        Mark mark = hit(mobObjectId, hitDelayMs, now);
        if (mark.stacks == null) {
            mark.stacks = new int[KINDS];
        }
        mark.stacks[kind]++;
        return largestOther(mark.stacks, kind) != NO_KIND;
    }

    /** Takes one stacked mark from the other kind that has the most (the lower kind on a tie), as GMS does. */
    public synchronized void consume(int mobObjectId, int kind) {
        Mark mark = marks.get(mobObjectId);
        if (mark == null || mark.stacks == null) {
            return;
        }
        int other = largestOther(mark.stacks, kind);
        if (other != NO_KIND) {
            mark.stacks[other]--;
        }
    }

    private static int largestOther(int[] stacks, int kind) {
        int best = NO_KIND;
        for (int i = 0; i < stacks.length; i++) {
            if (i != kind && stacks[i] > 0 && (best == NO_KIND || stacks[i] > stacks[best])) {
                best = i;
            }
        }
        return best;
    }

    public synchronized void remove(Collection<Integer> mobObjectIds) {
        mobObjectIds.forEach(marks::remove);
    }

    public synchronized void clear() {
        marks.clear();
    }

    public synchronized boolean isEmpty() {
        return marks.isEmpty();
    }

    /** The packet entries; the hit delay of a newly marked mob is sent once. */
    public synchronized List<AdventurerMark.Vassal> entries(long now) {
        List<AdventurerMark.Vassal> entries = new ArrayList<>(marks.size());
        for (Map.Entry<Integer, Mark> e : marks.entrySet()) {
            Mark mark = e.getValue();
            entries.add(new AdventurerMark.Vassal(e.getKey(), (int) (now - mark.hitAt), mark.shownDelay, mark.kind,
                    mark.stacks == null ? null : mark.stacks.clone()));
            mark.shownDelay = 0;
        }
        return entries;
    }
}
