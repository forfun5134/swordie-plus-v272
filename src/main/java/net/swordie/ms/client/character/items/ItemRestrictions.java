package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.events.ItemBurningEquipment;

/**
 * What an item operation may not do to Item Burning Plus equipment: the event's issued pieces belong to the event
 * until they expire. Any other item, a copy of a piece included, is left to the handler's own rules.
 */
public final class ItemRestrictions {

    public enum Operation {
        TRADE("traded"),
        STORE("put in storage"),
        SELL("sold"),
        ENHANCE("enhanced"),
        FLAME("flamed"),
        EXCEPTIONAL("given Exceptional Enhancement"),
        TRANSFER("used for Equipment Transfer"),
        DECOMPOSE("disassembled"),
        EXTEND("extended"),
        SET_EFFECT("changed in appearance or soul");

        private final String verb;

        Operation(String verb) {
            this.verb = verb;
        }
    }

    private ItemRestrictions() {
    }

    /** @return why the operation is refused on the item, or null */
    public static String refusal(Item item, Operation op) {
        if (!(item instanceof Equip) || !ItemBurningEquipment.isBound(item)) {
            return null;
        }
        return "Item Burning equipment can't be " + op.verb + ".";
    }

    public static boolean refuses(Item item, Operation op) {
        return refusal(item, op) != null;
    }

    /**
     * Tells the player why, when the operation is refused.
     *
     * @return whether it is refused
     */
    public static boolean refuse(Char chr, Item item, Operation op) {
        String why = refusal(item, op);
        if (why == null) {
            return false;
        }
        if (chr != null) {
            chr.chatMessage(why);
            chr.dispose();
        }
        return true;
    }
}
