package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/** A room check works on copies: the player's items and the offered item stay as they are. */
public class RoomCheckCopyTest {
    private static final int POTION = 2000000;
    private static final int POTION_SLOT_MAX = 100;
    private static final int STAR = 2070000;
    private static final int STAR_SLOT_MAX = 800;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();

    @Before
    public void registerItems() {
        register(POTION, POTION_SLOT_MAX);
        register(STAR, STAR_SLOT_MAX);
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void restoreItems() {
        Item.setIdAssigner(null);
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getItems().remove(id);
            } else {
                ItemData.getItems().put(id, info);
            }
        });
    }

    private void register(int itemId, int slotMax) {
        saved.put(itemId, ItemData.getItems().get(itemId));
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(InvType.CONSUME);
        info.setSlotMax(slotMax);
        ItemData.addItemInfo(info);
    }

    private static Item item(int itemId, int slot, int quantity) {
        Item item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    private static Char newChar(int useSlots) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setConsumeInventory(new Inventory(InvType.CONSUME, useSlots));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void theCopyHasItsOwnItemsAtTheSameSlots() {
        Char chr = newChar(4);
        Item potions = item(POTION, 3, 40);
        potions.setId(77);
        chr.getConsumeInventory().addItem(potions);

        Item copied = chr.deepCopyForInvCheck(List.of(item(POTION, 0, 1))).getConsumeInventory().getItems().get(0);

        assertNotSame(potions, copied);
        assertEquals(3, copied.getBagIndex());
        assertEquals(77, copied.getId());
        assertEquals(potions.getBagItemIndex(), copied.getBagItemIndex());
    }

    @Test
    public void stackingIntoTheCopyLeavesTheRealStackAlone() {
        Char chr = newChar(4);
        Item potions = item(POTION, 1, 40);
        chr.getConsumeInventory().addItem(potions);

        Item more = item(POTION, 0, 30);
        chr.deepCopyForInvCheck(List.of(more)).restoreItemToInventory(more);

        assertEquals(40, potions.getQuantity());
        assertSame(chr.getConsumeInventory(), potions.getInventory());
        assertEquals(1, chr.getConsumeInventory().getItems().size());
    }

    @Test
    public void onlyTheTabsTheItemsGoIntoAreCopied() {
        Char chr = newChar(4);
        chr.getEtcInventory().addItem(new Item(4000000, 1, -1, FileTime.MAX_TIME(), InvType.ETC, false, Item.Type.ITEM));

        Char copy = chr.deepCopyForInvCheck(List.of(item(POTION, 0, 1)));

        assertEquals(4, copy.getConsumeInventory().getSlots());
        assertNotSame(chr.getEtcInventory(), copy.getEtcInventory());
        assertTrue(copy.getEtcInventory().getItems().isEmpty());
        assertTrue(copy.getEtcInventory().isFull());
        assertTrue(copy.getEquippedInventory().getItems().isEmpty());
    }

    @Test
    public void canHoldLeavesTheOfferedItemAlone() {
        Char chr = newChar(4);
        chr.getConsumeInventory().addItem(item(POTION, 1, 40));
        Item offered = item(STAR, 0, STAR_SLOT_MAX);

        assertTrue(chr.canHold(new ArrayList<>(List.of(offered))));

        assertEquals(0, offered.getBagIndex());
        assertEquals(0, offered.getId());
        assertNull(offered.getInventory());
        assertEquals(1, chr.getConsumeInventory().getItems().size());
    }

    @Test
    public void aRechargedStarSetAboveSlotMaxNeedsOneSlot() {
        Char chr = newChar(2);
        chr.getConsumeInventory().addItem(item(POTION, 1, 1));

        assertTrue(chr.canHold(STAR, STAR_SLOT_MAX + 2));
        assertTrue(chr.canHold(new ArrayList<>(List.of(item(STAR, 0, STAR_SLOT_MAX + 2)))));
    }

    @Test
    public void aRechargedStarSetStillNeedsAFreeSlot() {
        Char chr = newChar(1);
        chr.getConsumeInventory().addItem(item(POTION, 1, 1));

        assertFalse(chr.canHold(STAR, STAR_SLOT_MAX + 2));
    }

    @Test
    public void potionsAboveSlotMaxStillNeedAStackPerSlot() {
        Char chr = newChar(2);
        chr.getConsumeInventory().addItem(item(STAR, 1, 1));

        assertFalse(chr.canHold(POTION, POTION_SLOT_MAX + 2));
        assertTrue(chr.canHold(POTION, POTION_SLOT_MAX));
    }
}
