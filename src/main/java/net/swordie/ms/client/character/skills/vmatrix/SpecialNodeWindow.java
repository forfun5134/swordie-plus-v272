package net.swordie.ms.client.character.skills.vmatrix;

/** Counts events inside a time window that opens with the first one: the condition is met when enough come in before it closes. */
final class SpecialNodeWindow {
    private long windowEnd;
    private int count;

    /**
     * @param amount events to add at this moment
     * @param needed events the condition asks for
     * @param validTime how long the window stays open after its first event, in ms
     * @return whether the condition is met now (the count starts over when it is)
     */
    boolean add(long now, int amount, int needed, int validTime) {
        if (count == 0 || now > windowEnd) {
            count = 0;
            windowEnd = now + validTime;
        }
        count += amount;
        if (count < needed) {
            return false;
        }
        count = 0;
        return true;
    }

    int getCount() {
        return count;
    }

    void reset() {
        count = 0;
    }
}
