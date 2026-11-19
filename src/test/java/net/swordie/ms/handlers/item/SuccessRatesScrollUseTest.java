package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.client.character.items.EquipAttribute;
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
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** Scrolls with info/successRates roll the chance the Enhance window shows, and a failure keeps the item. */
public class SuccessRatesScrollUseTest {

    private static final int JOYOUS_ONE_HANDED_ATT = 2046025;
    private static final int SWORD = 1302000;
    private static final short SLOTS = 7;
    private static final short SCROLL_POS = 1;
    private static final short EQUIP_POS = 1;
    private static final int CURSED = 100;
    private static final List<Integer> JOYOUS_RATES = List.of(20, 18, 16, 14, 12, 10, 8, 6);
    private static final short WINDOW_SCROLL_POS = 3, WINDOW_EQUIP_POS = 5;
    // the driver's first Enhance-window use of 2046025 (console-20261119-032530 L277496): 5400 success, 4600 vanish
    private static final String WINDOW_REQUEST = "D7 C4 A7 1B 03 00 01 00 05 00 01 00 00 01 18 15 00 00 F8 11 00 00";

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private ItemInfo oldScroll;
    private EquipItemInfo oldSword;

    @Before
    public void fixtures() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.SCROLLS_ALWAYS_SUCCEED, false));
        oldScroll = ItemData.getItems().get(JOYOUS_ONE_HANDED_ATT);
        oldSword = ItemData.getEquips().get(SWORD);
        EquipItemInfo sword = new EquipItemInfo();
        sword.setItemId(SWORD);
        sword.setTuc(SLOTS);
        sword.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        ItemData.getEquips().put(SWORD, sword);
        ItemInfo scroll = new ItemInfo();
        scroll.setItemId(JOYOUS_ONE_HANDED_ATT);
        scroll.setInvType(InvType.CONSUME);
        scroll.setSlotMax(100);
        scroll.putScrollStat(ScrollStat.cursed, CURSED);
        scroll.setSuccessRates(JOYOUS_RATES);
        ItemData.addItemInfo(scroll);
    }

    @After
    public void restore() {
        if (oldScroll == null) {
            ItemData.getItems().remove(JOYOUS_ONE_HANDED_ATT);
        } else {
            ItemData.getItems().put(JOYOUS_ONE_HANDED_ATT, oldScroll);
        }
        if (oldSword == null) {
            ItemData.getEquips().remove(SWORD);
        } else {
            ItemData.getEquips().put(SWORD, oldSword);
        }
        FeatureOverrides.clear();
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

    private static Equip sword(Char chr) {
        return sword(chr, EQUIP_POS);
    }

    private static Equip sword(Char chr, short pos) {
        Equip equip = ItemData.getEquipDeepCopy(SWORD, false);
        equip.setId(700);
        equip.setBagIndex(pos);
        equip.setInvType(InvType.EQUIP);
        equip.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        chr.getInventoryByType(InvType.EQUIP).getItems().add(equip);
        return equip;
    }

    private static Item scroll(Char chr) {
        return scroll(chr, SCROLL_POS);
    }

    private static Item scroll(Char chr, short pos) {
        Item item = new Item(JOYOUS_ONE_HANDED_ATT, pos, -1, FileTime.fromType(FileTime.Type.MAX_TIME),
                InvType.CONSUME, false, Item.Type.ITEM);
        item.setBagIndex(pos);
        item.setQuantity(3);
        chr.getConsumeInventory().getItems().add(item);
        return item;
    }

    private static void useScroll(Char chr) {
        ByteBuffer b = ByteBuffer.allocate(4 + 2 + 2 + 2 + 2 + 1).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0).putShort(SCROLL_POS).putShort((short) 1).putShort(EQUIP_POS).putShort((short) 0).put((byte) 0);
        ItemUpgradeHandler.handleUserUpgradeItemUseRequest(chr.getClient(), new InPacket(b.array()));
    }

    private static void setJoyousSuccess(int success) {
        ItemData.getItems().get(JOYOUS_ONE_HANDED_ATT).putScrollStat(ScrollStat.success, success);
    }

    private static ItemInfo successOnly(Integer success) {
        ItemInfo info = new ItemInfo();
        if (success != null) {
            info.putScrollStat(ScrollStat.success, success);
        }
        return info;
    }

    @Test
    public void theChanceIsTheWindowsWhateverTheUpgrades() {
        ItemInfo joyous = new ItemInfo();
        joyous.setSuccessRates(JOYOUS_RATES);
        ItemInfo pastry = successOnly(10);
        pastry.setSuccessRates(List.of(90, 60, 30, 15, 2));
        for (int upgrades = 0; upgrades <= JOYOUS_RATES.size(); upgrades++) {
            assertEquals("no success: the client's default", 50, ItemUpgradeHandler.baseScrollChance(joyous));
            assertEquals("success over successRates", 10, ItemUpgradeHandler.baseScrollChance(pastry));
        }
    }

    @Test
    public void scrollsWithOnlySuccessKeepTheirChance() {
        assertEquals(60, ItemUpgradeHandler.baseScrollChance(successOnly(60)));
        assertEquals(100, ItemUpgradeHandler.baseScrollChance(successOnly(null)));
    }

    @Test
    public void aSuccessUpgradesAndAFailureKeepsTheSword() {
        Char chr = player();
        Equip equip = sword(chr);
        Item item = scroll(chr);
        int slots = equip.getTuc();
        setJoyousSuccess(100);
        useScroll(chr);
        assertEquals(1, equip.getCuc());
        assertEquals(slots - 1, equip.getTuc());
        assertTrue(equip.getBaseStat(EquipBaseStat.iPAD) > 0);
        assertEquals(2, item.getQuantity());

        setJoyousSuccess(0);
        useScroll(chr);
        assertTrue("a failure keeps the sword", chr.getInventoryByType(InvType.EQUIP).getItems().contains(equip));
        assertEquals(1, equip.getCuc());
        assertEquals("the failure uses the slot", slots - 2, equip.getTuc());
        assertEquals(1, item.getQuantity());
    }

    @Test
    public void aScrollFromTheEnhanceWindowReadsTheChancesItShowed() {
        Char chr = player();
        Equip equip = sword(chr, WINDOW_EQUIP_POS);
        Item item = scroll(chr, WINDOW_SCROLL_POS);
        int slots = equip.getTuc();
        setJoyousSuccess(0);
        byte[] request = HexFormat.ofDelimiter(" ").parseHex(WINDOW_REQUEST);
        InPacket in = new InPacket(request);
        ItemUpgradeHandler.handleUserUpgradeItemUseRequest(chr.getClient(), in);
        assertEquals("the whole request is read", 0, in.getUnreadAmount());
        assertTrue(chr.getInventoryByType(InvType.EQUIP).getItems().contains(equip));
        assertEquals(slots - 1, equip.getTuc());
        assertEquals(2, item.getQuantity());
    }

    @Test
    public void shieldingWardAndGuardianKeepTheSwordAndTheScroll() {
        Char chr = player();
        Equip equip = sword(chr);
        Item item = scroll(chr);
        equip.setCuc((short) 1);
        equip.addAttribute(EquipAttribute.ProtectionScroll);
        equip.addAttribute(EquipAttribute.ScrollProtection);
        int slots = equip.getTuc();
        setJoyousSuccess(0);
        useScroll(chr);
        assertTrue(chr.getInventoryByType(InvType.EQUIP).getItems().contains(equip));
        assertEquals(slots - 1, equip.getTuc());
        assertEquals(1, equip.getCuc());
        assertEquals(3, item.getQuantity());
        assertFalse(equip.hasAttribute(EquipAttribute.ProtectionScroll));
    }

    @Test
    public void luckyDayAddsItsTenPercentOnce() {
        Char chr = player();
        Equip equip = sword(chr);
        int without = chr.getAvatarData().getCharacterStat().getExtraScrollChance(equip);
        equip.addAttribute(EquipAttribute.LuckyDay);
        assertEquals(without + 10, chr.getAvatarData().getCharacterStat().getExtraScrollChance(equip));
    }

    @Test
    public void theRollFollowsTheServerSettings() {
        var official = ServerFeatures.forWorld(WorldId.Bera.getVal());
        assertFalse(GameConstants.rollScrollSuccess(0, official));
        assertTrue(GameConstants.rollScrollSuccess(100, official));
    }
}
