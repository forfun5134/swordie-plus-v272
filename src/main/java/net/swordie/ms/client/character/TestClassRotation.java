package net.swordie.ms.client.character;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A pool of test characters, one class each, that plays every class in turn: the next class is the one played the
 * fewest turns (list order breaks ties), and the pool makes room for it one member at a time, the longest-playing
 * first, once the last turn began a swap time ago.
 */
public final class TestClassRotation {

    private TestClassRotation() {
    }

    /**
     * @param classes the classes in list order (final job ids)
     * @param turns   turns each class has played so far (missing: none)
     * @param playing the classes in the pool now
     * @return the next class to play, or -1 when every class is playing
     */
    public static int nextClass(List<Integer> classes, Map<Integer, Integer> turns, Set<Integer> playing) {
        int best = -1;
        int bestTurns = Integer.MAX_VALUE;
        for (int job : classes) {
            int t = turns.getOrDefault(job, 0);
            if (!playing.contains(job) && t < bestTurns) {
                best = job;
                bestTurns = t;
            }
        }
        return best;
    }

    /**
     * @param turnStarts when each pool member's turn began (ms)
     * @param poolSize   how many the pool holds
     * @param swapMs     how long between two swaps (0 or less: never)
     * @return the index of the member whose turn ends now, or -1 (the pool isn't full, or the newest turn began less
     * than swapMs ago)
     */
    public static int ending(List<Long> turnStarts, int poolSize, long now, long swapMs) {
        if (swapMs <= 0 || poolSize <= 0 || turnStarts.size() < poolSize) {
            return -1;
        }
        int oldest = -1;
        long newest = Long.MIN_VALUE;
        for (int i = 0; i < turnStarts.size(); i++) {
            long t = turnStarts.get(i);
            newest = Math.max(newest, t);
            if (oldest < 0 || t < turnStarts.get(oldest)) {
                oldest = i;
            }
        }
        return now - newest >= swapMs ? oldest : -1;
    }

    /**
     * Each of a set taken in turn (a test character's attacks): the smallest id after the last one taken, from the
     * start again past the end.
     *
     * @return the next id, or -1 when there are none
     */
    public static int nextInTurn(Collection<Integer> ids, int last) {
        int first = -1;
        int after = -1;
        for (int id : ids) {
            if (first < 0 || id < first) {
                first = id;
            }
            if (id > last && (after < 0 || id < after)) {
                after = id;
            }
        }
        return after >= 0 ? after : first;
    }
}
