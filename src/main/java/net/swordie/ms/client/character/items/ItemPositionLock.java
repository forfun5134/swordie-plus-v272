package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InvType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Inventory window's lock button (In USER_ITEM_POSITION_LOCK_REQUEST): a locked item stays in its slot when the tab
 * is sorted or gathered. The lock is kept on the item.
 */
public final class ItemPositionLock {

    private static final Logger log = LogManager.getLogger();

    private ItemPositionLock() {
    }

    /**
     * Locks or unlocks the item in that slot. The client reads the pin from the item itself (272 0x144880920: the lock
     * byte it sends is the opposite of the item's pin bit), so the item goes back in its slot first, then the answer.
     * Empty when the slot holds nothing.
     */
    public static List<OutPacket> request(Char chr, int invTypeVal, int slot, boolean lock) {
        InvType invType = InvType.getInvTypeByVal(invTypeVal);
        Inventory inv = invType == null || invType == InvType.EQUIPPED ? null : chr.getInventoryByType(invType);
        Item item = inv == null ? null : inv.getItemBySlot(slot);
        if (item == null || slot <= 0 || item.isInBag()) {
            log.warn("[ItemLock] {} ({}) asked to {} slot {} of tab {}, which holds no lockable item", chr.getName(),
                    chr.getId(), lock ? "lock" : "unlock", slot, invTypeVal);
            return List.of();
        }
        item.setPositionLocked(lock);
        return List.of(WvsContext.inventoryRefresh((short) item.getBagIndex(), item),
                WvsContext.itemPositionLockResult(invType, item.getBagIndex(), lock));
    }

    /** The first free slots of a tab for sorted items, in order, leaving out the slots locked items hold. */
    public static List<Integer> sortSlots(List<Item> tabItems, int count) {
        Set<Integer> held = new HashSet<>();
        for (Item item : tabItems) {
            if (item.isPositionLocked()) {
                held.add(item.getBagIndex());
            }
        }
        List<Integer> slots = new ArrayList<>(count);
        for (int slot = 1; slots.size() < count; slot++) {
            if (!held.contains(slot)) {
                slots.add(slot);
            }
        }
        return slots;
    }
}
