package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.RangeScrolls;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.ScrollStat;
import net.swordie.ms.enums.WorldId;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A range scroll through the scroll request: its rolled stat on success, nothing on failure, and the slot it uses. */
public class RangeScrollUseTest {

    private static final int X_ARMOR_ATT = 2616061;
    private static final int X_PET_ATT = 2048817;
    private static final int HAT = 1002000;
    private static final int PET_HAT = 1802000;
    private static final short SLOTS = 7;
    private static final short SCROLL_POS = 1;
    private static final short EQUIP_POS = 1;
    private static final int CERTAIN = 100;
    private static final int NEVER = 0;
    private static final int RUNS = 40;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, ItemInfo> oldItems = new HashMap<>();
    private final Map<Integer, EquipItemInfo> oldEquips = new HashMap<>();

    @Before
    public void fixtures() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.SCROLLS_ALWAYS_SUCCEED, false));
        equipInfo(HAT, SLOTS);
        equipInfo(PET_HAT, (short) 0);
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
        FeatureOverrides.clear();
    }

    private void equipInfo(int id, short slots) {
        oldEquips.putIfAbsent(id, ItemData.getEquips().get(id));
        EquipItemInfo info = new EquipItemInfo();
        info.setItemId(id);
        info.setTuc(slots);
        info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        ItemData.getEquips().put(id, info);
    }

    private void scrollInfo(int id, int success) {
        oldItems.putIfAbsent(id, ItemData.getItems().get(id));
        ItemInfo info = new ItemInfo();
        info.setItemId(id);
        info.setInvType(InvType.CONSUME);
        info.setSlotMax(100);
        info.putScrollStat(ScrollStat.success, success);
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

    private static Equip gear(Char chr, int id) {
        Equip equip = ItemData.getEquipDeepCopy(id, false);
        equip.setId(700);
        equip.setBagIndex(EQUIP_POS);
        equip.setInvType(InvType.EQUIP);
        equip.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        chr.getInventoryByType(InvType.EQUIP).getItems().add(equip);
        return equip;
    }

    private static Item scroll(Char chr, int id) {
        Item item = new Item(id, SCROLL_POS, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CONSUME, false,
                Item.Type.ITEM);
        item.setBagIndex(SCROLL_POS);
        item.setQuantity(2);
        chr.getConsumeInventory().getItems().add(item);
        return item;
    }

    private static void useScroll(Char chr) {
        ByteBuffer b = ByteBuffer.allocate(4 + 2 + 2 + 2 + 2 + 1).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0).putShort(SCROLL_POS).putShort((short) 1).putShort(EQUIP_POS).putShort((short) 0).put((byte) 0);
        ItemUpgradeHandler.handleUserUpgradeItemUseRequest(chr.getClient(), new InPacket(b.array()));
    }

    @Test
    public void successAddsARollInTheRangeAndUsesASlot() {
        scrollInfo(X_ARMOR_ATT, CERTAIN);
        RangeScrolls.Range range = RangeScrolls.getRanges(X_ARMOR_ATT).get(0);
        for (int i = 0; i < RUNS; i++) {
            Char chr = player();
            Equip equip = gear(chr, HAT);
            Item item = scroll(chr, X_ARMOR_ATT);
            int slots = equip.getTuc();
            useScroll(chr);
            long att = equip.getBaseStat(range.stat());
            assertTrue("rolled " + att, att >= range.min() && att <= range.max());
            assertEquals(0, equip.getBaseStat(EquipBaseStat.iMAD));
            assertEquals(slots - 1, equip.getTuc());
            assertEquals(1, equip.getCuc());
            assertEquals(1, item.getQuantity());
        }
    }

    @Test
    public void failureAddsNothingAndUsesASlot() {
        scrollInfo(X_ARMOR_ATT, NEVER);
        Char chr = player();
        Equip equip = gear(chr, HAT);
        Item item = scroll(chr, X_ARMOR_ATT);
        int slots = equip.getTuc();
        useScroll(chr);
        assertEquals(0, equip.getBaseStat(EquipBaseStat.iPAD));
        assertEquals(slots - 1, equip.getTuc());
        assertEquals(0, equip.getCuc());
        assertEquals(1, item.getQuantity());
    }

    @Test
    public void petEquipmentGetsTheRollWithoutASlot() {
        scrollInfo(X_PET_ATT, CERTAIN);
        RangeScrolls.Range range = RangeScrolls.getRanges(X_PET_ATT).get(0);
        Char chr = player();
        Equip equip = gear(chr, PET_HAT);
        Item item = scroll(chr, X_PET_ATT);
        int slots = equip.getTuc();
        useScroll(chr);
        long att = equip.getBaseStat(range.stat());
        assertTrue("rolled " + att, att >= range.min() && att <= range.max());
        assertEquals(slots, equip.getTuc());
        assertEquals(0, equip.getCuc());
        assertEquals(1, item.getQuantity());
    }
}
