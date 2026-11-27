package net.swordie.ms.client.character.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.ItemOperation;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Created on 03/05/2020.
 *
 * @author Asura
 */
public class BagItemModule {
    /**
     * 272: the slot of each opened Setup bag, "&lt;bag index&gt;=&lt;slot&gt;" (the key read as the bag index,
     * index 0 on GMS). GMS sends it when a Setup bag is first opened and when it moves, and keeps it in the
     * character data; Use bags have none. Quest.wz has no such quest.
     */
    public static final int SETUP_BAG_SLOT_RECORD = 7420;

    /** Records and sends where an opened Setup bag sits; any other item sends nothing. */
    public static void sendSetupBagSlot(Char chr, Item item) {
        if (item == null || !item.isBagItemOwner() || item.getInvType() != InvType.INSTALL) {
            return;
        }
        QuestManager quests = chr.getQuestManager();
        quests.getOrCreateExRecord(SETUP_BAG_SLOT_RECORD);
        Quest record = quests.putExKeys(SETUP_BAG_SLOT_RECORD, Map.of(item.getBagItemIndex(), item.getBagIndex()));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    public static List<Item> getItemsByBagItemIndex(Char chr, InvType invType, int bagItemIndex) {
        Item bagItemOwner = getBagItemOwnerByBagItemIndex(chr, invType, bagItemIndex);
        if (bagItemOwner == null) {
            return new ArrayList<>();
        }

        return chr.getInventoryByType(invType).getItems().stream().filter(i -> !i.isBagItemOwner() && i.getInvType() == invType && i.getBagItemIndex() == bagItemIndex).collect(Collectors.toList());
    }

    public static Item getBagItemOwnerByBagItemIndex(Char chr, InvType invType, int bagItemIndex) {
        var item = chr.getInventoryByType(invType).getItems().stream().filter(i -> i.isBagItemOwner() && i.getInvType() == invType && i.getBagItemIndex() == bagItemIndex).findFirst().orElse(null);
        if (item != null) {
            return item;
        }

        return null;
    }

    public static List<Item> getBagItemOwners(Char chr, InvType invType) {
        return chr.getInventoryByType(invType).getItems().stream().filter(Item::isBagItemOwner).collect(Collectors.toList());
    }

    public static int getFirstFreeSlotInBagItem(Char chr, InvType invType, int bagItemIndex) {
        int oldIndex = getBagItemIdentifierByBagItemIndex(bagItemIndex);
        for (Item item : getItemsByBagItemIndex(chr, invType, bagItemIndex).stream().sorted(Comparator.comparingInt(Item::getBagIndex)).collect(Collectors.toList())) {
            if (item.getBagIndex() - oldIndex > 1) {
                // there's a gap between 2 consecutive items
                break;
            }
            oldIndex = item.getBagIndex();
        }
        return oldIndex + 1;
    }

    /** The spec/type of the Soul Bags (0265xxxx); Item.wz gives it to the soul shards as info/bagType but not to the souls. */
    static final int SOUL_BAG_TYPE = 2;

    /** The kind of bag an item goes into: its info/bagType, and the souls (2591xxx, which have none) go into Soul Bags. */
    static int itemBagType(int itemId, int infoBagType) {
        return infoBagType > 0 ? infoBagType : ItemConstants.isSoul(itemId) ? SOUL_BAG_TYPE : 0;
    }

    /**
     * The opened bag a new item goes into, as on GMS: the first one (by slot) of the item's info/bagType with room.
     * Null when the item has no bag type (souls count as Soul Bag items) or no such bag has room.
     */
    public static Item bagFor(Char chr, InvType invType, int itemId) {
        ItemInfo ii = ItemData.getItemInfoByID(itemId);
        int bagType = ii == null ? 0 : itemBagType(itemId, ii.getBagType());
        if (bagType <= 0 || ItemConstants.isBagItem(itemId) || chr.getInventoryByType(invType) == null) {
            return null;
        }
        return getBagItemOwners(chr, invType).stream()
                .filter(bag -> {
                    ItemInfo bagInfo = ItemData.getItemInfoByID(bag.getItemId());
                    return bagInfo != null && bagInfo.getBagType() == bagType;
                })
                .filter(bag -> !isBagItemFull(chr, bag))
                .min(Comparator.comparingInt(Item::getBagIndex))
                .orElse(null);
    }

    public static boolean isBagItemFull(Char chr, Item bagItemOwner) {
        var size = getItemsByBagItemIndex(chr, bagItemOwner.getInvType(), bagItemOwner.getBagItemIndex()).size();
        return size >= slotCount(bagItemOwner);
    }

    /** The bag's slots (Item.wz spec/slotCount); 0 for an item without bag data. */
    static int slotCount(Item bagItemOwner) {
        ItemInfo ii = ItemData.getItemInfoByID(bagItemOwner.getItemId());
        return ii == null ? 0 : ii.getSpecStats().getOrDefault(SpecStat.slotCount, 0);
    }

    /**
     * The opened bag of this tab that holds the bag position (10000 + (bag index + 1) * 100 + slot), or null when
     * the position is no slot of any bag the character has.
     */
    public static Item bagAt(Char chr, InvType invType, int bagPos) {
        int bagItemIndex = getBagItemIndexByBagItemIdentifier(bagPos);
        int slot = bagPos - getBagItemIdentifierByBagItemIndex(bagItemIndex);
        if (bagItemIndex < 0 || slot < 1 || invType == null || chr.getInventoryByType(invType) == null) {
            return null;
        }
        Item bag = getBagItemOwnerByBagItemIndex(chr, invType, bagItemIndex);
        return bag == null || slot > slotCount(bag) ? null : bag;
    }

    public static int getBagItemIndexByBagItemIdentifier(int bagItemId) {
        return ((bagItemId % 10000) / 100) - 1;
    }

    public static int getBagItemIdentifierByBagItemIndex(int bagItemIndex) {
        return 10000 + ((bagItemIndex + 1) * 100);
    }

    /**
     * Sorts one opened bag by item id into its first slots (gaps close), as the tab sort does for the tab. The 272 client
     * names the bag by its bag index (Item.getBagItemIndex, the index the bag data was sent under), not by 10000+ slot.
     * Each change is a BagToBag move; a slot taken by another item swaps, as the client applies it.
     */
    public static List<ItemOperation> sortBag(Char chr, InvType invType, int bagItemIndex) {
        return packBag(chr, invType, bagItemIndex, Comparator.comparingInt(Item::getItemId).thenComparingInt(Item::getBagIndex));
    }

    /**
     * Consolidates one opened bag, as the tab's Gather does: partial stacks of the same item merge up to the item's
     * slot max (position-locked items stay out), then the items close up into the first slots, keeping their order.
     */
    public static List<ItemOperation> gatherBag(Char chr, InvType invType, int bagItemIndex) {
        List<ItemOperation> ops = mergeBagStacks(chr, invType, bagItemIndex);
        ops.addAll(packBag(chr, invType, bagItemIndex, Comparator.comparingInt(Item::getBagIndex)));
        return ops;
    }

    /**
     * Merges partial stacks of the same item (same expiry) in one bag, filling the earlier stacks first, as
     * Char.mergeStacks does for a tab. Each stack that changed is one UpdateBagQuantity (op 8: byte op, byte tab,
     * short bag slot, int quantity), each stack that emptied one BagRemove (op 9: byte op, byte tab, short bag slot).
     */
    private static List<ItemOperation> mergeBagStacks(Char chr, InvType invType, int bagItemIndex) {
        List<ItemOperation> ops = new ArrayList<>();
        if (!invType.isStackable() || getBagItemOwnerByBagItemIndex(chr, invType, bagItemIndex) == null) {
            return ops;
        }
        List<Item> items = getItemsByBagItemIndex(chr, invType, bagItemIndex).stream()
                .filter(i -> !i.isPositionLocked() && invType.isStackable(i.getItemId()))
                .sorted(Comparator.comparingInt(Item::getBagIndex))
                .collect(Collectors.toList());
        Map<String, Item> open = new HashMap<>();
        Set<Item> changed = new LinkedHashSet<>();
        List<Item> emptied = new ArrayList<>();
        for (Item item : items) {
            ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
            int slotMax = ii == null || ii.getSlotMax() <= 0 ? 1 : ii.getSlotMax();
            String key = item.getItemId() + ":" + (item.getDateExpire() == null ? "" : item.getDateExpire().toLong());
            Item target = open.get(key);
            if (target != null && target.getQuantity() < slotMax) {
                int move = Math.min(slotMax - target.getQuantity(), item.getQuantity());
                target.addQuantity(move);
                changed.add(target);
                if (move >= item.getQuantity()) {
                    emptied.add(item);
                } else {
                    item.setQuantity(item.getQuantity() - move);
                    changed.add(item);
                }
                if (target.getQuantity() >= slotMax) {
                    open.remove(key);
                }
                if (!emptied.contains(item)) {
                    open.put(key, item);
                }
            } else if (item.getQuantity() < slotMax) {
                open.put(key, item);
            }
        }
        for (Item item : changed) {
            if (!emptied.contains(item)) {
                ops.add(new ItemOperation(InventoryOperation.UpdateBagQuantity, item, (short) item.getBagIndex(), (short) -1));
            }
        }
        for (Item item : emptied) {
            short slot = (short) item.getBagIndex();
            chr.consumeItemFull(item, true, false);
            ops.add(new ItemOperation(InventoryOperation.BagRemove, item, slot, (short) 0));
        }
        return ops;
    }

    private static List<ItemOperation> packBag(Char chr, InvType invType, int bagItemIndex, Comparator<Item> order) {
        List<ItemOperation> ops = new ArrayList<>();
        if (getBagItemOwnerByBagItemIndex(chr, invType, bagItemIndex) == null) {
            return ops;
        }
        int base = getBagItemIdentifierByBagItemIndex(bagItemIndex);
        List<Item> items = getItemsByBagItemIndex(chr, invType, bagItemIndex).stream().sorted(order).collect(Collectors.toList());
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            int target = base + 1 + i;
            int from = item.getBagIndex();
            if (from == target) {
                continue;
            }
            Item occupant = chr.getInventoryByType(invType).getItemBySlot(target);
            if (occupant != null) {
                occupant.setBagIndex(from);
            }
            item.setBagIndex(target);
            ItemOperation op = new ItemOperation();
            op.type = InventoryOperation.BagToBag;
            op.item = item;
            op.pos = (short) from;
            op.newPos = (short) target;
            ops.add(op);
        }
        return ops;
    }
}
