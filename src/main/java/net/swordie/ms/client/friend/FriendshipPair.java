package net.swordie.ms.client.friend;

import net.swordie.ms.constants.ItemConstants;

/**
 * One Friendship or Couple Ring pair bought in the Cash Shop: the two characters and the database id (serial) of
 * each one's ring. A character can have any number of pairs. unlinkedBy is the character who unlinked the pair while
 * the other was offline; the other's ring is taken away at their next login.
 * Contributed by sn00py (from the Discord).
 */
public record FriendshipPair(long id, Kind kind, int worldId, int itemId,
                             int charA, String nameA, long ringA,
                             int charB, String nameB, long ringB,
                             int unlinkedBy) {

    public enum Kind {
        FRIENDSHIP(1),
        COUPLE(2);

        private final int value;

        Kind(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }

        public static Kind getByValue(int value) {
            for (Kind kind : values()) {
                if (kind.value == value) {
                    return kind;
                }
            }
            return null;
        }

        /** The kind of pair a ring is bought as, or null for a ring that isn't either. */
        public static Kind ofRing(int itemId) {
            if (ItemConstants.isFriendshipRing(itemId)) {
                return FRIENDSHIP;
            }
            return ItemConstants.isCoupleRing(itemId) ? COUPLE : null;
        }
    }

    /** One character's view of the pair: its own ring and its partner. */
    public record Side(int ownerId, long ownRing, int partnerId, String partnerName, long partnerRing) {
    }

    /** The side of the given character, or null when it isn't in this pair. */
    public Side side(int charId) {
        if (charId == charA) {
            return new Side(charA, ringA, charB, nameB, ringB);
        }
        if (charId == charB) {
            return new Side(charB, ringB, charA, nameA, ringA);
        }
        return null;
    }

    public boolean isLinked() {
        return unlinkedBy == 0;
    }

    public FriendshipPair unlinkedBy(int charId) {
        return new FriendshipPair(id, kind, worldId, itemId, charA, nameA, ringA, charB, nameB, ringB, charId);
    }
}
