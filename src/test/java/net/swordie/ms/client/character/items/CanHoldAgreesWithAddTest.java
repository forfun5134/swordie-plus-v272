package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * canHold (asked before a pickup) and addItemToInventory (which refuses a full tab by throwing) must answer the same,
 * or a drop canHold let through throws in the middle of a kill.
 */
public class CanHoldAgreesWithAddTest {
    private static final int POTION = 2000000;
    private static final int CRYSTAL = 4001886; // slotMax 1
    private static final int SLOT_MAX = 100;
    private static final int SWORD = 1403004;
    private static final int SHOES = 1072114;
    private static final int HERB_BAG = 4330000;
    private static final int HERB = 4022000;
    private static final int OTHER_HERB = 4022001;
    private static final int HERB_BAG_TYPE = 1;
    private static final long RIVAL_WAIT_MS = 300; // the rival blocks this long when the pickup holds the tab

    private final Map<Integer, ItemInfo> saved = new HashMap<>();
    private final AtomicLong ids = new AtomicLong(1);

    @Before
    public void registerItems() {
        register(POTION, InvType.CONSUME, SLOT_MAX);
        register(CRYSTAL, InvType.ETC, 1);
        register(HERB_BAG, InvType.ETC, 1);
        ItemData.getItemInfoByID(HERB_BAG).setBagType(HERB_BAG_TYPE);
        ItemData.getItemInfoByID(HERB_BAG).putSpecStat(SpecStat.slotCount, 1);
        for (int herb : new int[]{HERB, OTHER_HERB}) {
            register(herb, InvType.ETC, SLOT_MAX);
            ItemData.getItemInfoByID(herb).setBagType(HERB_BAG_TYPE);
        }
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

    private void register(int itemId, InvType invType, int slotMax) {
        saved.put(itemId, ItemData.getItems().get(itemId));
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(invType);
        info.setSlotMax(slotMax);
        ItemData.addItemInfo(info);
    }

    private Item item(int itemId, InvType invType, int slot, int quantity, FileTime expire) {
        Item item = new Item(itemId, slot, -1, expire, invType, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        item.setId(ids.getAndIncrement());
        return item;
    }

    private Item potion(int slot, int quantity) {
        return item(POTION, InvType.CONSUME, slot, quantity, FileTime.MAX_TIME());
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    /** Both answers for one item, and when they say yes the add really works. */
    private static void assertAgree(Char chr, Item item, boolean fits) {
        assertEquals("canHold", fits, chr.canHold(item));
        try {
            chr.addItemToInventory(item);
            assertTrue("the add worked where canHold said no", fits);
        } catch (IllegalStateException e) {
            assertFalse("canHold said yes but the add threw", fits);
        }
    }

    /** More than slotMax takes a slot per stack: one free slot doesn't hold 150 potions (canHold said it did). */
    @Test
    public void moreThanSlotMaxNeedsASlotPerStack() {
        Char chr = newChar();
        Inventory use = new Inventory(InvType.CONSUME, 3);
        chr.setConsumeInventory(use);
        use.addItem(potion(1, SLOT_MAX));
        use.addItem(potion(2, SLOT_MAX));
        assertAgree(chr, potion(0, 150), false);
        assertEquals(2, use.getItems().size());
    }

    @Test
    public void moreThanSlotMaxFitsWithASlotPerStack() {
        Char chr = newChar();
        Inventory use = new Inventory(InvType.CONSUME, 3);
        chr.setConsumeInventory(use);
        use.addItem(potion(1, SLOT_MAX));
        assertAgree(chr, potion(0, 150), true);
        assertEquals(3, use.getItems().size());
    }

    /** slotMax 1: two of them take two slots. */
    @Test
    public void slotMaxOneTakesASlotEach() {
        Char chr = newChar();
        Inventory etc = new Inventory(InvType.ETC, 2);
        chr.setEtcInventory(etc);
        etc.addItem(item(CRYSTAL, InvType.ETC, 1, 1, FileTime.MAX_TIME()));
        assertAgree(chr, item(CRYSTAL, InvType.ETC, 0, 2, FileTime.MAX_TIME()), false);
        assertEquals(1, etc.getItems().size());
    }

    /** On a full tab only a stack of the same expiry takes more: one of another expiry stays apart. */
    @Test
    public void fullTabStackOfAnotherExpiryHasNoRoom() {
        Char chr = newChar();
        Inventory use = new Inventory(InvType.CONSUME, 2);
        chr.setConsumeInventory(use);
        use.addItem(potion(1, SLOT_MAX));
        Item partial = potion(2, 10);
        use.addItem(partial);
        FileTime soon = FileTime.fromLong(FileTime.MAX_TIME().toLong() - 1);
        assertAgree(chr, item(POTION, InvType.CONSUME, 0, 5, soon), false);
        assertEquals(2, use.getItems().size());

        assertAgree(chr, potion(0, 5), true);
        assertEquals(15, partial.getQuantity());
    }

    /** A drop whose pickup throws stays on the ground and the next drop of the kill is still looted. */
    @Test
    public void autoLootFailureLeavesTheDropAndGoesOn() {
        Char chr = spy(newChar());
        Field field = mock(Field.class);
        chr.setField(field);
        doReturn(new HashSet<Integer>()).when(chr).getIgnoredItems();
        Drop broken = drop(field, 1);
        Drop fine = drop(field, 2);
        doThrow(new IllegalStateException("Cannot add item to a full inventory.")).when(chr).addDrop(broken, false);
        doReturn(true).when(chr).addDrop(fine, false);

        try {
            chr.autoLootDrops(List.of(broken, fine));
        } catch (RuntimeException e) {
            fail("the failure escaped the kill: " + e);
        }

        verify(broken).releaseClaim();
        verify(field, never()).removeDrop(eq(1), anyInt(), anyBoolean(), anyInt());
        verify(field).removeDrop(eq(2), anyInt(), anyBoolean(), anyInt());
    }

    /**
     * Burn ticks of several mobs run on their own timer threads, so two kills can auto-loot into the same character at
     * once. Here another add takes the last free Equip slot after the pickup's room check: the drop must stay on the
     * ground (addDrop false) instead of the add throwing.
     */
    @Test
    public void autoLootLosingTheLastSlotToAnotherThreadLeavesTheDrop() throws Exception {
        Char chr = newChar();
        Inventory equips = new Inventory(InvType.EQUIP, 2);
        chr.setEquipInventory(equips);
        equips.addItem(equip(SHOES, 1));
        Equip other = equip(SHOES, 0);
        Equip sword = spy(equip(SWORD, 0));
        AtomicBoolean raced = new AtomicBoolean();
        doAnswer(inv -> {
            if (raced.compareAndSet(false, true)) {
                Thread rival = new Thread(() -> {
                    try {
                        chr.addItemToInventory(other);
                    } catch (IllegalStateException e) {
                        // the pickup got the slot first
                    }
                });
                rival.start();
                rival.join(RIVAL_WAIT_MS);
            }
            return inv.callRealMethod();
        }).when(sword).hasAttribute(any());
        Drop drop = mock(Drop.class);
        when(drop.getItem()).thenReturn(sword);
        when(drop.getOwnerID()).thenReturn(chr.getId());

        boolean added;
        try {
            added = chr.addDrop(drop, false);
        } catch (IllegalStateException e) {
            fail("the pickup passed the room check, then the add threw: " + e.getMessage());
            return;
        }

        assertTrue("the rival add never ran", raced.get());
        assertEquals(added, equips.getItems().contains(sword));
        assertTrue(equips.getItemsNotInBag().size() <= equips.getSlots());
    }

    private Equip equip(int itemId, int slot) {
        Equip equip = new Equip();
        equip.setItemId(itemId);
        equip.setBagIndex(slot);
        equip.setInvType(InvType.EQUIP);
        equip.setType(Item.Type.EQUIP);
        equip.setQuantity(1);
        equip.setDateExpire(FileTime.MAX_TIME());
        equip.setOptions(new ArrayList<>(List.of(0, 0, 0, 0, 0, 0, 0)));
        equip.setId(ids.getAndIncrement());
        return equip;
    }

    /**
     * A herb picked up with the Etc tab full goes into the opened herb bag with room, by hand and by pet alike (as
     * placeItem does); with the bag full too the pickup is refused and nothing moves.
     */
    @Test
    public void pickupWithAFullTabGoesIntoAnOpenedBag() {
        Char chr = newChar();
        Inventory etc = new Inventory(InvType.ETC, 2);
        chr.setEtcInventory(etc);
        Item bag = item(HERB_BAG, InvType.ETC, 1, 1, FileTime.MAX_TIME());
        bag.setBagItemIndex(0);
        etc.addItem(bag);
        etc.addItem(item(CRYSTAL, InvType.ETC, 2, 1, FileTime.MAX_TIME()));
        assertTrue(etc.isFull());

        Item herb = item(HERB, InvType.ETC, 0, 1, FileTime.MAX_TIME());
        assertTrue("the herb stayed on the ground although the bag has room", chr.addDrop(pickup(herb), true));
        assertTrue(etc.getItems().contains(herb));
        assertTrue(herb.isInBag());
        assertEquals(0, herb.getBagItemIndex());

        Item other = item(OTHER_HERB, InvType.ETC, 0, 1, FileTime.MAX_TIME());
        assertFalse(chr.addDrop(pickup(other), false));
        assertFalse(etc.getItems().contains(other));
        assertEquals(3, etc.getItems().size());
    }

    private static Drop pickup(Item item) {
        Drop drop = mock(Drop.class);
        when(drop.getItem()).thenReturn(item);
        when(drop.getOwnerID()).thenReturn(1000001);
        return drop;
    }

    private static Drop drop(Field field, int objectId) {
        Drop drop = mock(Drop.class);
        when(drop.getObjectId()).thenReturn(objectId);
        when(drop.getOwnerID()).thenReturn(1000001);
        when(drop.canBePickedUpBy(any())).thenReturn(true);
        when(drop.canSpawn(any())).thenReturn(true);
        when(drop.canBePickedUpByPet()).thenReturn(true);
        when(drop.isMoney()).thenReturn(true);
        when(drop.tryClaim()).thenReturn(true);
        when(field.getLifeByObjectID(objectId)).thenReturn(drop);
        return drop;
    }
}
