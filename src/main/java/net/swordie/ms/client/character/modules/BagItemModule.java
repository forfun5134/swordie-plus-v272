package net.swordie.ms.client.character.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Created on 03/05/2020.
 *
 * @author Asura
 */
public class BagItemModule {
    /**
     * 272: the slot of each opened Setup bag, "&lt;bag index&gt;=&lt;slot&gt;" (the key read as the bag index from the one bag
     * GMS showed, index 0). GMS sends it when a Setup bag is first opened and when it moves, and keeps it in the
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
        ItemInfo ii = ItemData.getItemInfoByID(bagItemOwner.getItemId());
        if (ii == null) {
            return true;
        }
        var size = getItemsByBagItemIndex(chr, bagItemOwner.getInvType(), bagItemOwner.getBagItemIndex()).size();
        var capSize = ii.getSpecStats().getOrDefault(SpecStat.slotCount, 0);
        return size >= capSize;
    }

    public static int getBagItemIndexByBagItemIdentifier(int bagItemId) {
        return ((bagItemId % 10000) / 100) - 1;
    }

    public static int getBagItemIdentifierByBagItemIndex(int bagItemIndex) {
        return 10000 + ((bagItemIndex + 1) * 100);
    }
}
