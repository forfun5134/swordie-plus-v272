package net.swordie.ms.handlers.item;

import net.swordie.ms.client.*;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.commands.AdminCommands;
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

/** !trace turns an Equip-tab item into a trace through the Star Force destruction, which the trace tab then restores. */
public class StarForceTraceCommandTest {
    private static final int ITEM = 1002000;
    @Rule public StandInDatabase db = new StandInDatabase();
    private EquipItemInfo old;
    private final List<Packet> sent = new ArrayList<>();

    @Before public void setup() {
        old = ItemData.getEquips().get(ITEM);
        var info = new EquipItemInfo();
        info.setItemId(ITEM); info.setrLevel((short) 140); info.setTuc((short) 7);
        info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        ItemData.getEquips().put(ITEM, info);
    }

    @After public void restore() {
        if (old == null) ItemData.getEquips().remove(ITEM); else ItemData.getEquips().put(ITEM, old);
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

    private Equip place(Char chr, int slot, int stars) {
        Equip e = ItemData.getEquipDeepCopy(ITEM, false);
        e.setId(700 + slot); e.setBagIndex(slot); e.setInvType(InvType.EQUIP);
        e.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        e.setChuc((short) stars);
        chr.getEquipInventory().getItems().add(e);
        return e;
    }

    private void trace(Char chr, String... args) {
        String[] full = new String[args.length + 1];
        full[0] = "!trace";
        System.arraycopy(args, 0, full, 1, args.length);
        AdminCommands.StarForceTrace.execute(chr, full);
    }

    private int inventoryUpdates() {
        short op = OutHeader.INVENTORY_OPERATION.getValue();
        int n = 0;
        for (Packet p : sent) {
            byte[] d = p.getData();
            if (((d[0] & 0xff) | (d[1] & 0xff) << 8) == op) {
                n++;
            }
        }
        return n;
    }

    @Test public void tracedItemKeepsTheRecoveryStarsAndRestoresWithAnIdenticalSpare() {
        Char chr = player();
        Equip item = place(chr, 3, 17);
        item.setBaseStat(EquipBaseStat.iStr, 9);
        Equip spare = place(chr, 5, 0);
        trace(chr, "3");
        assertTrue(item.hasSpecialAttribute(EquipSpecialAttribute.Vestige));
        assertEquals(12, item.getChuc());
        assertEquals(1, inventoryUpdates());
        assertFalse(spare.isVestige());

        var b = ByteBuffer.allocate(4 + 1 + 2 + 4 + 2 + 16).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(12345).put((byte) 0).putShort((short) 3).putInt(1).putShort((short) 5).putLong(0).putLong(0);
        ItemHandlerModule.doEnchantTransmission(chr.getClient(), new InPacket(b.array()), chr);
        assertFalse(item.isVestige());
        assertEquals(12, item.getChuc());
        assertEquals(9, item.getBaseStat(EquipBaseStat.iStr));
        assertSame(item, chr.getEquipInventory().getItemBySlot(3));
        assertNull(chr.getEquipInventory().getItemBySlot(5));
    }

    @Test public void wornSlotsAndBadArgumentsAreRefused() {
        Char chr = player();
        Equip item = place(chr, 1, 17);
        trace(chr, "-1");
        trace(chr, "0");
        trace(chr, "x");
        trace(chr);
        assertFalse(item.isVestige());
        assertEquals(17, item.getChuc());
        assertEquals(0, inventoryUpdates());
    }

    @Test public void cashItemIsRefused() {
        Char chr = player();
        Equip item = place(chr, 1, 17);
        item.setCash(true);
        trace(chr, "1");
        assertFalse(item.isVestige());
        assertEquals(17, item.getChuc());
        assertEquals(0, inventoryUpdates());
    }

    @Test public void traceIsNotTracedAgain() {
        Char chr = player();
        Equip item = place(chr, 1, 17);
        trace(chr, "1");
        sent.clear();
        trace(chr, "1");
        assertTrue(item.isVestige());
        assertEquals(12, item.getChuc());
        assertEquals(0, inventoryUpdates());
    }

    @Test public void emptySlotIsRefused() {
        Char chr = player();
        trace(chr, "4");
        assertEquals(0, inventoryUpdates());
    }
}
