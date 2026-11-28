package net.swordie.ms.handlers.social;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipAttribute;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/**
 * What a Duey parcel takes from the sender (audit F-60). Sending part of a throwing-star or bullet set left the
 * sender a set and gave the receiver another: both recharge to full, a copy of the set.
 */
public class ParcelSendTest {

    private static final int SWORD = 1302000;

    private static Item item(int itemId, int quantity) {
        Item item = new Item(itemId, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CONSUME, false,
                Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    @Test
    public void aStarSetIsSentWhole() {
        Assert.assertEquals(500, ParcelHandler.sendAmount(item(2070000, 500), 1));
        Assert.assertEquals(200, ParcelHandler.sendAmount(item(2330000, 200), 7)); // bullets
    }

    @Test
    public void otherItemsAreSentInTheQuantityAsked() {
        Assert.assertEquals(30, ParcelHandler.sendAmount(item(2000000, 100), 30));
    }

    /** Platinum Scissors allow one move: the receiver's copy can't be sent on again (as after a trade). */
    @Test
    public void aScissoredEquipArrivesUntradable() {
        EquipItemInfo template = new EquipItemInfo();
        template.setItemId(SWORD);
        template.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        EquipItemInfo previous = ItemData.getEquips().put(SWORD, template);
        Equip equip;
        try {
            equip = ItemData.getEquipDeepCopy(SWORD, false, (short) 0, ServerFeatures.forServer());
        } finally {
            if (previous == null) {
                ItemData.getEquips().remove(SWORD);
            } else {
                ItemData.getEquips().put(SWORD, previous);
            }
        }
        equip.addAttribute(EquipAttribute.Untradable);
        equip.addAttribute(EquipAttribute.UntradableAfterTransaction);

        Item sent = ParcelHandler.parcelCopy(equip, 1);

        Assert.assertTrue(sent instanceof Equip);
        Assert.assertFalse(((Equip) sent).hasAttribute(EquipAttribute.UntradableAfterTransaction));
        Assert.assertTrue(equip.hasAttribute(EquipAttribute.UntradableAfterTransaction));
    }
}
