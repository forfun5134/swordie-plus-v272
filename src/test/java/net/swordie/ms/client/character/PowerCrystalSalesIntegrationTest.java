package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.life.ShopModule;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.NpcShopItem;
import net.swordie.orm.dao.ItemDao;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.PowerCrystalSales.Result.*;

public class PowerCrystalSalesIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private static final AtomicLong IDS=new AtomicLong(9_040_100);
    @Before public void setup()throws Exception{
        db.migrate("V156_Server_Features.sql","V254_Heroic_Economic_Transactions.sql","V257_Heroic_Crystal_Sales.sql");
        db.sql("DELETE FROM heroic_crystal_sales","DELETE FROM heroic_crystal_world","DELETE FROM heroic_crystal_weeklies",
            "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'crystals:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'crystals:%'");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_CRYSTAL_MULTIPLIER,5,
                ServerFeatures.Feature.CRYSTAL_TOP_PRICE,0));
        IDS.accumulateAndGet(db.scalar("SELECT COALESCE(MAX(id),0)+100 FROM items"),Math::max);
    }
    @After public void restore()throws Exception{
        FeatureOverrides.clear();ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());
    }
    private Char player(int id)throws Exception{return player(id,WorldType.Reboot);}
    private Char player(int id,WorldType type)throws Exception{
        var chr=db.player(id,90401,90004,type);int inv=id*10+4;
        db.sql("DELETE FROM items WHERE inventoryid="+inv,"REPLACE INTO inventories(id,type,slots) VALUES("+inv+",4,96)","UPDATE characters SET etcinventory="+inv+" WHERE id="+id);
        chr.getEtcInventory().setId(inv);chr.getEtcInventory().setSlots(96);return chr;
    }
    private Item crystal(Char chr,int itemId,int boss,long price)throws Exception{
        var item=new Item(itemId,1,-1,FileTime.MAX_TIME(),InvType.ETC,false,Item.Type.ITEM);item.setQuantity(1);item.setId(IDS.incrementAndGet());item.setInit(true);
        item.setPowerCrystalInfo(new PowerCrystal(boss,1,price));chr.getEtcInventory().addItem(item);
        var q=new ItemDao().snapshotForTransaction(item);
        try(var c=db.open()){assertEquals(1,EconomicTransaction.update(c,q.getQuery(),q.getArgs()));}
        item.setInit(false);item.setLastSavedHash();return item;
    }
    private void fourteen(Char chr)throws Exception{for(int i=0;i<14;i++)assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210029,20)));}
    @Test public void dailyAndMonthlyAfterFourteenAndReplacementPaysDifference()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);fourteen(chr);long before=chr.getMoney();
        assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001886,9210000,2)));
        assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210041,200)));
        assertEquals(LIMIT_REACHED,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210029,20)));
        assertEquals(REPLACED,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210030,30)));
        assertEquals(before+1060,chr.getMoney());assertEquals(16,db.scalar("SELECT sold FROM heroic_crystal_world"));
        assertEquals(14,db.scalar("SELECT COUNT(*) FROM heroic_crystal_weeklies"));
        assertEquals(17,db.scalar("SELECT COUNT(*) FROM heroic_crystal_sales"));
    }
    @Test public void exactOwnershipCapAndReplayProtectItem()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);var item=crystal(chr,4001886,9210000,20);long before=chr.getMoney();
        var fake=item.deepCopy();fake.setId(item.getId());fake.setInventory(chr.getEtcInventory());
        assertEquals(INVALID_ITEM,PowerCrystalSales.sell(chr,fake));assertEquals(before,chr.getMoney());
        chr.getAvatarData().getCharacterStat().setMoney(GameConstants.MAX_MONEY);
        assertEquals(MESO_CAP,PowerCrystalSales.sell(chr,item));assertEquals(1,db.scalar("SELECT COUNT(*) FROM items WHERE id="+item.getId()));
        chr.getAvatarData().getCharacterStat().setMoney(before);assertEquals(SOLD,PowerCrystalSales.sell(chr,item));
        assertEquals(INVALID_ITEM,PowerCrystalSales.sell(chr,item));assertEquals(before+100,chr.getMoney());
        assertTrue(chr.getBuyBack().isEmpty());
    }
    private EconomicTransaction fault(boolean commit){
        return new EconomicTransaction(()->{
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                if(!commit && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE characterstats SET money"))throw new SQLException("Injected failure after item debit");
                try{Object result=m.invoke(real,args);if(commit && m.getName().equals("commit"))throw new SQLException("Lost commit acknowledgment");return result;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
    }
    @Test public void rollbackThenLostAcknowledgmentCannotDoublePay()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);var item=crystal(chr,4001886,9210000,20);long before=chr.getMoney();
        assertEquals(RETRY,PowerCrystalSales.sell(chr,item,fault(false)));assertEquals(before,chr.getMoney());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM items WHERE id="+item.getId()));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_crystal_sales"));
        assertEquals(SOLD,PowerCrystalSales.sell(chr,item,fault(true)));assertEquals(before+100,chr.getMoney());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_crystal_sales"));assertEquals(INVALID_ITEM,PowerCrystalSales.sell(chr,item));
    }
    @Test public void twoCharactersRaceForFinalWorldSlot()throws Exception{
        GameDataAssume.wz();
        var alice=player(90401);var bob=player(90402);var a=crystal(alice,4001886,9210000,20);var b=crystal(bob,4001886,9210000,20);
        db.sql("INSERT INTO heroic_crystal_world VALUES(90004,1,'"+ResetClock.weekStart(DayOfWeek.THURSDAY)+"',179)");
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            var x=pool.submit(()->{start.await();return PowerCrystalSales.sell(alice,a);});var y=pool.submit(()->{start.await();return PowerCrystalSales.sell(bob,b);});start.countDown();
            assertEquals(Set.of(SOLD,LIMIT_REACHED),Set.of(x.get(10,TimeUnit.SECONDS),y.get(10,TimeUnit.SECONDS)));
            assertEquals(180,db.scalar("SELECT sold FROM heroic_crystal_world"));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_crystal_sales"));
        }finally{pool.shutdownNow();}
    }
    @Test public void resetAndNewCharacterObjectSeeDurableCounts()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);fourteen(chr);
        assertEquals(0,PowerCrystalSales.remainingWeekly(player(90401)));
        long reset=ResetClock.startOfDay(ResetClock.weekStart(DayOfWeek.THURSDAY).plusWeeks(1));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(reset),ZoneOffset.UTC));
        assertEquals(14,PowerCrystalSales.remainingWeekly(chr));assertEquals(180,PowerCrystalSales.remainingWorld(chr));
    }
    @Test public void collectorAdapterAllowsDailyAfterFourteenAndLeavesWeeklyCount()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);fourteen(chr);var daily=crystal(chr,4001886,9210000,20);
        assertTrue(ShopModule.sellPowerCrystalToCollector(chr,daily));
        assertEquals(15,db.scalar("SELECT sold FROM heroic_crystal_world"));
        assertEquals(0,PowerCrystalSales.remainingWeekly(chr));
    }
    @Test public void nativeShopSaleHasNoCrystalBuybackAndUpdatesDatabase()throws Exception{
        var chr=player(90401);var item=crystal(chr,4001886,9210000,20);long before=chr.getMoney();
        var prior=ItemData.getItems().get(4001886);
        var info=new ItemInfo();info.setItemId(4001886);info.setInvType(InvType.ETC);info.setSlotMax(1);ItemData.addItemInfo(info);
        try{
            var bytes=java.nio.ByteBuffer.allocate(10).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort((short)item.getBagIndex()).putInt(item.getItemId()).putInt(1).array();
            ShopModule.handleShopSell(chr,new InPacket(bytes),new NpcShopDlg());
            assertTrue(chr.getBuyBack().isEmpty());assertEquals(before+100,db.scalar("SELECT money FROM characterstats WHERE id=90401"));
            assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_crystal_sales"));
        }finally{if(prior==null)ItemData.getItems().remove(4001886);else ItemData.addItemInfo(prior);}
    }
    @Test public void sameItemConcurrentSaleAndFreshPickupCanOnlyPayOnce()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);var item=crystal(chr,4001886,9210000,20);
        // Model a real pickup that has not yet reached autosave.
        db.sql("DELETE FROM items WHERE id="+item.getId());item.setInit(true);item.setForceSaveNextFlush(true);
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            var a=pool.submit(()->{start.await();return PowerCrystalSales.sell(chr,item);});var b=pool.submit(()->{start.await();return PowerCrystalSales.sell(chr,item);});start.countDown();
            assertEquals(Set.of(SOLD,INVALID_ITEM),Set.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS)));
            assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_crystal_sales"));assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE id="+item.getId()));
        }finally{pool.shutdownNow();}
    }
    @Test public void bulkSkipsLimitedWeekliesButSellsDailyAndReportsExactDelta()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);fourteen(chr);
        crystal(chr,4001928,9210029,20);crystal(chr,4001928,9210030,30);crystal(chr,4001886,9210000,2);
        var result=PowerCrystalSales.sellAll(chr);
        assertEquals(2,result.sold());assertEquals(60,result.mesos());assertFalse(result.retry());
        assertEquals(1,chr.getEtcInventory().getItems().size());assertEquals(15,db.scalar("SELECT sold FROM heroic_crystal_world"));
        PowerCrystalSales.sync(chr);
        assertEquals("165",chr.getQuestManager().getQuestById(QuestConstants.POWER_CRYSTAL_QUEST).getProperty("count"));
    }
    /** Interactive worlds use the same GMS rule: only weekly bosses use the 14 character slots. */
    @Test public void interactiveWorldsCountOnlyWeekliesAndReplaceLikeHeroic()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401,WorldType.Normal);fourteen(chr);long before=chr.getMoney();
        assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001886,9210000,2)));
        assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210041,200)));
        assertEquals(LIMIT_REACHED,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210029,20)));
        assertEquals(REPLACED,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210030,30)));
        assertEquals(before+212,chr.getMoney());assertEquals(14,db.scalar("SELECT COUNT(*) FROM heroic_crystal_weeklies"));
    }
    /** An Interactive world's Collector keeps its account and character allowance; no Heroic receipt is written. */
    @Test public void interactiveCollectorSaleKeepsTheAccountAllowance()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401,WorldType.Normal);
        assertTrue(ShopModule.sellPowerCrystalToCollector(chr,crystal(chr,4001928,9210029,20)));
        assertEquals(13,ShopModule.getPowerCrystalSaleLimit(chr));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_crystal_sales"));
    }
    /** The v271 Collector reads the world allowance from 501619 and the weekly cap and sold values from 101990. */
    @Test public void clientRecordsCarryWorldAllowanceWeeklyCapAndSoldWeeklyValues()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);
        assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210029,20)));
        assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001928,9210030,30)));
        assertEquals(SOLD,PowerCrystalSales.sell(chr,crystal(chr,4001886,9210000,2)));
        PowerCrystalSales.sync(chr);
        var world=chr.getQuestManager().getQuestById(501619);
        assertNotNull("world allowance record",world);
        assertEquals("177",world.getProperty("count"));assertEquals("180",world.getProperty("max"));
        var weekly=chr.getQuestManager().getQuestById(101990);
        assertNotNull("weekly record",weekly);
        assertEquals("14",weekly.getProperty("max"));
        assertEquals(Set.of("100","150"),Set.of(weekly.getProperty("data").split("\\|")));
    }
    @Test public void oldBuybackCannotReintroduceCrystal()throws Exception{
        var chr=player(90401);var item=crystal(chr,4001886,9210000,20);long before=chr.getMoney();
        var offer=new NpcShopItem();offer.setItemID(item.getItemId());offer.setItem(item.deepCopy());offer.setBuyBack(true);offer.setPrice(100);offer.setQuantity((short)1);chr.getBuyBack().add(offer);
        var bytes=java.nio.ByteBuffer.allocate(10).order(java.nio.ByteOrder.LITTLE_ENDIAN).putShort((short)0).putInt(item.getItemId()).putInt(1).array();
        ShopModule.handleShopBuy(chr,new InPacket(bytes),new NpcShopDlg());
        assertEquals(before,chr.getMoney());assertEquals(1,chr.getEtcInventory().getItems().size());assertEquals(1,chr.getBuyBack().size());
    }
    @Test public void allocatorRestartCannotReuseASoldCrystalIdentity()throws Exception{
        GameDataAssume.wz();
        var chr=player(90401);var item=crystal(chr,4001886,9210000,20);assertEquals(SOLD,PowerCrystalSales.sell(chr,item));
        var next=new Item();new net.swordie.ms.connection.db.IdAssigner<Item>(Item.class).assignId(next);
        assertTrue("Consumed crystal receipts reserve their item identity after restart",next.getId()>item.getId());
    }
}
