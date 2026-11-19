package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * GMS v272 answers every slot move (move, swap, merge, drop, equip, unequip) with its INVENTORY_OPERATION and then
 * USER_COMMON_ID_PAIR (char id, 0, 0), and sends no unlock after it: 319 of 319 slot moves in the v272 logs.
 */
public class SlotMoveGoldenTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private static final int SOUL_BAG = 2650012;
    private static final int POTION = 2000000;
    private static final int ELIXIR = 2000004;
    private static final int ELIXIR_SLOT_MAX = 3000;
    private final List<String> sent = new ArrayList<>();
    private final List<ItemInfo> saved = new ArrayList<>();
    private Char chr;

    @Before public void setup() {
        chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setUser(new User());
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                sent.add(HexFormat.of().withUpperCase().formatHex(packet.getData()));
            }
            @Override public World getWorld() { return chr.getWorld(); }
        };
        client.setWorldId((byte) chr.getAccount().getWorldId());
        client.setChr(chr);
        chr.setClient(client);
        for (int id : new int[]{POTION, ELIXIR}) {
            saved.add(ItemData.getItems().get(id));
            var info = new ItemInfo();
            info.setItemId(id);
            info.setInvType(InvType.CONSUME);
            info.setSlotMax(id == ELIXIR ? ELIXIR_SLOT_MAX : 100);
            ItemData.addItemInfo(info);
        }
    }

    @After public void restore() {
        int[] ids = {POTION, ELIXIR};
        for (int i = 0; i < ids.length; i++) {
            if (saved.get(i) == null) {
                ItemData.getItems().remove(ids[i]);
            } else {
                ItemData.addItemInfo(saved.get(i));
            }
        }
    }

    private Item use(int itemId, int slot, int quantity) {
        var item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(quantity);
        chr.getConsumeInventory().getItems().add(item);
        return item;
    }

    private static String hex(String spaced) {
        return spaced.replace(" ", "");
    }

    private static String header(OutHeader header) {
        return String.format("%02X%02X", header.getValue() & 0xff, (header.getValue() >> 8) & 0xff);
    }

    /** v272 bags-use-open-transfer 12:18:13.630: Use slot 61 moved to the empty slot 58. */
    @Test public void moveMatchesGms() {
        chr.setId(0x00C821E6);
        chr.getConsumeInventory().setSlots(64);
        use(SOUL_BAG, 61, 1);
        InventoryHandler.moveSlot(chr, InvType.CONSUME, (short) 61, (short) 58, -1);
        assertEquals(List.of(hex("96 00 01 00 01 00 00 00 00 02 02 3D 00 3A 00"),
                hex("2E 04 E6 21 C8 00 00 00 00 00 00 00 00 00")), sent);
    }

    /** friend-1112c Quanah World Bosses 22:36:47.580: Use slot 2 merged onto slot 1, the common pair last, no unlock. */
    @Test public void mergeEndsWithTheCommonPair() {
        chr.setId(0x00C68BBB);
        var target = use(ELIXIR, 1, 2000);
        var source = use(ELIXIR, 2, 2990);
        InventoryHandler.moveSlot(chr, InvType.CONSUME, (short) 2, (short) 1, -1);
        assertEquals(ELIXIR_SLOT_MAX, target.getQuantity());
        assertEquals(1990, source.getQuantity());
        assertEquals(sent.toString(), hex("2E 04 BB 8B C6 00 00 00 00 00 00 00 00 00"), sent.get(sent.size() - 1));
        assertFalse(sent.toString(), sent.stream().anyMatch(p -> p.startsWith(header(OutHeader.EXCL_REQUEST))));
    }

    /**
     * friend-1112b lethe 6.txt 21:37:54.700: Use slot 1 dropped whole (300): the remove, the common pair, then
     * DROP_ENTER_FIELD (0x77B).
     */
    @Test public void dropMatchesGms() {
        chr.setId(0x00C6F34D);
        use(POTION, 1, 100);
        var field = new Field(100000000) {
            private final FieldInfo info = new FieldInfo(100000000) {
                @Override public Foothold findFootHoldBelow(Position pos) {
                    return new Foothold(1, 0, 0, -500, 0, 500, 0, 0, 0, 0);
                }
            };
            @Override public FieldInfo getInfo() { return info; }
            @Override public Collection<Char> getCharsReadOnly() { return List.of(chr); }
        };
        chr.setField(field);
        chr.setPosition(new Position(0, -10));
        InventoryHandler.moveSlot(chr, InvType.CONSUME, (short) 1, (short) 0, 100);
        assertEquals(sent.toString(), 3, sent.size());
        assertEquals(hex("96 00 01 00 01 00 00 00 00 03 02 01 00"), sent.get(0));
        assertEquals(hex("2E 04 4D F3 C6 00 00 00 00 00 00 00 00 00"), sent.get(1));
        assertEquals(header(OutHeader.DROP_ENTER_FIELD), sent.get(2).substring(0, 4));
    }
}
