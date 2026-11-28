package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;

/**
 * The Guardian Angel Ring Set Conversion Scroll, dragged onto the ring: the v272 client sends
 * USER_SET_CONVERSION_ITEM_USE_REQUEST (0x145f22d10: 4 tick, 4 use slot, 4 scroll id, 4 equip slot, 1), and the ring
 * becomes the Dawn ring in the same slot with its potential.
 */
public class SetConversionScrollTest {

    private static final int SCROLL = 2539000;
    private static final int RING = 1113313;
    private static final int DAWN_RING = 1113316;
    private static final int OTHER_RING = 1113000;
    private static final short SCROLL_POS = 3;
    private static final short RING_POS = 5;
    private static final short OTHER_POS = 1;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, ItemInfo> oldItems = new HashMap<>();
    private final Map<Integer, EquipItemInfo> oldEquips = new HashMap<>();
    private Char chr;
    private Equip ring;
    private Item scroll;

    @Before
    public void setUp() {
        Item.setIdAssigner(mock(IdAssigner.class));
        for (int id : new int[]{RING, DAWN_RING, OTHER_RING}) {
            equipInfo(id);
        }
        scrollInfo();
        chr = player();
        gear(OTHER_RING, OTHER_POS);
        ring = gear(RING, RING_POS);
        ring.setOptions(new ArrayList<>(List.of(40041, 30041, 20041, 0, 0, 0, 0)));
        ring.setSpecialGrade(3);
        scroll = new Item(SCROLL, SCROLL_POS, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CONSUME, false,
                Item.Type.ITEM);
        scroll.setBagIndex(SCROLL_POS);
        scroll.setQuantity(1);
        chr.getConsumeInventory().getItems().add(scroll);
    }

    @After
    public void restore() {
        oldItems.forEach((id, v) -> {
            if (v == null) {
                ItemData.getItems().remove(id);
            } else {
                ItemData.getItems().put(id, v);
            }
        });
        oldEquips.forEach((id, v) -> {
            if (v == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, v);
            }
        });
        Item.setIdAssigner(null);
    }

    private void equipInfo(int id) {
        oldEquips.putIfAbsent(id, ItemData.getEquips().get(id));
        EquipItemInfo info = new EquipItemInfo();
        info.setItemId(id);
        info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        ItemData.getEquips().put(id, info);
    }

    private void scrollInfo() {
        oldItems.putIfAbsent(SCROLL, ItemData.getItems().get(SCROLL));
        ItemInfo info = new ItemInfo();
        info.setItemId(SCROLL);
        info.setInvType(InvType.CONSUME);
        info.setSlotMax(1);
        ItemData.addItemInfo(info);
    }

    private static Char player() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setUser(new User());
        chr.setSkills(Set.of());
        Client c = new Client(null, new byte[4], new byte[4]) {
            @Override
            public World getWorld() {
                return chr.getWorld();
            }

            @Override
            public void write(Packet packet) {
            }
        };
        c.setWorldId((byte) chr.getAccount().getWorldId());
        c.setChr(chr);
        chr.setClient(c);
        return chr;
    }

    private Equip gear(int id, short pos) {
        Equip equip = ItemData.getEquipDeepCopy(id, false);
        equip.setId(700 + pos);
        equip.setBagIndex(pos);
        equip.setInvType(InvType.EQUIP);
        equip.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        chr.getEquipInventory().getItems().add(equip);
        return equip;
    }

    private void drag(int scrollId, int equipSlot) {
        ByteBuffer b = ByteBuffer.allocate(4 + 4 + 4 + 4 + 1).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(123456).putInt(SCROLL_POS).putInt(scrollId).putInt(equipSlot).put((byte) 0);
        InPacket packet = new InPacket(b.array());
        ItemUpgradeHandler.handleUserSetConversionItemUseRequest(chr, packet);
        assertEquals(0, packet.getUnreadAmount());
    }

    @Test
    public void theRequestIsTheClientsOpcode() {
        assertEquals(377, InHeader.USER_SET_CONVERSION_ITEM_USE_REQUEST.getValue());
    }

    @Test
    public void theScrollConvertsTheRingAndIsUsedUp() {
        drag(SCROLL, RING_POS);

        assertNull(chr.getEquipInventory().getItemByItemID(RING));
        Equip dawn = (Equip) chr.getEquipInventory().getItemBySlot(RING_POS);
        assertNotNull(dawn);
        assertEquals(DAWN_RING, dawn.getItemId());
        assertEquals(List.of(40041, 30041, 20041), dawn.getOptions().subList(0, 3));
        assertEquals(3, dawn.getSpecialGrade());
        assertNull(chr.getConsumeInventory().getItemByItemID(SCROLL));
    }

    @Test
    public void anotherRingKeepsTheScroll() {
        drag(SCROLL, OTHER_POS);

        assertEquals(OTHER_RING, chr.getEquipInventory().getItemBySlot(OTHER_POS).getItemId());
        assertSame(ring, chr.getEquipInventory().getItemBySlot(RING_POS));
        assertSame(scroll, chr.getConsumeInventory().getItemBySlot(SCROLL_POS));
    }

    @Test
    public void aWornTargetOrAWrongScrollIdChangesNothing() {
        drag(SCROLL, -RING_POS);
        drag(SCROLL + 1, RING_POS);

        assertSame(ring, chr.getEquipInventory().getItemBySlot(RING_POS));
        assertSame(scroll, chr.getConsumeInventory().getItemBySlot(SCROLL_POS));
    }
}
