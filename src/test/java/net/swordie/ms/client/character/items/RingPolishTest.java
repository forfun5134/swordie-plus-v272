package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.item.ItemUpgradeHandler;
import net.swordie.ms.util.FileTime;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class RingPolishTest {
    private static final int LIFE = 2539001;
    private static final int LIFE_UNTRADABLE = 2539002;
    private static final int CONTINUOUS_RING = 1113329;
    private static final int SLOT = 3;
    private static final RingPolish.Row THREE_LIFE =
            new RingPolish.Row(LIFE, 3, 30, 1_500_000_000L, 150, CONTINUOUS_RING, 4, 5);

    private Char chr;
    private Equip ring;
    private final List<OutPacket> written = new ArrayList<>();

    @Before
    public void setUp() {
        chr = mock(Char.class);
        Inventory equips = mock(Inventory.class);
        when(chr.getEquipInventory()).thenReturn(equips);
        ring = spy(new Equip());
        ring.setItemId(CONTINUOUS_RING);
        ring.setInvType(InvType.EQUIP);
        ring.setLevel((short) 4);
        ring.addAttribute(EquipAttribute.Untradable);
        doNothing().when(ring).updateToChar(any());
        doReturn(false).when(ring).isAccountSharable();
        when(equips.getItemBySlot(SLOT)).thenReturn(ring);
        when(chr.hasItemCount(LIFE, 3)).thenReturn(true);
        when(chr.getMoney()).thenReturn(2_000_000_000L);
        doAnswer(i -> written.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
    }

    private int polish(RingPolish.Row row, boolean roll) {
        return RingPolish.polish(chr, SLOT, row, RingPolish.table(), rate -> {
            assertEquals(row.rate(), rate);
            return roll;
        });
    }

    @Test
    public void theRowsAreGmsLoginTable() {
        List<RingPolish.Row> gms = RingPolish.gmsTable();
        List<RingPolish.Row> rows = RingPolish.table();
        assertEquals(90, gms.size());
        assertEquals(gms, rows.subList(0, 90));
        assertEquals(new RingPolish.Row(LIFE, 1, 10, 500_000_000L, 50, 1113098, 4, 5), rows.getFirst());
        assertEquals(true, rows.contains(THREE_LIFE));
        assertEquals(true, rows.contains(new RingPolish.Row(2539003, 20, 100, 20_000_000_000L, 2000, CONTINUOUS_RING, 5, 6)));
        assertEquals(false, gms.stream().anyMatch(r -> r.stone() == LIFE_UNTRADABLE || r.stone() == 2539004));
        // 20 Life rows and 40 Faith rows are mirrored; the Inspector's stone is untradable already
        assertEquals(150, rows.size());
        assertEquals(20, rows.stream().filter(r -> r.stone() == LIFE_UNTRADABLE).count());
        assertEquals(40, rows.stream().filter(r -> r.stone() == 2539004).count());
        assertEquals(true, rows.contains(new RingPolish.Row(LIFE_UNTRADABLE, 3, 30, 1_500_000_000L, 150,
                CONTINUOUS_RING, 4, 5)));
        assertEquals(true, rows.contains(new RingPolish.Row(2539004, 20, 100, 20_000_000_000L, 2000,
                CONTINUOUS_RING, 5, 6)));
    }

    @Test
    public void theCountFieldMatchesTheRowsSent() {
        int rows = RingPolish.table().size();
        byte[] data = RingPolish.tablePacket(RingPolish.table()).getData();
        InPacket in = new InPacket(Arrays.copyOfRange(data, 2, data.length));
        assertEquals(15, in.decodeInt());
        assertEquals(1, in.decodeInt());
        assertEquals(rows, in.decodeInt());
        assertEquals(rows * 36, in.getUnreadAmount());
    }

    @Test
    public void anUntradableStonePolishesLikeTheTradableOne() {
        RingPolish.Row row = new RingPolish.Row(LIFE_UNTRADABLE, 3, 30, 1_500_000_000L, 150, CONTINUOUS_RING, 4, 5);
        when(chr.hasItemCount(LIFE_UNTRADABLE, 3)).thenReturn(true);
        assertEquals(RingPolish.SUCCESS, polish(row, true));
        verify(chr).consumeItem(LIFE_UNTRADABLE, 3);
        verify(chr).deductMoney(1_500_000_000L, ProgressionLog.Sink.OTHER);
        assertEquals(5, ring.getItemLevel());
    }

    @Test
    public void theRequestReadsTheSlotThenTheRow() {
        OutPacket sent = new OutPacket((short) 0);
        sent.encodeInt(-12);
        THREE_LIFE.encode(sent);
        byte[] data = sent.getData();
        InPacket in = new InPacket(Arrays.copyOfRange(data, 2, data.length));
        assertEquals(-12, in.decodeInt());
        assertEquals(THREE_LIFE, ItemUpgradeHandler.decodePolishRow(in));
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void aSuccessTakesTheCostAndRaisesTheRing() {
        assertEquals(RingPolish.SUCCESS, polish(THREE_LIFE, true));
        verify(chr).consumeItem(LIFE, 3);
        verify(chr).deductMoney(1_500_000_000L, ProgressionLog.Sink.OTHER);
        assertEquals(5, ring.getItemLevel());
        verify(ring).updateToChar(chr);
        assertEquals(1, written.size());
        assertBytes("140B" + "00000000", written.getFirst());
    }

    @Test
    public void aWornRingGetsItsSkillsAtTheNewLevel() {
        Inventory worn = mock(Inventory.class);
        when(chr.getEquippedInventory()).thenReturn(worn);
        when(worn.getItemBySlot(-12)).thenReturn(ring);
        ring.setInvType(InvType.EQUIPPED);
        assertEquals(RingPolish.SUCCESS, RingPolish.polish(chr, -12, THREE_LIFE, RingPolish.table(), rate -> true));
        assertEquals(5, ring.getItemLevel());
        verify(chr).addItemSkills(ring);
    }

    @Test
    public void aFailureTakesTheCostAndKeepsTheRing() {
        assertEquals(RingPolish.FAILED, polish(THREE_LIFE, false));
        verify(chr).consumeItem(LIFE, 3);
        verify(chr).deductMoney(1_500_000_000L, ProgressionLog.Sink.OTHER);
        assertEquals(4, ring.getItemLevel());
        verify(ring, never()).updateToChar(any());
        verify(chr, never()).addItemSkills(any());
        assertBytes("140B" + "01000000", written.getFirst());
    }

    private void assertRefused(int code, RingPolish.Row row) {
        assertEquals(code, polish(row, true));
        verify(chr, never()).consumeItem(anyInt(), anyInt());
        verify(chr, never()).deductMoney(anyLong(), any());
        assertEquals(4, ring.getItemLevel());
        assertEquals(1, written.size());
        assertEquals(code, new InPacket(Arrays.copyOfRange(written.getFirst().getData(), 2, 6)).decodeInt());
    }

    @Test
    public void noStonesIsRefused() {
        when(chr.hasItemCount(LIFE, 3)).thenReturn(false);
        assertRefused(RingPolish.ERR_STONES, THREE_LIFE);
    }

    @Test
    public void tooFewMesosIsRefused() {
        when(chr.getMoney()).thenReturn(1_499_999_999L);
        assertRefused(RingPolish.ERR_MESOS, THREE_LIFE);
    }

    @Test
    public void aRingOfAnotherLevelIsRefused() {
        ring.setLevel((short) 5);
        assertEquals(RingPolish.ERR_LEVEL, polish(THREE_LIFE, true));
        verify(chr, never()).consumeItem(anyInt(), anyInt());
        assertEquals(5, ring.getItemLevel());
    }

    @Test
    public void aRowNotInTheTableIsRefused() {
        assertRefused(RingPolish.ERR_NOT_ELIGIBLE, new RingPolish.Row(LIFE, 3, 100, 1, 150, CONTINUOUS_RING, 4, 5));
        written.clear();
        assertRefused(RingPolish.ERR_NOT_ELIGIBLE, new RingPolish.Row(LIFE_UNTRADABLE, 3, 99, 1_500_000_000L, 150,
                CONTINUOUS_RING, 4, 5));
    }

    @Test
    public void aTradableOrTimedRingIsRefused() {
        ring.removeAttribute(EquipAttribute.Untradable);
        assertRefused(RingPolish.ERR_UNTRADABLE_ONLY, THREE_LIFE);
        ring.setDateExpire(FileTime.currentTime());
        written.clear();
        assertRefused(RingPolish.ERR_UNTRADABLE_ONLY, THREE_LIFE); // a timed ring only for being tradable
    }

    private static final String GMS_1111_EQUIP_SLOT_22_UNWORN_CONTINUOUS_RING_LV3 = "F1FC1000" + "00"
            + "008005BB46E61702" + "FFFFFFFF" + "00" + "CF000000" + "0400".repeat(6)
            + "10001400" + "03" + "FF" + "00110000";

    @Test
    public void anUnwornRingThatBindsOnEquipPolishes() {
        InPacket gms = new InPacket(HexFormat.of().parseHex(GMS_1111_EQUIP_SLOT_22_UNWORN_CONTINUOUS_RING_LV3));
        assertEquals(CONTINUOUS_RING, gms.decodeInt());
        gms.decodeArr(1 + 8 + 4 + 1);
        int stats = gms.decodeInt();
        gms.decodeArr(2 * Integer.bitCount(stats));
        int other = gms.decodeInt();
        assertEquals(0, other & (1 << 2));
        assertEquals(3, gms.decodeByte());

        ring.removeAttribute(EquipAttribute.Untradable);
        ring.setEquipTradeBlock(true);
        assertEquals(true, ring.isTradable());
        assertEquals(RingPolish.SUCCESS, polish(THREE_LIFE, true));
        verify(chr).consumeItem(LIFE, 3);
        assertEquals(5, ring.getItemLevel());
        assertBytes("140B" + "00000000", written.getFirst());
    }

    /** The 272 client has no popup for a timed ring (1425ba550: 7 is "break the seal"), so a timed ring polishes. */
    @Test
    public void aTimedRingPolishes() {
        ring.setDateExpire(FileTime.currentTime());
        assertEquals(RingPolish.SUCCESS, polish(THREE_LIFE, true));
    }
}
