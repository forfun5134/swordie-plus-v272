package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;

import java.util.ArrayList;
import java.util.Map;

/**
 * Set Conversion Scrolls (Item.wz info/forceReplace, from -> to): a ring or accessory of the old set becomes its
 * counterpart in the new one. v272 has one, 2539000 (Guardian Angel Ring 1113313 -> Dawn Guardian Angel Ring 1113316),
 * which Chief Slime gives for the quest 36019. The client applies it like a scroll, dragged onto the item, and sends
 * USER_SET_CONVERSION_ITEM_USE_REQUEST. The conversion keeps the potential lines and grade and the item's slot.
 */
public final class SetConversionScroll {

    /** scroll -> {from, to} */
    private static final Map<Integer, int[]> SCROLLS = Map.of(2539000, new int[]{1113313, 1113316});

    private SetConversionScroll() {
    }

    public static boolean isScroll(int itemId) {
        return SCROLLS.containsKey(itemId);
    }

    /** Uses the scroll in the Use slot on the item in the Equip slot (negative: worn). */
    public static void use(Char chr, int scrollSlot, int scrollId, int equipSlot) {
        int[] pair = SCROLLS.get(scrollId);
        Item scroll = chr.getConsumeInventory().getItemBySlot(scrollSlot);
        if (pair == null || scroll == null || scroll.getItemId() != scrollId) {
            chr.dispose();
            return;
        }
        if (equipSlot < 0) {
            chr.chatMessage("Take the %s off before using the scroll on it.", StringData.getItemStringById(pair[0]));
            chr.dispose();
            return;
        }
        Item old = chr.getEquipInventory().getItemBySlot(equipSlot);
        if (!(old instanceof Equip oldEquip) || old.getItemId() != pair[0]) {
            chr.chatMessage("The scroll cannot be applied to that item.");
            chr.dispose();
            return;
        }
        Equip converted = ItemData.getEquipDeepCopy(pair[1], false);
        if (converted == null) {
            chr.dispose();
            return;
        }
        if (oldEquip.getOptions() != null) {
            converted.setOptions(new ArrayList<>(oldEquip.getOptions()));
        }
        converted.setSpecialGrade(oldEquip.getSpecialGrade());
        converted.setBagIndex(oldEquip.getBagIndex());
        chr.changeInventoryInOneUpdate(() -> {
            chr.consumeItem(oldEquip);
            chr.addItemToInventory(InvType.EQUIP, converted, true);
            chr.consumeItem(scroll);
        });
        chr.dispose();
    }
}
