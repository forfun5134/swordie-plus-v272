package net.swordie.ms.client.friend;

import net.swordie.ms.client.character.Char;

import java.util.List;

/**
 * What the \@friendship window (scripts/npc/friendship.py) shows and does: the character's linked rings, and unlinking
 * one of them.
 * Contributed by sn00py (from the Discord).
 */
public final class FriendshipManagement {

    private FriendshipManagement() {
    }

    private static List<FriendshipPair> linked(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return List.of();
        }
        return FriendshipRingService.pairsOf(chr).stream().filter(FriendshipPair::isLinked).toList();
    }

    /** The ids of the character's linked pairs, in the order the window lists them. */
    public static long[] pairIds(Char chr) {
        return linked(chr).stream().mapToLong(FriendshipPair::id).toArray();
    }

    private static FriendshipPair linkedPair(Char chr, long pairId) {
        FriendshipPair pair = FriendshipRingService.pairById(chr, pairId);
        return pair != null && pair.isLinked() ? pair : null;
    }

    private static String names(Char chr, FriendshipPair pair) {
        return "#b" + chr.getName() + "#k + #r" + pair.side(chr.getId()).partnerName() + "#k";
    }

    public static String label(Char chr, long pairId) {
        FriendshipPair pair = linkedPair(chr, pairId);
        return pair == null ? "No longer linked" : names(chr, pair) + "  #i" + pair.itemId() + "#";
    }

    /** The pair's details, or null when it's no longer linked. */
    public static String details(Char chr, long pairId) {
        FriendshipPair pair = linkedPair(chr, pairId);
        if (pair == null) {
            return null;
        }
        return "#e" + names(chr, pair) + "#n\r\n\r\n"
                + "#i" + pair.itemId() + "#  #b#z" + pair.itemId() + "##k\r\n"
                + FriendshipRingService.kindName(pair) + " Ring";
    }

    /** Unlinks the pair and takes both rings, after the player confirmed it. */
    public static String unlink(Char chr, long pairId) {
        FriendshipPair pair = linkedPair(chr, pairId);
        if (pair == null) {
            return "That ring is no longer linked.";
        }
        FriendshipPair.Side side = pair.side(chr.getId());
        Char partner = chr.getWorld() == null ? null : chr.getWorld().getCharByID(side.partnerId());
        if (!FriendshipRingService.unlink(chr, pair, partner)) {
            return "The rings couldn't be unlinked right now. Nothing was changed.";
        }
        return "Your " + FriendshipRingService.kindName(pair) + " Ring with " + side.partnerName()
                + " was unlinked and both rings were removed.";
    }
}
