package net.swordie.ms.client.character.items;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ItemRentalPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Arthur's Equipment Rental against GMS (Event Rental Gear.txt, build 271: rentals at 20:24:19, 20:24:40, 20:24:46,
 * 20:24:54; gms-1115-v272-bowmaster 1355 Channel 1 15:09:22-15:10:14 for v272's window).
 */
public class ItemRentalTest {

    private static final int FACE = 1012902;
    private static final int FACE_RECORD = 68431;
    private static final long NOV_15_2026_2308_UTC = 1_794_784_080_000L;

    private final Map<Integer, Quest> quests = new HashMap<>();
    private final List<List<Item>> added = new ArrayList<>();
    private MockedStatic<InventoryModule> inventory;
    private MockedStatic<ItemData> items;

    @Before
    public void setUp() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.ofEpochMilli(NOV_15_2026_2308_UTC), ZoneOffset.UTC));
        inventory = mockStatic(InventoryModule.class);
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(true);
        inventory.when(() -> InventoryModule.addItems(any(), anyList(), anyBoolean())).thenAnswer(a -> {
            added.add(a.getArgument(1));
            return true;
        });
        items = mockStatic(ItemData.class);
        items.when(() -> ItemData.getItemDeepCopy(anyInt())).thenAnswer(a -> {
            Equip equip = new Equip();
            equip.setItemId(a.getArgument(0));
            return equip;
        });
    }

    @After
    public void tearDown() {
        inventory.close();
        items.close();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private Char character(long mesos, int maplePoints) {
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getScriptManager()).thenReturn(sm);
        when(chr.getMoney()).thenReturn(mesos);
        when(chr.getNX()).thenReturn(maplePoints);
        when(chr.getAccount()).thenReturn(mock(Account.class));
        when(qm.getQuestById(anyInt())).thenAnswer(a -> quests.get((int) a.getArgument(0)));
        when(qm.newExRecord(anyInt())).thenAnswer(a -> quests.computeIfAbsent(a.getArgument(0),
                id -> new Quest(id, QuestStatus.NotStarted)));
        doAnswer(a -> {
            Quest quest = quests.get((int) a.getArgument(0));
            ((Map<?, ?>) a.getArgument(1)).forEach((k, v) -> quest.setProperty(String.valueOf(k), String.valueOf(v)));
            return null;
        }).when(sm).setQuestEx(anyInt(), any());
        return chr;
    }

    /** 20:24:19.630: the short GMS answers each request with. */
    @Test
    public void theResult() {
        assertBytes("E401" + "0000", ItemRentalPacket.result());
    }

    /** The first rental of the week costs mesos (Heroic 200,000,000, Interactive 100,000,000), then 2,000 and 3,000 Maple Points. */
    @Test
    public void thePrices() {
        ItemRental.Rental face = ItemRental.rental(0);
        assertEquals(FACE, face.item());
        assertEquals(new ItemRental.Price(200_000_000L, 0), ItemRental.price(face, 3, true));
        assertEquals(new ItemRental.Price(100_000_000L, 0), ItemRental.price(face, 3, false));
        assertEquals(new ItemRental.Price(0, 2000), ItemRental.price(face, 2, true));
        assertEquals(new ItemRental.Price(0, 3000), ItemRental.price(face, 1, true));
        assertNull(ItemRental.price(face, 0, true));
        assertEquals(10, ItemRental.rentals().size());
    }

    /** GMS's first week of the event is week 0 (15:09:25.245, Sunday 11-15); the count goes back up every Thursday. */
    @Test
    public void theWeek() {
        assertEquals(0, ItemRental.week(LocalDateTime.of(2026, 11, 15, 23, 9)));
        assertEquals(0, ItemRental.week(LocalDateTime.of(2026, 11, 18, 23, 59)));
        assertEquals(1, ItemRental.week(LocalDateTime.of(2026, 11, 19, 0, 0)));
    }

    /** A rent gives the item for two days, takes the price, counts one rental and records the dates (20:24:19.662). */
    @Test
    public void aRentGivesTheItemForTwoDays() {
        Char chr = character(1_576_188_000L, 0);
        ItemRental.onRequest(chr, 0);

        assertEquals(1, added.size());
        Item face = added.get(0).get(0);
        assertEquals(FACE, face.getItemId());
        LocalDateTime end = LocalDateTime.of(2026, 11, 17, 23, 8);
        assertEquals(FileTime.fromClientDate(end).toLong(), face.getDateExpire().toLong());
        verify(chr).deductMoney(100_000_000L);
        Quest record = quests.get(FACE_RECORD);
        assertEquals("2", record.getProperty("Remain"));
        assertEquals("26/11/15/23/08", record.getProperty("RegisterDateTime"));
        assertEquals("26/11/17/23/08", record.getProperty("EndDateTime"));
        assertEquals(String.valueOf(FACE_RECORD), quests.get(ItemRental.INTRO_RECORD).getProperty("rent_type"));
    }

    /** While the item is still rented, or with too few mesos, nothing is given (the window's button says so). */
    @Test
    public void aRunningRentalOrAnEmptyPurseGivesNothing() {
        Char chr = character(1_576_188_000L, 0);
        ItemRental.onRequest(chr, 0);
        ItemRental.onRequest(chr, 0);
        assertEquals(1, added.size());
        assertTrue(ItemRental.running(quests.get(FACE_RECORD), ItemRental.clientNow()));

        Char poor = character(1_576_188L, 0);
        quests.clear();
        ItemRental.onRequest(poor, 1);
        assertEquals(1, added.size());
        verify(poor, never()).deductMoney(anyLong());
        assertFalse(ItemRental.running(quests.get(68432), ItemRental.clientNow()));
    }

    @Test
    public void aRentThatCannotBeGivenIsRefunded() {
        inventory.when(() -> InventoryModule.addItems(any(), anyList(), anyBoolean())).thenReturn(false);
        Char chr = character(1_576_188_000L, 0);
        ItemRental.onRequest(chr, 0);
        verify(chr).deductMoney(100_000_000L);
        verify(chr).addMoney(100_000_000L);
        assertEquals("3", quests.get(FACE_RECORD).getProperty("Remain"));
    }

    @Test
    public void anUnknownRowOnlyFreesTheWindow() {
        Char chr = character(0, 0);
        ItemRental.onRequest(chr, 99);
        verify(chr).write(any(OutPacket.class));
        assertTrue(added.isEmpty());
    }
}
