package net.swordie.ms.client.character;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.PetInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.UUID;

import static net.swordie.ms.client.character.HeroicNxShop.Result.*;
import static org.junit.Assert.*;

/** Heroic NX checkouts: NX and the Reward Point share, the locker item with its duration and the receipt together. */
public class HeroicNxShopIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final long NOW = Instant.parse("2026-11-09T20:00:00Z").toEpochMilli();
    private static final long DAY = 86_400_000L;
    private static final int SKILL = 5190001; // Auto HP Potion Skill
    private ItemInfo previous;

    @Before public void setup() throws Exception {
        db.migrate("V254_Heroic_Economic_Transactions.sql", "V262_Heroic_Reward_Points.sql",
                "V263_Heroic_Reward_Point_Purchases.sql", "V272_Heroic_Cash_Purchases.sql");
        db.sql("DELETE FROM heroic_cash_purchase_items", "DELETE FROM heroic_cash_purchases",
                "DELETE FROM cashiteminfos WHERE trunkid=90901", "DELETE FROM heroic_rp_lots WHERE user_id=90009",
                "DELETE FROM heroic_rp_wallets WHERE user_id=90009",
                "DELETE FROM heroic_economic_receipts WHERE scope_key='rp:90009'",
                "DELETE FROM heroic_economic_locks WHERE scope_key='rp:90009'");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        CashItemInfo.setIdAssigner(new IdAssigner<>(CashItemInfo.class));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC));
        var info = new ItemInfo();
        info.setItemId(SKILL);
        info.setCash(true);
        info.setInvType(InvType.CASH);
        info.setSlotMax(1);
        previous = ItemData.items.put(SKILL, info);
    }

    @After public void restore() {
        if (previous == null) {
            ItemData.items.remove(SKILL);
        } else {
            ItemData.items.put(SKILL, previous);
        }
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        FeatureOverrides.clear();
    }

    private Char player(int prepaid, int credit) throws Exception {
        var chr = db.player(90901, 90901, 90009, WorldType.Reboot);
        db.sql("REPLACE INTO questmanagers(id) VALUES(90901)", "UPDATE characters SET questmanager=90901 WHERE id=90901",
                "INSERT IGNORE INTO trunks(id,slotCount,money) VALUES(90901,24,0)",
                "UPDATE accounts SET trunkid=90901, nxPrepaid=0, nxCredit=0 WHERE id=90901");
        chr.getQuestManager().setId(90901);
        chr.setUser(new User());
        chr.getAccount().setCompletedAccountQuests(new HashSet<>());
        var trunk = new Trunk();
        trunk.setId(90901);
        trunk.setLocker(new ArrayList<>());
        chr.getAccount().setTrunk(trunk);
        chr.getAccount().setNxPrepaid(prepaid);
        chr.getAccount().setNxCredit(credit);
        return chr;
    }

    private void points(int n) throws Exception {
        db.sql("INSERT INTO heroic_rp_lots(request_id,user_id,remaining,expires_at) VALUES('" + UUID.randomUUID()
                + "',90009," + n + "," + (NOW + DAY) + ")");
    }

    private static CommodityItem offer(int price, int period, int mileageRate) {
        var ci = new CommodityItem();
        ci.setSn(160300004);
        ci.setItemId(SKILL);
        ci.setPrice(price);
        ci.setPeriod(period);
        ci.setMileageRate(mileageRate);
        ci.setOnSale(true);
        return ci;
    }

    private long dbNx() throws Exception {
        return db.scalar("SELECT nxPrepaid+nxCredit FROM accounts WHERE id=90901");
    }

    @Test public void rpPartialPaysTheOfferShareAndNxTheRest() throws Exception {
        var chr = player(900, 123);
        points(360);
        assertEquals(PURCHASED, HeroicNxShop.buy(chr, offer(1000, 90, 30), true));
        assertEquals(60, RewardPointWallet.snapshot(chr).spendable());
        assertEquals(323, chr.getAccount().getNxPrepaid() + chr.getAccount().getNxCredit());
        assertEquals("The database has the same NX as the account object", 323, dbNx());
        assertEquals(300, db.scalar("SELECT paid_points FROM heroic_cash_purchases"));
        var bought = chr.getAccount().getTrunk().getLocker().get(0).getItem();
        assertEquals(SKILL, bought.getItemId());
        assertEquals("Unused-item expiry is the offer's Period", FileTime.fromEpochMillis(NOW + 90 * DAY).getLongValue(),
                bought.getDateExpire().getLongValue());
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=90901"));
    }

    @Test public void prepaidAndCreditTogetherCoverThePrice() throws Exception {
        var chr = player(600, 400);
        assertEquals(PURCHASED, HeroicNxShop.buy(chr, offer(1000, 0, 30), false));
        assertEquals(0, chr.getAccount().getNxPrepaid() + chr.getAccount().getNxCredit());
        assertEquals(0, dbNx());
        assertEquals("No Period: permanent", FileTime.MAX_TIME().getLongValue(),
                chr.getAccount().getTrunk().getLocker().get(0).getItem().getDateExpire().getLongValue());
    }

    @Test public void theBuyersWorldDecidesWhichNxIsSpentFirst() throws Exception {
        var prepaidFirst = player(600, 400);
        assertEquals(PURCHASED, HeroicNxShop.buy(prepaidFirst, offer(500, 0, 30), false));
        assertEquals(100, prepaidFirst.getAccount().getNxPrepaid());
        assertEquals(400, prepaidFirst.getAccount().getNxCredit());
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.CASH_SHOP_PREFER_PREPAID, false));
        var creditFirst = player(600, 400);
        assertEquals(PURCHASED, HeroicNxShop.buy(creditFirst, offer(500, 0, 30), false));
        assertEquals(500, creditFirst.getAccount().getNxPrepaid());
        assertEquals(0, creditFirst.getAccount().getNxCredit());
    }

    private static final int PACKAGE_ITEM = 9105653, PACKAGE_SN = 160300036, SKILL_90 = 160300014, SKILL_0 = 160300099;

    @SuppressWarnings("unchecked")
    private Runnable seedPackage(int limitMax) throws Exception {
        Field commodityField = EtcData.class.getDeclaredField("commodityItems");
        commodityField.setAccessible(true);
        var commodities = (Map<Integer, CommodityItem>) commodityField.get(null);
        Field packageField = EtcData.class.getDeclaredField("cashPackages");
        packageField.setAccessible(true);
        Object packages = packageField.get(null);
        var pack = offer(6500, 90, 0);
        pack.setSn(PACKAGE_SN);
        pack.setItemId(PACKAGE_ITEM);
        pack.setLimitMax(limitMax);
        pack.setLimitType(2);
        var skill90 = offer(500, 90, 0);
        skill90.setSn(SKILL_90);
        var skill0 = offer(500, 0, 0);
        skill0.setSn(SKILL_0);
        Map<Integer, CommodityItem> saved = new HashMap<>();
        for (var ci : List.of(pack, skill90, skill0)) {
            saved.put(ci.getSn(), commodities.put(ci.getSn(), ci));
        }
        packageField.set(null, Map.of(PACKAGE_ITEM, new int[]{SKILL_90, SKILL_0}));
        return () -> {
            saved.forEach((sn, ci) -> {
                if (ci == null) {
                    commodities.remove(sn);
                } else {
                    commodities.put(sn, ci);
                }
            });
            try {
                packageField.set(null, packages);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    @Test public void packageGivesEveryOfferForOneCharge() throws Exception {
        Runnable restore = seedPackage(0);
        try {
            var chr = player(7000, 0);
            assertEquals(PURCHASED, HeroicNxShop.buyPackage(chr, EtcData.getCommodityItem(PACKAGE_SN)));
            assertEquals(500, chr.getAccount().getNxPrepaid());
            assertEquals(500, dbNx());
            var locker = chr.getAccount().getTrunk().getLocker();
            assertEquals(2, locker.size());
            assertEquals(FileTime.fromEpochMillis(NOW + 90 * DAY).getLongValue(),
                    locker.get(0).getItem().getDateExpire().getLongValue());
            assertEquals(FileTime.MAX_TIME().getLongValue(), locker.get(1).getItem().getDateExpire().getLongValue());
            assertEquals(2, db.scalar("SELECT COUNT(*) FROM heroic_cash_purchase_items"));
            assertEquals(1, db.scalar("SELECT COUNT(*) FROM heroic_cash_purchases WHERE commodity_sn=" + PACKAGE_SN));
        } finally {
            restore.run();
        }
    }

    @Test public void limitedPackageSellsOncePerUser() throws Exception {
        Runnable restore = seedPackage(1);
        try {
            var chr = player(20000, 0);
            var pack = EtcData.getCommodityItem(PACKAGE_SN);
            assertEquals(PURCHASED, HeroicNxShop.buyPackage(chr, pack));
            assertEquals(LIMIT_REACHED, HeroicNxShop.buyPackage(chr, pack));
            assertEquals(13500, chr.getAccount().getNxPrepaid());
            var limit = new InPacket(HeroicNxShop.limitInfo(chr, PACKAGE_SN, 2).getData());
            limit.decodeShort();
            assertEquals(PACKAGE_SN, limit.decodeInt());
            assertEquals(2, limit.decodeInt());
            assertEquals("Bought", 1, limit.decodeInt());
            assertNull("Only the offer's own limit type is answered", HeroicNxShop.limitInfo(chr, PACKAGE_SN, 3));
        } finally {
            restore.run();
        }
    }

    @Test public void packageDoneListsTheItems() throws Exception {
        Runnable restore = seedPackage(0);
        try {
            var chr = player(7000, 0);
            HeroicNxShop.buyPackage(chr, EtcData.getCommodityItem(PACKAGE_SN));
            var done = new InPacket(CCashShop.buyPackageDone(chr.getAccount().getTrunk().getLocker()).getData());
            assertEquals(OutHeader.CASH_SHOP_CASH_ITEM_RESULT.getValue(), done.decodeShort());
            assertEquals(80, done.decodeByte());
            assertEquals(2, done.decodeByte());
        } finally {
            restore.run();
        }
    }

    @Test public void nxPetStartsWithItsPetLife() throws Exception {
        int petId = 5000000;
        var info = new PetInfo();
        info.setItemID(petId);
        info.setInvType(InvType.CASH);
        info.setCash(true);
        info.setLife(90);
        PetInfo previousPet = ItemData.pets.put(petId, info);
        try {
            var chr = player(4900, 0);
            var pet = offer(4900, 0, 30);
            pet.setItemId(petId);
            assertEquals(PURCHASED, HeroicNxShop.buy(chr, pet, false));
            var bought = (PetItem) chr.getAccount().getTrunk().getLocker().get(0).getItem();
            assertEquals("90 days of pet life from the purchase", FileTime.fromEpochMillis(NOW + 90 * DAY).getLongValue(),
                    bought.getDateDead().getLongValue());
            assertEquals("No Period: the pet item itself doesn't expire", FileTime.MAX_TIME().getLongValue(),
                    bought.getDateExpire().getLongValue());
        } finally {
            if (previousPet == null) {
                ItemData.pets.remove(petId);
            } else {
                ItemData.pets.put(petId, previousPet);
            }
        }
    }

    @Test public void shortBalancesOrNoRpShareChargeNothing() throws Exception {
        var chr = player(500, 0);
        points(1000);
        assertEquals(INSUFFICIENT_NX, HeroicNxShop.buy(chr, offer(1000, 90, 30), false));
        assertEquals("No RP share on this offer", INVALID_OFFER, HeroicNxShop.buy(chr, offer(1000, 90, 0), true));
        var poor = player(900, 0);
        db.sql("DELETE FROM heroic_rp_lots WHERE user_id=90009");
        points(299);
        assertEquals(INSUFFICIENT_POINTS, HeroicNxShop.buy(poor, offer(1000, 90, 30), true));
        assertEquals(900, poor.getAccount().getNxPrepaid());
        assertEquals(0, dbNx());
        assertEquals(299, RewardPointWallet.snapshot(poor).spendable());
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM heroic_cash_purchases"));
        assertTrue(poor.getAccount().getTrunk().getLocker().isEmpty());
    }
}
