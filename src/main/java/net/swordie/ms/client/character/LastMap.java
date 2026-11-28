package net.swordie.ms.client.character;

/**
 * The last map a character left, for !back. Only a channel map counts: an instance's map id (a boss room, a quest
 * room) can't be warped back to, so leaving one keeps the map that led into it. Kept for the login only.
 */
public final class LastMap {

    private LastMap() {
    }

    /**
     * @param last         the last map so far (0 for none)
     * @param fromId       the map being left (0 for none, the login's first map)
     * @param fromChannel  whether that map is a channel map, not an instance
     * @param toId         the map being entered
     * @return the last map after this warp
     */
    public static int after(int last, int fromId, boolean fromChannel, int toId) {
        if (fromId <= 0 || fromId == toId || !fromChannel) {
            return last;
        }
        return fromId;
    }
}
