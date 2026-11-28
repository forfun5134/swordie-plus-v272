package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.List;

/** The Item Burning Plus windows' stage cache packets (GMS v272). */
public final class ItemBurningPlusPacket {

    private ItemBurningPlusPacket() {
    }

    /**
     * The gear a stage gives (key mission<n>), or its cooldown hat (mission<n>_cooldownCap), for a window's cache.
     *
     * @param listener the key the window's manager registered: 0 for window 1740, 1 for window 1798
     */
    public static OutPacket stage(int listener, String key, List<? extends Item> items) {
        OutPacket out = new OutPacket(OutHeader.ITEM_BURNING_PLUS_MISSION_GEAR);
        out.encodeInt(listener);
        out.encodeString(key);
        out.encodeInt(items.size());
        for (Item item : items) {
            item.encode(out);
        }
        return out;
    }

    /** Closes a window and empties its stage cache. */
    public static OutPacket reset(int listener) {
        OutPacket out = new OutPacket(OutHeader.ITEM_BURNING_PLUS_RESET);
        out.encodeInt(listener);
        return out;
    }
}
