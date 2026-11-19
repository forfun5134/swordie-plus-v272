package net.swordie.ms.handlers.item;

import net.swordie.ms.client.*;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.*;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.nio.*;
import java.util.*;
import static org.junit.Assert.*;

/**
 * 272 trace tab restore with an identical item. Request (sender 0x142588660, sub 2): int tick, byte mode, short trace,
 * int n, n x short Equip slot, long, long; reply 111 (0x1425879f0): int position, byte mode; refusal 112.
 */
public class TraceRestorationTest {
    private static final int ITEM = 1002000;
    private static final int OTHER_ITEM = 1002001;
    @Rule public StandInDatabase db = new StandInDatabase();
    private final Map<Integer, EquipItemInfo> old = new HashMap<>();
    private final List<Packet> sent = new ArrayList<>();

    @Before public void setup() {
        for (int id : new int[]{ITEM, OTHER_ITEM}) {
            old.put(id, ItemData.getEquips().get(id));
            var info = new EquipItemInfo();
            info.setItemId(id); info.setrLevel((short) 140); info.setTuc((short) 7);
            info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
            ItemData.getEquips().put(id, info);
        }
    }

    @After public void restore() {
        old.forEach((id, info) -> {
            if (info == null) ItemData.getEquips().remove(id); else ItemData.getEquips().put(id, info);
        });
    }

    private Char player() {
        Char chr = WorldTestUtil.player(WorldType.Normal); chr.setSkills(Set.of()); chr.setUser(new User());
        var field = new Field(100000000); field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        Client c = new Client(null, new byte[4], new byte[4]) {
            @Override public World getWorld() { return chr.getWorld(); }
            @Override public void write(Packet packet) { sent.add(packet); }
        };
        c.setWorldId((byte) chr.getAccount().getWorldId()); c.setChr(chr); chr.setClient(c);
        return chr;
    }

    private Equip place(Char chr, int itemId, int slot, int stars, boolean trace) {
        Equip e = ItemData.getEquipDeepCopy(itemId, false);
        e.setId(700 + slot); e.setBagIndex(slot); e.setInvType(InvType.EQUIP);
        e.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        e.setChuc((short) stars);
        if (trace) {
            e.makeVestige();
        }
        chr.getEquipInventory().getItems().add(e);
        return e;
    }

    private void request(Char chr, int mode, int tracePos, int... spares) {
        var b = ByteBuffer.allocate(4 + 1 + 2 + 4 + 2 * spares.length + 16).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(12345).put((byte) mode).putShort((short) tracePos).putInt(spares.length);
        for (int s : spares) {
            b.putShort((short) s);
        }
        b.putLong(0).putLong(0);
        ItemHandlerModule.doEnchantTransmission(chr.getClient(), new InPacket(b.array()), chr);
    }

    private String enchantReply() {
        short op = OutHeader.EQUIPMENT_ENCHANT.getValue();
        List<String> replies = new ArrayList<>();
        for (Packet p : sent) {
            byte[] d = p.getData();
            if (((d[0] & 0xff) | (d[1] & 0xff) << 8) == op) {
                replies.add(HexFormat.of().formatHex(d, 2, d.length));
            }
        }
        assertEquals(1, replies.size());
        return replies.get(0);
    }

    @Test public void identicalSpareRestoresTheTraceAndIsUsedUp() {
        Char chr = player();
        Equip trace = place(chr, ITEM, 3, 12, true);
        trace.setBaseStat(EquipBaseStat.iStr, 9);
        Equip spare = place(chr, ITEM, 5, 0, false);
        request(chr, 0, 3, 5);
        assertEquals("6f" + "03000000" + "00", enchantReply());
        assertFalse(trace.isVestige());
        assertEquals(12, trace.getChuc());
        assertSame(trace, chr.getEquipInventory().getItemBySlot(3));
        assertNull(chr.getEquipInventory().getItemBySlot(5));
        assertFalse(chr.getEquipInventory().getItems().contains(spare));
    }

    @Test public void differentItemIsRefused() {
        Char chr = player();
        Equip trace = place(chr, ITEM, 3, 12, true);
        Equip spare = place(chr, OTHER_ITEM, 5, 0, false);
        request(chr, 0, 3, 5);
        assertRefused(chr, trace, spare);
    }

    @Test public void wornSpareIsRefused() {
        Char chr = player();
        Equip trace = place(chr, ITEM, 3, 12, true);
        Equip spare = place(chr, ITEM, 5, 0, false);
        request(chr, 0, 3, -5);
        assertRefused(chr, trace, spare);
    }

    @Test public void anotherTraceIsNoSpare() {
        Char chr = player();
        Equip trace = place(chr, ITEM, 3, 12, true);
        Equip spare = place(chr, ITEM, 5, 12, true);
        request(chr, 0, 3, 5);
        assertRefused(chr, trace, spare);
        assertTrue(spare.isVestige());
    }

    @Test public void theTraceItselfIsNoSpare() {
        Char chr = player();
        Equip trace = place(chr, ITEM, 3, 12, true);
        request(chr, 0, 3, 3);
        assertEquals("70", enchantReply());
        assertTrue(trace.isVestige());
        assertSame(trace, chr.getEquipInventory().getItemBySlot(3));
    }

    @Test public void missingOrIntactTraceIsRefused() {
        Char chr = player();
        Equip intact = place(chr, ITEM, 3, 12, false);
        Equip spare = place(chr, ITEM, 5, 0, false);
        request(chr, 0, 3, 5);
        assertEquals("70", enchantReply());
        sent.clear();
        request(chr, 0, 9, 5);
        assertEquals("70", enchantReply());
        assertSame(intact, chr.getEquipInventory().getItemBySlot(3));
        assertSame(spare, chr.getEquipInventory().getItemBySlot(5));
    }

    @Test public void twoSparesOrAnotherModeAreRefused() {
        Char chr = player();
        Equip trace = place(chr, ITEM, 3, 12, true);
        Equip spare = place(chr, ITEM, 5, 0, false);
        place(chr, ITEM, 6, 0, false);
        request(chr, 0, 3, 5, 6);
        assertRefused(chr, trace, spare);
        sent.clear();
        request(chr, 1, 3, 5);
        assertRefused(chr, trace, spare);
    }

    @Test public void countBeyondThePacketIsRefused() {
        Char chr = player();
        Equip trace = place(chr, ITEM, 3, 12, true);
        Equip spare = place(chr, ITEM, 5, 0, false);
        var b = ByteBuffer.allocate(4 + 1 + 2 + 4 + 2).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(1).put((byte) 0).putShort((short) 3).putInt(1_000_000).putShort((short) 5);
        ItemHandlerModule.doEnchantTransmission(chr.getClient(), new InPacket(b.array()), chr);
        assertRefused(chr, trace, spare);
    }

    @Test public void secondRequestCannotReuseTheSpare() {
        Char chr = player();
        Equip first = place(chr, ITEM, 3, 12, true);
        Equip second = place(chr, ITEM, 4, 12, true);
        place(chr, ITEM, 5, 0, false);
        request(chr, 0, 3, 5);
        assertFalse(first.isVestige());
        sent.clear();
        request(chr, 0, 4, 5);
        assertEquals("70", enchantReply());
        assertTrue(second.isVestige());
    }

    private void assertRefused(Char chr, Equip trace, Equip spare) {
        assertEquals("70", enchantReply());
        assertTrue(trace.isVestige());
        assertSame(trace, chr.getEquipInventory().getItemBySlot(3));
        assertSame(spare, chr.getEquipInventory().getItemBySlot(5));
    }
}
