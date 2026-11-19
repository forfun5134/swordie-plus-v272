package net.swordie.ms.loaders;

import net.swordie.ms.client.character.WzXml;
import net.swordie.ms.enums.ScrollStat;
import net.swordie.ms.handlers.item.ItemUpgradeHandler;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/** info/successRates of the v272 Item.wz scrolls, read by the item loader, and the chance the Enhance window shows. */
public class ScrollSuccessRatesWzTest {

    private static final int JOYOUS_ONE_HANDED_ATT = 2046025;
    private static final int ANNIVERSARY_ARMOR_BOOST = 2046214;
    private static final int ANNIVERSARY_ACCESSORY_BOOST = 2046309;
    private static final int BLUE_FISH_PASTRY = 2576001;
    private static final int CHAOS_SCROLL_60 = 2049100;
    /** 272 0x140988910: info/success with its default when the node is missing. */
    private static final int CLIENT_DEFAULT_SUCCESS = 50;
    private static final int GUILD_ENHANCEMENT_MASTERY = 91000012;
    /** The driver's Enhance window for 2046025 on a fresh sword with that guild skill (console-20261119-032530 L277496). */
    private static final int DRIVER_SHOWN_SUCCESS = 5400, DRIVER_SHOWN_VANISH = 4600, RATE_SCALE = 100;

    private static WzObject<?, ?> consume(String img) {
        var itemWz = WzXml.file("Item.wz/Consume/" + img + ".xml").getParent().getParent();
        return new WzFile(itemWz.toString()).getChild("Consume").getChild(img);
    }

    private static ItemInfo load(WzObject<?, ?> img, int id) {
        WzObject<?, ?> info = img.getChild(String.format("%08d", id)).getChild("info");
        assertNotNull(id + " has no info", info);
        ItemInfo item = new ItemInfo();
        item.setItemId(id);
        ItemData.loadSuccessRates(item, info);
        for (ScrollStat ss : ScrollStat.values()) {
            if (info.getChild(ss.toString()) instanceof WzProperty p) {
                item.putScrollStat(ss, p.getIntValue());
            }
        }
        return item;
    }

    @Test
    public void anniversaryAndJoyousScrollsReadTheirRates() {
        var img = consume("0204.img");
        ItemInfo joyous = load(img, JOYOUS_ONE_HANDED_ATT);
        assertEquals(List.of(20, 18, 16, 14, 12, 10, 8, 6), joyous.getSuccessRates());
        assertEquals(Integer.valueOf(100), joyous.getScrollStats().get(ScrollStat.cursed));
        assertFalse(joyous.getScrollStats().containsKey(ScrollStat.success));
        assertEquals(CLIENT_DEFAULT_SUCCESS, ItemUpgradeHandler.baseScrollChance(joyous));
        assertEquals(List.of(20, 18, 16, 14, 12, 11, 10, 9, 8, 7), load(img, ANNIVERSARY_ARMOR_BOOST).getSuccessRates());
        assertEquals(List.of(20, 18, 16, 14, 12), load(img, ANNIVERSARY_ACCESSORY_BOOST).getSuccessRates());
    }

    @Test
    public void fishPastrySuccessWinsOverItsRates() {
        ItemInfo pastry = load(consume("0257.img"), BLUE_FISH_PASTRY);
        assertEquals(List.of(90, 60, 30, 15, 2), pastry.getSuccessRates());
        assertEquals(Integer.valueOf(10), pastry.getScrollStats().get(ScrollStat.success));
        assertEquals(10, ItemUpgradeHandler.baseScrollChance(pastry));
    }

    @Test
    public void scrollsWithOnlySuccessHaveNoRates() {
        var img = consume("0204.img");
        int withRates = 0;
        for (WzObject<?, ?> node : img) {
            Integer id = WzValues.parseInt(node.getName());
            if (id == null || node.getChild("info") == null) {
                continue;
            }
            ItemInfo item = load(img, id);
            if (!item.getSuccessRates().isEmpty()) {
                withRates++;
                continue;
            }
            int success = item.getScrollStats().getOrDefault(ScrollStat.success, 100);
            assertEquals(String.valueOf(id), success, ItemUpgradeHandler.baseScrollChance(item));
        }
        assertEquals(14, withRates);
        assertEquals(60, ItemUpgradeHandler.baseScrollChance(load(img, CHAOS_SCROLL_60)));
    }

    @Test
    public void everySuccessRatesScrollRollsTheWindowsChance() {
        int scrolls = 0;
        for (String imgName : List.of("0204.img", "0257.img")) {
            var img = consume(imgName);
            for (WzObject<?, ?> node : img) {
                Integer id = WzValues.parseInt(node.getName());
                if (id == null || node.getChild("info") == null) {
                    continue;
                }
                ItemInfo item = load(img, id);
                if (item.getSuccessRates().isEmpty()) {
                    continue;
                }
                scrolls++;
                int shown = item.getScrollStats().getOrDefault(ScrollStat.success, CLIENT_DEFAULT_SUCCESS);
                assertEquals(id + " fresh or upgraded", shown, ItemUpgradeHandler.baseScrollChance(item));
            }
        }
        assertEquals(17, scrolls);
    }

    @Test
    public void theDriversWindowIsTheDefaultPlusTheGuildsEnhancementMastery() {
        int guild = Integer.parseInt(WzXml.value(WzXml.root("Skill.wz/9100.img.xml"),
                "skill/" + GUILD_ENHANCEMENT_MASTERY + "/common/itemUpgradeBonusR"));
        int base = ItemUpgradeHandler.baseScrollChance(load(consume("0204.img"), JOYOUS_ONE_HANDED_ATT));
        assertEquals(DRIVER_SHOWN_SUCCESS, (base + guild) * RATE_SCALE);
        assertEquals(DRIVER_SHOWN_VANISH, 100 * RATE_SCALE - DRIVER_SHOWN_SUCCESS);
    }
}
