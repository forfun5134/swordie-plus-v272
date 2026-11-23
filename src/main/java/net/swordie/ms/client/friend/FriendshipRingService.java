package net.swordie.ms.client.friend;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CoupleRecord;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Friendship and Couple Rings bought as a pair in the Cash Shop. Every pair is kept in memory, so the login lists and
 * the ring effect other players see don't need the database. A ring shows its effect only while its owner still has
 * it (equipped for others to see; anywhere in the equipment inventories for the login list).
 * Contributed by sn00py (from the Discord).
 */
public final class FriendshipRingService {

    private static final Logger log = LogManager.getLogger(FriendshipRingService.class);
    /** The client's name field in the login lists. */
    private static final int NAME_LENGTH = 13;

    /** The pairs and each one under both its characters (offline partners included), swapped together. */
    private record Pairs(List<FriendshipPair> all, Map<Integer, List<FriendshipPair>> byChar) {
        static final Pairs NONE = new Pairs(List.of(), Map.of());

        static Pairs of(List<FriendshipPair> all) {
            return new Pairs(List.copyOf(all), index(all));
        }
    }

    private static volatile Pairs pairs = Pairs.NONE;

    private FriendshipRingService() {
    }

    public static synchronized void initialize() {
        try {
            pairs = Pairs.of(FriendshipPairStore.loadAll());
            log.info("Loaded {} linked ring pairs.", pairs.all().size());
        } catch (SQLException e) {
            pairs = Pairs.NONE;
            log.error("Could not load the linked rings; none are shown until a restart.", e);
        }
    }

    /** A deleted character's pairs go with its row (the table's foreign keys); its partners keep plain rings. */
    public static synchronized void characterDeleted(int charId) {
        if (pairs.byChar().containsKey(charId)) {
            pairs = Pairs.of(pairs.all().stream().filter(p -> p.side(charId) == null).toList());
        }
    }

    static Map<Integer, List<FriendshipPair>> index(List<FriendshipPair> pairs) {
        Map<Integer, List<FriendshipPair>> index = new HashMap<>();
        for (FriendshipPair pair : pairs) {
            index.computeIfAbsent(pair.charA(), id -> new ArrayList<>()).add(pair);
            index.computeIfAbsent(pair.charB(), id -> new ArrayList<>()).add(pair);
        }
        index.replaceAll((id, list) -> List.copyOf(list));
        return Map.copyOf(index);
    }

    private static synchronized void replace(FriendshipPair old, FriendshipPair now) {
        List<FriendshipPair> next = new ArrayList<>(pairs.all());
        if (old != null) {
            next.removeIf(p -> p.id() == old.id());
        }
        if (now != null) {
            next.add(now);
        }
        pairs = Pairs.of(next);
    }

    /** Every pair the character is in on its world, linked or not. */
    static List<FriendshipPair> pairsOf(Char chr) {
        return pairs.byChar().getOrDefault(chr.getId(), List.of()).stream()
                .filter(p -> p.worldId() == chr.getAccount().getWorldId())
                .toList();
    }

    static FriendshipPair pairById(Char chr, long pairId) {
        return pairsOf(chr).stream().filter(p -> p.id() == pairId).findFirst().orElse(null);
    }

    private static List<FriendshipPair> shown(Char chr, FriendshipPair.Kind kind, boolean equippedOnly) {
        if (chr.getAccount() == null) {
            return List.of();
        }
        return pairsOf(chr).stream()
                .filter(p -> p.kind() == kind && p.isLinked() && owns(chr, p, equippedOnly))
                .toList();
    }

    private static boolean owns(Char chr, FriendshipPair pair, boolean equippedOnly) {
        long ring = pair.side(chr.getId()).ownRing();
        return holds(chr.getEquippedInventory(), ring)
                || !equippedOnly && (holds(chr.getEquipInventory(), ring) || holds(chr.getDecInventory(), ring));
    }

    private static boolean holds(Inventory inventory, long ring) {
        return inventory != null && inventory.getItems().stream().anyMatch(item -> item.getId() == ring);
    }

    /** The Friendship Ring effect others see: the first linked ring the character wears. */
    public static FriendshipRingRecord remoteRecord(Char chr) {
        List<FriendshipPair> worn = shown(chr, FriendshipPair.Kind.FRIENDSHIP, true);
        if (worn.isEmpty()) {
            return null;
        }
        FriendshipPair pair = worn.get(0);
        FriendshipPair.Side side = pair.side(chr.getId());
        FriendshipRingRecord record = new FriendshipRingRecord();
        record.setFriendshipItemSN(side.ownRing());
        record.setFriendshipPairItemSN(side.partnerRing());
        record.setItemID(pair.itemId());
        return record;
    }

    /** The Couple Ring effect others see, from the first linked Couple Ring the character wears. */
    public static CoupleRecord remoteCoupleRecord(Char chr) {
        List<FriendshipPair> worn = shown(chr, FriendshipPair.Kind.COUPLE, true);
        if (worn.isEmpty()) {
            return null;
        }
        FriendshipPair pair = worn.get(0);
        FriendshipPair.Side side = pair.side(chr.getId());
        CoupleRecord record = new CoupleRecord();
        record.setPairCharacterId(side.partnerId());
        record.setPairCharacterName(side.partnerName());
        record.setSn(side.ownRing());
        record.setPairSn(side.partnerRing());
        record.setItemID(pair.itemId());
        return record;
    }

    /** The login's Friendship Ring list. */
    public static void encodeLoginList(Char chr, OutPacket outPacket) {
        encodeList(shown(chr, FriendshipPair.Kind.FRIENDSHIP, false), chr.getId(), true, outPacket);
    }

    /** The login's Couple Ring list. */
    public static void encodeCoupleLoginList(Char chr, OutPacket outPacket) {
        encodeList(shown(chr, FriendshipPair.Kind.COUPLE, false), chr.getId(), false, outPacket);
    }

    /**
     * A short count, then for each pair the partner's id and name, both serials, and the ring for the friendship list
     * (37 bytes; 33 for the couple list).
     */
    static void encodeList(List<FriendshipPair> pairs, int charId, boolean withRing, OutPacket outPacket) {
        outPacket.encodeShort(pairs.size());
        for (FriendshipPair pair : pairs) {
            encodeSide(pair.side(charId), outPacket);
            if (withRing) {
                outPacket.encodeInt(pair.itemId());
            }
        }
    }

    private static void encodeSide(FriendshipPair.Side side, OutPacket outPacket) {
        outPacket.encodeInt(side.partnerId());
        outPacket.encodeString(side.partnerName(), NAME_LENGTH);
        outPacket.encodeLong(side.ownRing());
        outPacket.encodeLong(side.partnerRing());
    }

    /**
     * Links the two rings of a Cash Shop purchase.
     *
     * @return false when the pair couldn't be saved (the rings are then plain rings)
     */
    public static boolean link(Char buyer, CashItemInfo buyerRing, Char partner, CashItemInfo partnerRing) {
        FriendshipPair.Kind kind = FriendshipPair.Kind.ofRing(buyerRing.getItem().getItemId());
        int worldId = buyer.getAccount().getWorldId();
        int itemId = buyerRing.getItem().getItemId();
        long ringA = buyerRing.getCashItemSN();
        long ringB = partnerRing.getCashItemSN();
        try {
            long id = FriendshipPairStore.insert(kind, worldId, itemId, buyer.getId(), ringA, partner.getId(), ringB);
            replace(null, new FriendshipPair(id, kind, worldId, itemId, buyer.getId(), buyer.getName(), ringA,
                    partner.getId(), partner.getName(), ringB, 0));
            return true;
        } catch (SQLException e) {
            log.error("Could not link the {} rings of {} and {}.", kind, buyer.getName(), partner.getName(), e);
            return false;
        }
    }

    /**
     * Unlinks a pair and takes both rings away (no refund). The partner's ring goes now when they're in a field, or
     * at their next login.
     */
    static boolean unlink(Char chr, FriendshipPair pair, Char partner) {
        boolean partnerHere = partner != null && partner.getField() != null && !partner.isInCashShop()
                && !partner.isChangingChannel();
        try {
            if (partnerHere) {
                FriendshipPairStore.delete(pair.id());
                replace(pair, null);
            } else {
                FriendshipPairStore.markUnlinked(pair.id(), chr.getId());
                replace(pair, pair.unlinkedBy(chr.getId()));
            }
        } catch (SQLException e) {
            log.error("Could not unlink ring pair {}.", pair.id(), e);
            return false;
        }
        takeRing(chr, pair.side(chr.getId()).ownRing());
        if (partnerHere) {
            takeRing(partner, pair.side(partner.getId()).ownRing());
            partner.chatMessage(ChatType.Notice2, "%s unlinked your %s Ring.", chr.getName(), kindName(pair));
        }
        return true;
    }

    /** At a login or channel change: takes the rings of the pairs the partner unlinked while this character was away. */
    public static void onEnter(Char chr) {
        if (chr.getAccount() == null) {
            return;
        }
        for (FriendshipPair pair : pairsOf(chr)) {
            if (pair.isLinked() || pair.unlinkedBy() == chr.getId()) {
                continue;
            }
            try {
                FriendshipPairStore.delete(pair.id());
            } catch (SQLException e) {
                log.error("Could not finish unlinking ring pair {}.", pair.id(), e);
                continue;
            }
            replace(pair, null);
            takeRing(chr, pair.side(chr.getId()).ownRing());
            chr.chatMessage(ChatType.Notice2, "%s unlinked your %s Ring.", pair.side(chr.getId()).partnerName(),
                    kindName(pair));
        }
    }

    static String kindName(FriendshipPair pair) {
        return pair.kind() == FriendshipPair.Kind.COUPLE ? "Couple" : "Friendship";
    }

    /** Takes a ring from wherever the character keeps it: worn, in the equipment inventories, or the locker. */
    private static void takeRing(Char chr, long ring) {
        for (Inventory inventory : List.of(chr.getEquippedInventory(), chr.getEquipInventory(),
                chr.getDecInventory())) {
            Item item = inventory == null ? null : inventory.getItems().stream()
                    .filter(i -> i.getId() == ring).findFirst().orElse(null);
            if (item != null) {
                chr.consumeItemFull(item);
                chr.broadcastRemoteAvatarModified();
                return;
            }
        }
        Account account = chr.getAccount();
        Trunk trunk = account == null ? null : account.getTrunk();
        CashItemInfo inLocker = trunk == null ? null : trunk.getLockerItemBySn(ring);
        if (inLocker != null) {
            trunk.deleteCashItem(inLocker);
        }
    }
}
