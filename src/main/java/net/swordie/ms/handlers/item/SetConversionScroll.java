package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;

import java.util.ArrayList;
import java.util.Map;

/**
 * Set Conversion Scrolls (Item.wz info/forceReplace, from -> to): a ring or accessory of the old set becomes its
 * counterpart in the new one. v272 has one, 2539000 (Guardian Angel Ring 1113313 -> Dawn Guardian Angel Ring 1113316),
 * which Chief Slime gives for the quest 36019. The conversion keeps the potential lines and grade.
 */
public final class SetConversionScroll {

    /** scroll -> {from, to} */
    private static final Map<Integer, int[]> SCROLLS = Map.of(2539000, new int[]{1113313, 1113316});

    private SetConversionScroll() {
    }

    public static boolean isScroll(int itemId) {
        return SCROLLS.containsKey(itemId);
    }

    /** Uses the scroll on the first matching unequipped item; false when this isn't a conversion scroll. */
    public static boolean use(Char chr, Item scroll) {
        int[] pair = SCROLLS.get(scroll.getItemId());
        if (pair == null) {
            return false;
        }
        Item old = chr.getEquipInventory().getItemByItemID(pair[0]);
        if (!(old instanceof Equip oldEquip)) {
            chr.chatMessage("You need the %s in your Equip inventory (not worn) to use this scroll.",
                    StringData.getItemStringById(pair[0]));
            chr.dispose();
            return true;
        }
        Equip converted = ItemData.getEquipDeepCopy(pair[1], false);
        if (converted == null) {
            chr.dispose();
            return true;
        }
        if (oldEquip.getOptions() != null) {
            converted.setOptions(new ArrayList<>(oldEquip.getOptions()));
        }
        converted.setSpecialGrade(oldEquip.getSpecialGrade());
        chr.consumeItem(oldEquip);
        chr.addItemToInventory(converted);
        chr.consumeItem(scroll);
        chr.dispose();
        return true;
    }
}
