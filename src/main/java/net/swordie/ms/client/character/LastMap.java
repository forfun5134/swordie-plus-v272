package net.swordie.ms.client.character;

/** The last map a character left, for !back: only a channel map counts, an instance's map id can't be warped back to. */
public final class LastMap {

    private LastMap() {
    }

    public static int after(int last, int fromId, boolean fromChannel, int toId) {
        if (fromId <= 0 || fromId == toId || !fromChannel) {
            return last;
        }
        return fromId;
    }
}
