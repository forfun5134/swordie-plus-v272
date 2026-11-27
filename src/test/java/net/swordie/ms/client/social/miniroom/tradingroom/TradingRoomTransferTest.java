package net.swordie.ms.client.social.miniroom.tradingroom;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.RoomLeaveType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * A trade to someone without room for every item used to pass the room check, fail halfway and leave the items with
 * both. A recharged throwing-star set above one stack's worth (Claw Mastery) still sits in one slot.
 */
public class TradingRoomTransferTest {

    private static final int STAR = 2070000;
    private static final int STAR_SLOT_MAX = 1000;
    private static final int OVER_CHARGED = 1200;
    private static final int ORE = 4000000;
    private static final int POTION = 2000000;

    private final Map<Integer, ItemInfo> saved = new HashMap<>();
    private int nextId = 1000001;

    @Before
    public void registerItems() {
        register(STAR, InvType.CONSUME, STAR_SLOT_MAX);
        register(ORE, InvType.ETC, 200);
        register(POTION, InvType.CONSUME, 100);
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

    private Char newChar(int consumeSlots) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(nextId++);
        chr.setEquippedInventory(new Inventory(InvType.EQUIPPED, 60));
        chr.setEquipInventory(new Inventory(InvType.EQUIP, 24));
        chr.setConsumeInventory(new Inventory(InvType.CONSUME, consumeSlots));
        chr.setEtcInventory(new Inventory(InvType.ETC, 24));
        chr.setInstallInventory(new Inventory(InvType.INSTALL, 24));
        chr.setCashInventory(new Inventory(InvType.CASH, 24));
        chr.setDecInventory(new Inventory(InvType.DEC, 24));
        chr.setQuestManager(new QuestManager(chr));
        markOnline(chr);
        return chr;
    }

    private static void markOnline(Char chr) {
        try {
            Field online = Char.class.getDeclaredField("online");
            online.setAccessible(true);
            online.setBoolean(chr, true);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Item item(int itemId, InvType invType, int quantity) {
        Item item = new Item(itemId, 1, -1, FileTime.MAX_TIME(), invType, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        return item;
    }

    /** A one-slot USE tab the potion fills. */
    private Char fullUseTab() {
        Char chr = newChar(1);
        chr.getConsumeInventory().addItem(item(POTION, InvType.CONSUME, 1));
        return chr;
    }

    private static TradingRoom room(Char initiator, Char recipient) {
        TradingRoom room = new TradingRoom();
        room.getChrs().put(0, initiator);
        room.getChrs().put(1, recipient);
        room.getTradeOffers().put(initiator, new TradeOffer());
        room.getTradeOffers().put(recipient, new TradeOffer());
        return room;
    }

    /** Both confirms, then a cancel if it didn't go through, as the trade window's handler does. */
    private static boolean confirmThenCancel(TradingRoom room, Char chr) {
        boolean traded;
        try {
            traded = room.completeTrade();
        } catch (IllegalStateException e) {
            traded = false;
        }
        if (!traded) {
            room.cancelMiniRoom(chr, RoomLeaveType.LeftRoom);
        }
        return traded;
    }

    private static int count(int itemId, Char... chrs) {
        int n = 0;
        for (Char chr : chrs) {
            for (InvType t : new InvType[]{InvType.CONSUME, InvType.ETC}) {
                for (Item i : chr.getInventoryByType(t).getItems()) {
                    if (i.getItemId() == itemId) {
                        n += i.getQuantity();
                    }
                }
            }
        }
        return n;
    }

    @Test
    public void aSlotShortTradeGivesNothingAndCopiesNothing() {
        Char giver = newChar(24);
        Char taker = fullUseTab();
        TradingRoom room = room(giver, taker);
        room.getTradeOffers().get(giver).addItemToOfferedItems(1, item(ORE, InvType.ETC, 10));
        room.getTradeOffers().get(giver).addItemToOfferedItems(2, item(STAR, InvType.CONSUME, OVER_CHARGED));

        assertFalse(confirmThenCancel(room, giver));

        assertEquals(10, count(ORE, giver, taker));
        assertEquals(OVER_CHARGED, count(STAR, giver, taker));
        assertEquals(0, count(ORE, taker));
    }

    @Test
    public void aSlotShortTradeMovesNoMesos() {
        Char seller = newChar(24);
        seller.getAvatarData().getCharacterStat().setMoney(0);
        Char shortPayer = fullUseTab();
        TradingRoom room = room(shortPayer, seller);
        room.getTradeOffers().get(shortPayer).addMoney(1_000_000);
        room.getTradeOffers().get(seller).addItemToOfferedItems(1, item(STAR, InvType.CONSUME, OVER_CHARGED));

        assertFalse(confirmThenCancel(room, shortPayer));

        assertEquals(1_000_000, shortPayer.getMoney() + seller.getMoney());
        assertEquals(OVER_CHARGED, count(STAR, shortPayer, seller));
    }

    @Test
    public void aTradeWithRoomMovesEverythingOnce() {
        Char giver = newChar(24);
        Char taker = newChar(2);
        TradingRoom room = room(giver, taker);
        room.getTradeOffers().get(giver).addItemToOfferedItems(1, item(ORE, InvType.ETC, 10));
        room.getTradeOffers().get(giver).addItemToOfferedItems(2, item(STAR, InvType.CONSUME, OVER_CHARGED));

        assertTrue(room.completeTrade());
        assertFalse(room.completeTrade());
        room.cancelMiniRoom(giver, RoomLeaveType.LeftRoom);

        assertEquals(10, count(ORE, taker));
        assertEquals(OVER_CHARGED, count(STAR, taker));
        assertEquals(0, count(ORE, giver) + count(STAR, giver));
    }

    @Test
    public void aRechargedSetGoesIntoTheOneFreeSlot() {
        Char giver = newChar(24);
        Char taker = newChar(2);
        taker.getConsumeInventory().addItem(item(POTION, InvType.CONSUME, 1));
        TradingRoom room = room(giver, taker);
        room.getTradeOffers().get(giver).addItemToOfferedItems(1, item(STAR, InvType.CONSUME, OVER_CHARGED));

        assertTrue(room.completeTrade());

        assertEquals(OVER_CHARGED, count(STAR, taker));
        assertEquals(2, taker.getConsumeInventory().getItems().size());
    }

    @Test
    public void theRoomCheckLeavesTheRealInventoryAlone() {
        Char taker = newChar(24);
        taker.getEtcInventory().addItem(item(ORE, InvType.ETC, 50));

        assertTrue(TradingRoom.canHold(taker, List.of(item(ORE, InvType.ETC, 100))));

        assertEquals(50, count(ORE, taker));
        assertEquals(1, taker.getEtcInventory().getItems().size());
    }
}
