package net.swordie.ms.handlers.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PowerCrystal;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ShopDlg;
import net.swordie.ms.constants.BossLootConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.nio.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicCrystalTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private net.swordie.ms.loaders.containerclasses.ItemInfo oldCrystalInfo;
    @Before public void defaults() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        oldCrystalInfo = ItemData.getItems().get(4001886);
        var info = new ItemInfo();
        info.setItemId(4001886);
        info.setInvType(InvType.ETC);
        info.setSlotMax(1);
        ItemData.addItemInfo(info);
    }
    @After public void restore() {
        FeatureOverrides.clear();
        if (oldCrystalInfo == null) ItemData.getItems().remove(4001886);
        else ItemData.addItemInfo(oldCrystalInfo);
    }

    private Char player(WorldType type) {
        Char chr = WorldTestUtil.player(type);
        for (int id : List.of(QuestConstants.POWER_CRYSTAL_QUEST, 89999998)) {
            chr.getQuestManager().getQuests().put(id, new Quest(
                    id, QuestStatus.Started));
        }
        return chr;
    }
    private Item crystal(int bossId, long price) {
        Item item = new Item(4001886, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false, Item.Type.ITEM);
        item.setQuantity(1);
        item.setPowerCrystalInfo(new PowerCrystal(bossId, 1, price));
        item.setBagIndex(1);
        return item;
    }
    /**
     * The prices the window shows for a crystal obtained now: the current period's (the one after the list), each listed
     * price with the percent the client adds to it (0x140cea140). Every period lists a crystal once.
     */
    private Map<Integer, Long> displayed(Char chr) {
        ByteBuffer b = ByteBuffer.wrap(ShopDlg.shopCollectorInit(chr).getData()).order(ByteOrder.LITTLE_ENDIAN);
        b.position(28);
        int percent = b.getInt();
        int listed = b.getInt();
        Map<Integer,Long> prices = new HashMap<>();
        for (int period = 0; period < listed + 1; period++) {
            b.getLong(); b.getLong();
            int count = b.getInt();
            assertTrue(count > 0);
            Map<Integer,Long> periodPrices = new HashMap<>();
            for (int i = 0; i < count; i++) {
                int boss = b.getInt(); long price = b.getLong(); b.getInt();
                assertNull(periodPrices.put(boss, percent > 0 ? (long) ((percent / 100.0 + 1.0) * price) : price));
            }
            prices = periodPrices;
        }
        assertFalse(b.hasRemaining());
        return prices;
    }
    /** v271 prices a crystal from the listed periods only (0x140C56530); the one after the list is kept apart. */
    @Test public void listedPeriodsCoverACrystalDroppedToday() {
        ByteBuffer b = ByteBuffer.wrap(ShopDlg.shopCollectorInit(player(WorldType.Reboot)).getData())
                .order(ByteOrder.LITTLE_ENDIAN);
        b.position(32);
        int listed = b.getInt();
        var encodedNow = new OutPacket();
        encodedNow.encodeFT(FileTime.currentTime());
        long today = ByteBuffer.wrap(encodedNow.getData()).order(ByteOrder.LITTLE_ENDIAN).getLong();
        boolean covered = false;
        for (int period = 0; period < listed; period++) {
            long start = b.getLong();
            long end = b.getLong();
            covered |= start <= today && today < end;
            int count = b.getInt();
            b.position(b.position() + count * 16);
        }
        assertTrue("a crystal dropped today must have a listed price", covered);
    }
    @Test public void storedAndFallbackPricesAgreeWithBothCollectorPeriods() {
        for (WorldType type : List.of(WorldType.Normal, WorldType.Reboot)) {
            Char chr = player(type);
            long expected = type == WorldType.Reboot ? 1_000_000 : 200_000;
            long[] definition = BossLootConstants.crystalFor(8800022, 0);
            int boss = (int) definition[0];
            Item stored = crystal(boss, 200_000);
            assertEquals(expected, ShopModule.getPowerCrystalCollectorPrice(chr, stored));
            assertEquals(expected, ShopModule.getPowerCrystalCollectorPrice(chr, crystal(boss, 0)));
            assertEquals(expected, displayed(chr).get(boss).longValue());
            assertEquals(200_000, stored.getPowerCrystalInfo().getPrice());
        }
    }
    @Test public void dailyAndWeeklyBaselineFixturesScaleExactlyOnce() throws Exception {
        try (var stream = getClass().getResourceAsStream("/heroic-v271/crystal-prices.tsv")) {
            assertNotNull(stream);
            var lines = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines();
            for (String line : lines.filter(l -> !l.startsWith("#") && !l.startsWith("bossId")).toList()) {
                String[] columns = line.split("\\t");
                long[] crystal = BossLootConstants.crystalFor(Integer.parseInt(columns[0]), 0);
                assertEquals(Long.parseLong(columns[2]), crystal[2]);
                Item item = crystal((int) crystal[0], crystal[2]);
                assertEquals(Long.parseLong(columns[3]), ShopModule.getPowerCrystalCollectorPrice(
                        player(WorldType.Normal), item));
                assertEquals(Long.parseLong(columns[4]), ShopModule.getPowerCrystalCollectorPrice(
                        player(WorldType.Reboot), item));
            }
        }
    }
    @Test public void customPriceCurveIsAppliedBeforeTheWorldFactor() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.CRYSTAL_TOP_PRICE, 500,
                Feature.HEROIC_CRYSTAL_MULTIPLIER, 7));
        Item item = crystal(8800022, 200_000);
        long interactive = ShopModule.getPowerCrystalCollectorPrice(player(WorldType.Normal), item);
        assertTrue(interactive > 200_000);
        assertEquals(interactive * 7, ShopModule.getPowerCrystalCollectorPrice(player(WorldType.Reboot), item));
    }
}
