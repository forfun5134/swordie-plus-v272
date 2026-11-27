package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.Mockito.mock;

/** Adding to a tab: a full tab refuses out loud, an item headed into a bag still gets in, and no two adds share a slot. */
public class InventoryAddTest {
    private static final int POTION = 2000000;
    private static final int ORE = 4010000;
    private static final int ORE_BAG = 4330000;
    private static final int ORE_BAG_TYPE = 3;
    private static final int BAG_SLOTS = 24;
    private static final int FIRST_BAG_SLOT = 10101;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();
    private final AtomicLong ids = new AtomicLong(1);

    @Before
    public void registerItems() {
        register(POTION, InvType.CONSUME, 0);
        register(ORE, InvType.ETC, ORE_BAG_TYPE);
        register(ORE_BAG, InvType.ETC, ORE_BAG_TYPE).putSpecStat(SpecStat.slotCount, BAG_SLOTS);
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

    private ItemInfo register(int itemId, InvType invType, int bagType) {
        saved.put(itemId, ItemData.getItems().get(itemId));
        ItemInfo info = new ItemInfo();
        info.setItemId(itemId);
        info.setInvType(invType);
        info.setSlotMax(100);
        info.setBagType(bagType);
        ItemData.addItemInfo(info);
        return info;
    }

    private Item item(int itemId, InvType invType, int slot, int quantity) {
        Item item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), invType, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        item.setId(ids.getAndIncrement());
        return item;
    }

    private Inventory fullTab(InvType invType, int slots) {
        Inventory inv = new Inventory(invType, slots);
        for (int slot = 1; slot <= slots; slot++) {
            inv.addItem(item(POTION, invType, slot, 1));
        }
        return inv;
    }

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void fullTabRefusesTheAddInsteadOfDroppingIt() {
        Inventory inv = fullTab(InvType.CONSUME, 4);
        Item extra = item(POTION, InvType.CONSUME, 0, 1);
        try {
            inv.addItem(extra);
            fail("an add to a full tab must not look like it worked");
        } catch (IllegalStateException expected) {
            assertFalse(inv.getItems().contains(extra));
        }
        assertNull(extra.getInventory());
        assertEquals(4, inv.getItems().size());
    }

    @Test
    public void itemHeadedIntoABagGetsInOnAFullTab() {
        Inventory inv = fullTab(InvType.ETC, 4);
        Item ore = item(ORE, InvType.ETC, FIRST_BAG_SLOT, 1);
        inv.addItem(ore);
        assertTrue(inv.getItems().contains(ore));
        assertEquals(FIRST_BAG_SLOT, ore.getBagIndex());
    }

    @Test
    public void firstOpenSlotAddCountsTheTabEvenWithAnOldBagSlot() {
        Inventory inv = fullTab(InvType.ETC, 4);
        Item ore = item(ORE, InvType.ETC, FIRST_BAG_SLOT, 1);
        try {
            inv.addItemToFirstOpenSlot(ore);
            fail("the item would have taken a slot the tab doesn't have");
        } catch (IllegalStateException expected) {
            assertFalse(inv.getItems().contains(ore));
        }
    }

    /** A new ore goes into the opened ore bag while the Etc tab is full, and is really there afterwards. */
    @Test
    public void newItemGoesIntoAnOpenedBagWhenTheTabIsFull() {
        Char chr = newChar();
        Inventory etc = new Inventory(InvType.ETC, 2);
        chr.setEtcInventory(etc);
        Item bag = item(ORE_BAG, InvType.ETC, 1, 1);
        bag.setBagItemIndex(0);
        etc.addItem(bag);
        etc.addItem(item(POTION, InvType.ETC, 2, 1));
        assertTrue(etc.isFull());

        Item ore = item(ORE, InvType.ETC, 0, 5);
        chr.addItemToInventory(ore);

        assertTrue(etc.getItems().contains(ore));
        assertEquals(FIRST_BAG_SLOT, ore.getBagIndex());
        assertEquals(0, ore.getBagItemIndex());
    }

    /** A full tab with a partial stack still holds more of that item: the check must answer, not throw. */
    @Test
    public void canHoldOnAFullTabCountsStacking() {
        Char chr = newChar();
        Inventory use = new Inventory(InvType.CONSUME, 2);
        chr.setConsumeInventory(use);
        use.addItem(item(POTION, InvType.CONSUME, 1, 100));
        use.addItem(item(POTION, InvType.CONSUME, 2, 10));
        assertTrue(chr.canHold(new ArrayList<>(List.of(item(POTION, InvType.CONSUME, 0, 5),
                item(POTION, InvType.CONSUME, 0, 5)))));
    }

    /** Boss loot added from another thread while the player picks up: every item gets its own slot. */
    @Test
    public void concurrentAddsNeverShareASlot() throws Exception {
        int threads = 8;
        int perThread = 16;
        for (int round = 0; round < 40; round++) {
            Inventory inv = new Inventory(InvType.CONSUME, threads * perThread);
            CyclicBarrier start = new CyclicBarrier(threads);
            AtomicReference<Throwable> failure = new AtomicReference<>();
            List<Thread> workers = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                List<Item> mine = new ArrayList<>();
                for (int i = 0; i < perThread; i++) {
                    mine.add(item(POTION, InvType.CONSUME, 0, 1));
                }
                Thread worker = new Thread(() -> {
                    try {
                        start.await();
                        mine.forEach(inv::addItem);
                    } catch (Throwable e) {
                        failure.compareAndSet(null, e);
                    }
                });
                workers.add(worker);
                worker.start();
            }
            for (Thread worker : workers) {
                worker.join();
            }
            assertNull("round " + round, failure.get());
            Set<Integer> slots = new HashSet<>();
            for (Item item : inv.getItems()) {
                assertTrue("round " + round + ": slot " + item.getBagIndex() + " given twice", slots.add(item.getBagIndex()));
            }
            assertEquals("round " + round, threads * perThread, slots.size());
        }
    }
}
