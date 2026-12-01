package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * modernms local fix. Inventories were found holding two (or three) items in the same slot. The client shows one
 * item per slot, so the others went invisible and sorting left blank squares. Until what doubles them up is found,
 * this moves the extra items to free slots when the character enters the game, before its data goes to the client.
 * Nothing is removed; when the inventory has no free slot left the extra item stays where it is.
 */
public final class InventorySlotFix {
    private static final Logger log = LogManager.getLogger(InventorySlotFix.class);
    private static final InvType[] TYPES = {InvType.EQUIP, InvType.CONSUME, InvType.INSTALL, InvType.ETC,
            InvType.CASH, InvType.DEC};

    private InventorySlotFix() {
    }

    public static void beforeEnter(Char chr) {
        for (InvType type : TYPES) {
            try {
                fix(chr, chr.getInventoryByType(type));
            } catch (RuntimeException e) {
                log.error("Could not check the {} inventory of {} for doubled-up slots", type, chr.getName(), e);
            }
        }
    }

    private static void fix(Char chr, Inventory inv) {
        if (inv == null) {
            return;
        }
        List<Item> items = new ArrayList<>(inv.getItems());
        items.removeIf(i -> !i.isNotInBag() || i.getBagIndex() <= 0);
        // the oldest item keeps the slot
        items.sort(Comparator.comparingInt(Item::getBagIndex).thenComparingLong(Item::getId));
        Set<Integer> taken = new HashSet<>();
        List<Item> extras = new ArrayList<>();
        for (Item item : items) {
            if (!taken.add(item.getBagIndex())) {
                extras.add(item);
            }
        }
        int free = 1;
        for (Item item : extras) {
            while (taken.contains(free)) {
                free++;
            }
            if (free > inv.getSlots()) {
                log.warn("{}: item {} (id {}) shares {} slot {} and there is no free slot to move it to",
                        chr.getName(), item.getItemId(), item.getId(), inv.getType(), item.getBagIndex());
                continue;
            }
            log.warn("{}: item {} (id {}) shared {} slot {}, moved to slot {}",
                    chr.getName(), item.getItemId(), item.getId(), inv.getType(), item.getBagIndex(), free);
            item.setBagIndex(free);
            item.setForceSaveNextFlush(true);
            taken.add(free);
        }
        if (!extras.isEmpty()) {
            inv.sortItemsByIndex();
        }
    }
}
