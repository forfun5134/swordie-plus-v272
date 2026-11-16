package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.List;

/** The Item Burning Plus window's packets (GMS v272). */
public final class ItemBurningPlusPacket {

    /** The int GMS writes before every key (gms-1115-v272-bowmaster 15:08:27.016, all 22 sends). */
    private static final int MISSION_GEAR_SET = 1;

    private ItemBurningPlusPacket() {
    }

    /** The gear a stage gives (key mission<n>), or its cooldown hat (mission<n>_cooldownCap), shown in the window. */
    public static OutPacket missionGear(String key, List<? extends Item> items) {
        OutPacket out = new OutPacket(OutHeader.ITEM_BURNING_PLUS_MISSION_GEAR);
        out.encodeInt(MISSION_GEAR_SET);
        out.encodeString(key);
        out.encodeInt(items.size());
        for (Item item : items) {
            item.encode(out);
        }
        return out;
    }
}
