package net.swordie.ms.client.character

/**
 * A pool of test characters, one class each, that plays every class in turn: the next class is the one played the
 * fewest turns (list order breaks ties), and the pool makes room for it one member at a time, the longest-playing
 * first, once the last turn began a swap time ago.
 */
object TestClassRotation {

    /**
     * @param classes the classes in list order (final job ids)
     * @param turns   turns each class has played so far (missing: none)
     * @param playing the classes in the pool now
     * @return the next class to play, or -1 when every class is playing
     */
    @JvmStatic
    fun nextClass(classes: List<Int>, turns: Map<Int, Int>, playing: Set<Int>): Int {
        var best = -1
        var bestTurns = Int.MAX_VALUE
        for (job in classes) {
            val t = turns.getOrDefault(job, 0)
            if (!playing.contains(job) && t < bestTurns) {
                best = job
                bestTurns = t
            }
        }
        return best
    }

    /**
     * @param turnStarts when each pool member's turn began (ms)
     * @param poolSize   how many the pool holds
     * @param swapMs     how long between two swaps (0 or less: never)
     * @return the index of the member whose turn ends now, or -1 (the pool isn't full, or the newest turn began less
     * than swapMs ago)
     */
    @JvmStatic
    fun ending(turnStarts: List<Long>, poolSize: Int, now: Long, swapMs: Long): Int {
        if (swapMs <= 0 || poolSize <= 0 || turnStarts.size < poolSize) {
            return -1
        }
        var oldest = -1
        var newest = Long.MIN_VALUE
        for (i in turnStarts.indices) {
            val t = turnStarts[i]
            newest = maxOf(newest, t)
            if (oldest < 0 || t < turnStarts[oldest]) {
                oldest = i
            }
        }
        return if (now - newest >= swapMs) oldest else -1
    }

    /**
     * Each of a set taken in turn (a test character's attacks): the smallest id after the last one taken, from the
     * start again past the end.
     *
     * @return the next id, or -1 when there are none
     */
    @JvmStatic
    fun nextInTurn(ids: Collection<Int>, last: Int): Int {
        var first = -1
        var after = -1
        for (id in ids) {
            if (first < 0 || id < first) {
                first = id
            }
            if (id > last && (after < 0 || id < after)) {
                after = id
            }
        }
        return if (after >= 0) after else first
    }
}
