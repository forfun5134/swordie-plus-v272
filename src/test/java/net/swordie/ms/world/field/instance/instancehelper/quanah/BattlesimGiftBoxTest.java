package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.AutoSave;
import net.swordie.orm.dao.FirstEnterRewardDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/**
 * A run's item that doesn't fit goes to the gift box as the same item: an equip written to the gift box and read back
 * (as a later login reads it) keeps its rolled stats, stars and potential, and claiming it moves that same item row
 * into the inventory in the transaction that removes the gift. A gift another claim took gives nothing, a failed claim
 * leaves the gift where it was, a refused or expired gift takes its item row with it, and a gift box that can't be
 * written leaves the item in the run's inventory with no gift made.
 */
public class BattlesimGiftBoxTest {

    private static final int SWORD = 1302000;
    private static final int EQUIP_INVENTORY_ROW = 5501;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private MockedStatic<AutoSave> autoSave;
    private Char chr;
    private Inventory equips;

    @Before
    public void setUp() {
        db.keepTables("items", "first_enter_rewards");
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        autoSave = mockStatic(AutoSave.class);
        chr = spy(MockUtil.createPlayer(97401, 97400, "SimGift", 200));
        equips = chr.getInventoryByType(InvType.EQUIP);
        equips.setId(EQUIP_INVENTORY_ROW);
        doReturn(false).when(chr).canHold(any(Item.class));
        doNothing().when(chr).write(any(OutPacket.class));
        doNothing().when(chr).checkFirstEnterReward();
        doNothing().when(chr).chatMessage(any(ChatType.class), any(String.class));
        doAnswer(call -> {
            Item item = call.getArgument(0);
            item.setBagIndex(equips.getFirstOpenSlot());
            equips.addItem(item);
            return null;
        }).when(chr).addItemToInventory(any(Item.class));
    }

    @After
    public void tearDown() {
        autoSave.close();
    }

    private static FirstEnterRewardDao dao() {
        return (FirstEnterRewardDao) SworDaoFactory.getByClass(FirstEnterReward.class);
    }

    private static Equip rolledSword() {
        Equip equip = new Equip();
        equip.setItemId(SWORD);
        equip.setInvType(InvType.EQUIP);
        equip.setType(Item.Type.EQUIP);
        equip.setQuantity(1);
        equip.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        equip.setiStr((short) 37);
        equip.setiPad((short) 21);
        equip.setChuc((short) 12, false);
        equip.setfSTR(18);
        equip.setOption(0, 40041, false);
        equip.setOption(1, 40001, false);
        equip.setOption(0, 32001, true);
        return equip;
    }

    /** The sword went to the gift box: one gift row pointing at one loose item row. */
    private FirstEnterReward giftedSword() {
        Equip sword = rolledSword();
        assertTrue(BattlesimInstanceHelper.extract(chr, new ArrayList<>(List.of(sword))).isEmpty());
        assertEquals(1, chr.getFirstEnterRewards().size());
        FirstEnterReward gift = chr.getFirstEnterRewards().iterator().next();
        assertSame(sword, gift.getItem());
        assertEquals(1, db.rows("first_enter_rewards").size());
        assertEquals(1, db.rows("items").size());
        return gift;
    }

    /** What a later login reads: the account's gifts, each with its item read back from its row. */
    private FirstEnterReward relog() {
        Set<FirstEnterReward> loaded = dao().getFirstEnterRewardsByAccount(chr, chr.getAccount());
        chr.getFirstEnterRewards().clear();
        chr.getFirstEnterRewards().addAll(loaded);
        assertEquals(1, loaded.size());
        return loaded.iterator().next();
    }

    private Map<String, Object> itemRow() {
        assertEquals(1, db.rows("items").size());
        return db.rows("items").get(0);
    }

    private static void assertRolledSword(Item item, long id) {
        assertTrue(item instanceof Equip);
        Equip equip = (Equip) item;
        assertEquals(id, equip.getId());
        assertEquals(SWORD, equip.getItemId());
        assertEquals(37, equip.getiStr());
        assertEquals(21, equip.getiPad());
        assertEquals(12, equip.getChuc());
        assertEquals(18, equip.getfSTR());
        assertEquals(40041, equip.getOptionBase(0));
        assertEquals(40001, equip.getOptionBase(1));
        assertEquals(32001, equip.getOptionBonus(0));
        assertEquals(id, equip.getCashItemSerialNumber());
    }

    @Test
    public void anEquipReadBackFromTheGiftBoxKeepsItsRollAndTheClaimMovesThatRowIntoTheInventory() {
        FirstEnterReward written = giftedSword();
        long itemRowId = written.getItem().getId();
        assertTrue(itemRowId != 0);
        verify(chr).checkFirstEnterReward();
        assertNull("written loose: no inventory", itemRow().get("inventoryid"));
        assertEquals(itemRowId, ((Number) db.rows("first_enter_rewards").get(0).get("storeditemid")).longValue());

        FirstEnterReward gift = relog();
        Item reloaded = gift.getItem();
        assertNotNull(reloaded);
        assertNotSame("read from the row, not the object in memory", written.getItem(), reloaded);
        assertRolledSword(reloaded, itemRowId);

        doReturn(true).when(chr).canHold(same(reloaded));
        assertNull(FirstEnterReward.claim(chr, gift.getId()));

        verify(chr).addItemToInventory(same(reloaded));
        assertSame(reloaded, equips.getItemBySN(itemRowId));
        assertTrue(chr.getFirstEnterRewards().isEmpty());
        assertTrue("the gift row went", db.rows("first_enter_rewards").isEmpty());
        assertEquals("the same row joined the inventory in that transaction", EQUIP_INVENTORY_ROW,
                ((Number) itemRow().get("inventoryid")).intValue());
        assertEquals(reloaded.getBagIndex(), ((Number) itemRow().get("bagindex")).intValue());
        assertEquals(itemRowId, ((Number) itemRow().get("id")).longValue());
        assertRolledSword(reloaded, itemRowId);
        autoSave.verify(() -> AutoSave.saveNow(chr));
    }

    @Test
    public void aGiftAnotherClaimTookFirstGivesNothing() {
        FirstEnterReward gift = giftedSword();
        doReturn(true).when(chr).canHold(same(gift.getItem()));
        assertTrue("the other claim removed the row", dao().take(gift));

        assertEquals("That gift is no longer in your gift box.", FirstEnterReward.claim(chr, gift.getId()));

        verify(chr, never()).addItemToInventory(any(Item.class));
        assertTrue(chr.getFirstEnterRewards().isEmpty());
        assertNull("this claim didn't move the item row", itemRow().get("inventoryid"));
        assertTrue(equips.getItems().isEmpty());
    }

    @Test
    public void aClaimThatCannotMoveTheItemLeavesTheGiftWhereItWas() {
        FirstEnterReward gift = giftedSword();
        doReturn(true).when(chr).canHold(same(gift.getItem()));
        db.failOn("UPDATE items SET inventoryid");

        assertEquals("The gift box can't be opened right now. Try again later.",
                FirstEnterReward.claim(chr, gift.getId()));

        assertTrue(db.events.contains("rollback"));
        assertEquals("the gift row's removal was rolled back", 1, db.rows("first_enter_rewards").size());
        assertNull(itemRow().get("inventoryid"));
        assertTrue(chr.getFirstEnterRewards().contains(gift));
        verify(chr, never()).addItemToInventory(any(Item.class));
        assertEquals("it can be claimed again", gift.getId(), relog().getId());
    }

    @Test
    public void aClaimWhoseItemRowLeftTheGiftBoxLeavesTheGiftWhereItWas() {
        FirstEnterReward gift = giftedSword();
        doReturn(true).when(chr).canHold(same(gift.getItem()));
        itemRow().put("inventoryid", 77);

        assertEquals("The gift box can't be opened right now. Try again later.",
                FirstEnterReward.claim(chr, gift.getId()));

        assertEquals(1, db.rows("first_enter_rewards").size());
        assertEquals(77, ((Number) itemRow().get("inventoryid")).intValue());
        verify(chr, never()).addItemToInventory(any(Item.class));
    }

    @Test
    public void aRefusedGiftTakesItsItemRowWithIt() {
        FirstEnterReward gift = giftedSword();

        FirstEnterReward.claimFromWindow(chr, (int) gift.getId(), true);

        assertTrue(chr.getFirstEnterRewards().isEmpty());
        assertTrue(db.rows("first_enter_rewards").isEmpty());
        assertTrue(db.rows("items").isEmpty());
    }

    @Test
    public void anExpiredGiftTakesItsItemRowWithIt() {
        FirstEnterReward gift = relogAfterGifting();
        gift.setExpireTime(FileTime.fromEpochMillis(System.currentTimeMillis() - 60_000L));

        assertEquals("That gift has expired.", FirstEnterReward.claim(chr, gift.getId()));

        assertTrue(chr.getFirstEnterRewards().isEmpty());
        assertTrue(db.rows("first_enter_rewards").isEmpty());
        assertTrue(db.rows("items").isEmpty());
        verify(chr, never()).addItemToInventory(any(Item.class));
    }

    private FirstEnterReward relogAfterGifting() {
        giftedSword();
        return relog();
    }

    @Test
    public void removingAGiftAnotherClaimTookLeavesThatClaimsItem() {
        FirstEnterReward gift = giftedSword();
        assertTrue(dao().take(gift));

        chr.removeFirstEnterReward(gift);

        assertTrue(db.rows("first_enter_rewards").isEmpty());
        assertEquals("the item row belongs to the claim that took the gift", gift.getItem().getId(),
                ((Number) itemRow().get("id")).longValue());
    }

    @Test
    public void aGiftBoxWriteThatFailsMakesNoGiftAndLeavesTheItemInTheRun() {
        db.failOn("INSERT INTO first_enter_rewards");
        Equip sword = rolledSword();

        List<Item> kept = BattlesimInstanceHelper.extract(chr, new ArrayList<>(List.of(sword)));

        assertEquals(1, kept.size());
        assertSame(sword, kept.get(0));
        assertTrue(chr.getFirstEnterRewards().isEmpty());
        assertTrue("nothing outlives the rollback: " + db.events, db.saved.isEmpty());
        assertTrue(db.rows("items").isEmpty());
        assertTrue(db.rows("first_enter_rewards").isEmpty());
        assertTrue(db.events.contains("rollback"));
        assertTrue("a later write inserts the item again", sword.isInit());
        verify(chr, never()).checkFirstEnterReward();
        verify(chr, never()).addItemToInventory(any(Item.class));
        verify(chr).chatMessage(ChatType.SystemNotice, BattlesimInstanceHelper.EXTRACT_FAILED);
        assertEquals(37, sword.getiStr());
        assertEquals(12, sword.getChuc());
    }

    @Test
    public void anItemThatFitsGoesToTheInventoryAndMakesNoGift() {
        Equip sword = rolledSword();
        doReturn(true).when(chr).canHold(same(sword));

        List<Item> kept = BattlesimInstanceHelper.extract(chr, new ArrayList<>(List.of(sword)));

        assertTrue(kept.isEmpty());
        verify(chr).addItemToInventory(same(sword));
        assertTrue(chr.getFirstEnterRewards().isEmpty());
        assertTrue(db.rows("items").isEmpty());
        assertFalse(db.events.contains("insert batch"));
    }
}
