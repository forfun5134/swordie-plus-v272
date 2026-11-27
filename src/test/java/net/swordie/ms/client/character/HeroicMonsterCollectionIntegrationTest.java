package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.handlers.user.UserHandler;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class HeroicMonsterCollectionIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private final Map<Integer,ItemInfo> previous=new HashMap<>();
    private static final long NOW=Instant.parse("2026-11-01T08:30:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),java.util.Map.of());
        db.migrate("V254_Heroic_Economic_Transactions.sql","V269_Heroic_Monster_Collection.sql","V271_Heroic_Collection_Daily_Rewards.sql");
        db.sql("DELETE FROM heroic_collection_daily_rewards");
        db.sql("DELETE FROM heroic_collection_box_states","DELETE FROM heroic_collection_rolls","DELETE FROM heroic_collection_runs","DELETE FROM heroic_collection_claims","DELETE FROM heroic_collection_mobs","DELETE FROM heroic_collection_accounts",
            "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'collection:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'collection:%'");
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for(int id:new int[]{2434929,2434930,2434931,2434932,2434933,2434934,2434935,2434936,2434964,2434941,2434942,2434943,2434958,2434959,2434971,2435366,2435367,2435368,2436577,2437618,2437619}){
            var info=new ItemInfo();info.setItemId(id);info.setInvType(InvType.CONSUME);info.setSlotMax(1);previous.put(id,ItemData.items.put(id,info));
        }time(NOW);
        for(var row:DataTable.read("heroic-collection-rewards").rows()){
            int id=row.i("item_id");if(id==0 || previous.containsKey(id))continue;
            var info=new ItemInfo();info.setItemId(id);info.setInvType(id/1000000==4?InvType.ETC:InvType.CONSUME);info.setSlotMax(9999);previous.put(id,ItemData.items.put(id,info));
        }
    }
    @After public void restore(){FeatureOverrides.clear();previous.forEach((id,value)->{if(value==null)ItemData.items.remove(id);else ItemData.items.put(id,value);});ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private void time(long now){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(now),ZoneOffset.UTC));}
    private Char player(int id,int account)throws Exception {
        var chr=db.player(id,account,92300,WorldType.Reboot);var mc=new MonsterCollection();mc.setId(account);mc.setMobs(new HashSet<>());chr.getAccount().setMonsterCollection(mc);
        db.sql("REPLACE INTO monster_collections(id) VALUES("+account+")","UPDATE accounts SET monstercollectionid="+account+" WHERE id="+account,
            "DELETE FROM monster_collection_mobs WHERE collectionid="+account,"DELETE FROM monster_collection_rewards WHERE collectionid="+account,"DELETE FROM monster_collection_explorations WHERE collectionid="+account,
            "DELETE FROM items WHERE inventoryid="+id,"REPLACE INTO inventories(id,type,slots) VALUES("+id+",2,24)","UPDATE characters SET consumeinventory="+id+" WHERE id="+id);
        chr.getConsumeInventory().setId(id);chr.getConsumeInventory().setSlots(24);return chr;
    }
    private void collect(Char chr,int region,int page,int group){for(int mob:HeroicMonsterCollectionCatalog.get(region,page,group).required())assertTrue(HeroicMonsterCollection.register(chr,mob));}
    @Test public void rowAndPageRequireDurableOwnedProgressAndCannotRepeat()throws Exception {
        var chr=player(92301,92301);
        assertEquals(HeroicMonsterCollection.Result.INCOMPLETE,HeroicMonsterCollection.claim(chr,0,9,0,0,0));
        collect(chr,9,0,-1);
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,1,9,0,0,0));
        assertEquals(HeroicMonsterCollection.Result.ALREADY_CLAIMED,HeroicMonsterCollection.claim(chr,1,9,0,0,0));
        assertEquals(1,chr.getConsumeInventory().getQuantity(2434964));
        assertTrue(chr.getConsumeInventory().getItemByItemID(2434964).getDateExpire().isMaxTime());
        chr.getAccount().getMonsterCollection().setMobs(new HashSet<>());HeroicMonsterCollection.sync(chr);
        assertTrue(chr.getAccount().getMonsterCollection().getMobs().contains(8200001));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_claims"));
        assertEquals(0,db.scalar("SELECT COALESCE(SUM(claims),0) FROM heroic_collection_daily_rewards"));
    }
    @Test public void fullInventoryRetainsRowClaimAndConcurrentCharactersOnlyGrantOnce()throws Exception {
        var a=player(92301,92301);var b=player(92302,92301);collect(a,0,0,0);a.getConsumeInventory().setSlots(0);
        assertEquals(HeroicMonsterCollection.Result.FULL_INVENTORY,HeroicMonsterCollection.claim(a,0,0,0,0,0));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_claims"));a.getConsumeInventory().setSlots(24);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{var x=pool.submit(()->{go.await();return HeroicMonsterCollection.claim(a,0,0,0,0,0);});var y=pool.submit(()->{go.await();return HeroicMonsterCollection.claim(b,0,0,0,0,0);});go.countDown();
            assertEquals(Set.of(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.Result.ALREADY_CLAIMED),Set.of(x.get(10,TimeUnit.SECONDS),y.get(10,TimeUnit.SECONDS)));
        }finally{pool.shutdownNow();}
        assertEquals(1,a.getConsumeInventory().getQuantity(2434929)+b.getConsumeInventory().getQuantity(2434929));
    }
    @Test public void legacyProgressImportsOnceAndStaleLegacySavesCannotEraseIt()throws Exception {
        var chr=player(92301,92301);db.sql("INSERT INTO monster_collection_mobs(collectionid,mobid) VALUES(92301,8200001)");HeroicMonsterCollection.sync(chr);
        db.sql("DELETE FROM monster_collection_mobs WHERE collectionid=92301");HeroicMonsterCollection.sync(chr);
        assertTrue(chr.getAccount().getMonsterCollection().getMobs().contains(8200001));
        assertFalse(HeroicMonsterCollection.register(chr,9100049));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
    }
    @Test public void forgedOwnerInteractiveAndUnknownRequestDoNotGrant()throws Exception {
        var chr=player(92301,92301);collect(chr,0,0,0);var home=chr.getAccount();
        var elsewhere=new Account(home.getId(),WorldId.Broa.getVal());elsewhere.setMonsterCollection(home.getMonsterCollection());chr.setAccount(elsewhere);
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.claim(chr,0,0,0,0,0));chr.setAccount(home);
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.claim(chr,99,0,0,0,0));
        chr.setUserId(999);assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.claim(chr,0,0,0,0,0));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_claims"));
    }
    private EconomicTransaction fault(boolean committed){return new EconomicTransaction(()->{
        java.sql.Connection real=db.open();return (java.sql.Connection)java.lang.reflect.Proxy.newProxyInstance(java.sql.Connection.class.getClassLoader(),new Class[]{java.sql.Connection.class},(p,m,args)->{
            if(!committed && m.getName().equals("prepareStatement") && args[0].toString().startsWith("INSERT INTO heroic_economic_receipts"))throw new java.sql.SQLException("rollback");
            try{var v=m.invoke(real,args);if(committed && m.getName().equals("commit"))throw new java.sql.SQLException("lost acknowledgement");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void failedCommitPublishesNothingAndLostAcknowledgementReconcilesClaim()throws Exception {
        var chr=player(92301,92301);collect(chr,0,0,0);
        assertEquals(HeroicMonsterCollection.Result.RETRY,HeroicMonsterCollection.claim(chr,0,0,0,0,0,fault(false)));
        assertEquals(0,chr.getConsumeInventory().getQuantity(2434929));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_claims"));
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,0,0,0,0,0,fault(true)));
        assertEquals(1,chr.getConsumeInventory().getQuantity(2434929));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_claims"));
    }
    @Test public void explorationRequiresCompletedRowAndKeepsItsTimerAcrossReconnectAndDst()throws Exception {
        var chr=player(92301,92301);
        assertEquals(HeroicMonsterCollection.Result.INCOMPLETE,HeroicMonsterCollection.start(chr,0,0,0));collect(chr,0,0,0);
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));
        assertEquals(HeroicMonsterCollection.Result.ALREADY_CLAIMED,HeroicMonsterCollection.start(chr,0,0,0));
        assertEquals(NOW+3_600_000,db.scalar("SELECT ends_at FROM heroic_collection_runs"));HeroicMonsterCollection.sync(chr);
        assertEquals(1,chr.getAccount().getMonsterCollection().getMonsterCollectionExplorations().size());
        assertEquals(HeroicMonsterCollection.Result.NOT_READY,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.claim(chr,4,0,0,0,24));
    }
    @Test public void explorationUnlocksAt200ButRowRewardsRemainAvailableBelow200()throws Exception {
        var chr=player(92301,92301);collect(chr,0,0,0);
        chr.getAvatarData().getCharacterStat().setLevel(33);
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,0,0,0,0,0));
        chr.getAvatarData().getCharacterStat().setLevel(199);
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.start(chr,0,0,0));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));
        chr.getAvatarData().getCharacterStat().setLevel(200);
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));
    }
    @Test public void below200CannotClaimAnExplorationStartedByAnEligibleCharacter()throws Exception {
        var chr=player(92301,92301);etc(chr);collect(chr,0,0,0);
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));time(NOW+3600000);
        chr.getAvatarData().getCharacterStat().setLevel(199);
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_rolls"));
        chr.getAvatarData().getCharacterStat().setLevel(200);
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
    }
    @Test public void fullInventoryFreezesExplorationRewardThenDeliversAllThreeItemsOnce()throws Exception {
        var chr=player(92301,92301);etc(chr);collect(chr,0,0,0);assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));time(NOW+3600000);
        chr.getConsumeInventory().setSlots(0);assertEquals(HeroicMonsterCollection.Result.FULL_INVENTORY,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
        assertEquals(0,db.scalar("SELECT COALESCE(SUM(claims),0) FROM heroic_collection_daily_rewards"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_rolls WHERE claimed=FALSE"));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));
        chr.getConsumeInventory().setSlots(24);assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
        assertEquals(1,db.scalar("SELECT SUM(claims) FROM heroic_collection_daily_rewards"));
        assertEquals(1,chr.getConsumeInventory().getQuantity(2434933));assertEquals(5200000,chr.getMoney());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_rolls WHERE claimed=TRUE"));
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));
    }
    private void etc(Char chr)throws Exception {
        int id=chr.getId()*10+4;db.sql("DELETE FROM items WHERE inventoryid="+id,"REPLACE INTO inventories(id,type,slots) VALUES("+id+",4,24)","UPDATE characters SET etcinventory="+id+" WHERE id="+chr.getId());
        chr.getEtcInventory().setId(id);chr.getEtcInventory().setSlots(24);
    }
    private String dailyRecord(io.netty.channel.embedded.EmbeddedChannel channel){
        String value=null;net.swordie.ms.connection.Packet packet;
        while((packet=channel.readOutbound())!=null){
            var in=new InPacket(packet.getData());
            if(in.decodeShort()==OutHeader.MESSAGE.getValue()
                    && in.decodeByte()==14 && in.decodeInt()==762)value=in.decodeString();
        }
        return value;
    }
    @Test public void successfulExplorationPublishesDailyCountAndReconnectRestoresIt()throws Exception {
        var chr=player(92301,92301);etc(chr);collect(chr,0,0,0);
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));time(NOW+3600000);
        var channel=new io.netty.channel.embedded.EmbeddedChannel();
        var client=new Client(channel,new byte[4],new byte[4]);chr.setClient(client);client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());client.setFieldTestGate(true);
        try{
            assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
            assertEquals("date=20261101;count=1",dailyRecord(channel));
            HeroicMonsterCollection.sync(chr);
            assertEquals("date=20261101;count=1",dailyRecord(channel));
        }finally{channel.finishAndReleaseAll();}
    }
    private void ready(Char chr)throws Exception {
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));
        db.sql("UPDATE heroic_collection_runs SET ends_at=0 WHERE account_id="+chr.getAccount().getId());
    }
    @Test public void tenClaimsAreSharedAcrossCharactersAndWorldAccountsThenResetNextDay()throws Exception {
        var a=player(92301,92301);etc(a);collect(a,0,0,0);a.getConsumeInventory().setSlots(128);
        for(int i=0;i<10;i++){ready(a);assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(a,4,0,0,0,0));}
        var b=player(92302,92302);etc(b);collect(b,0,0,0);ready(b);
        assertEquals("The login account shares ten claims, even with another world-account",HeroicMonsterCollection.Result.DAILY_LIMIT,HeroicMonsterCollection.claim(b,4,0,0,0,0));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs WHERE account_id=92302"));
        assertEquals(0,b.getConsumeInventory().getQuantity(2434933));
        // DST fall-back is the same day; the allowance resets at configured local midnight.
        time(Instant.parse("2026-11-02T07:59:59Z").toEpochMilli());
        assertNotEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(b,4,0,0,0,0));
        time(Instant.parse("2026-11-02T08:00:00Z").toEpochMilli());
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(b,4,0,0,0,0));
    }
    @Test public void explorationRollbackAndLostAcknowledgementKeepAllowanceAtomic()throws Exception {
        var chr=player(92301,92301);etc(chr);collect(chr,0,0,0);ready(chr);
        assertEquals(HeroicMonsterCollection.Result.RETRY,HeroicMonsterCollection.claim(chr,4,0,0,0,0,fault(false)));
        assertEquals(0,db.scalar("SELECT COALESCE(SUM(claims),0) FROM heroic_collection_daily_rewards"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));
        assertEquals(0,chr.getConsumeInventory().getQuantity(2434933));
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,4,0,0,0,0,fault(true)));
        assertEquals(1,db.scalar("SELECT SUM(claims) FROM heroic_collection_daily_rewards"));
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
        assertEquals(1,db.scalar("SELECT SUM(claims) FROM heroic_collection_daily_rewards"));
    }
    @Test public void competingWorldAccountsCannotBothUseTheLastDailyReward()throws Exception {
        var a=player(92301,92301);etc(a);collect(a,0,0,0);ready(a);
        var b=player(92302,92302);etc(b);collect(b,0,0,0);ready(b);
        db.sql("INSERT INTO heroic_collection_daily_rewards(user_id,game_day,claims) VALUES(92300,'20261101',9)");
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{
            var x=pool.submit(()->{go.await();return HeroicMonsterCollection.claim(a,4,0,0,0,0);});
            var y=pool.submit(()->{go.await();return HeroicMonsterCollection.claim(b,4,0,0,0,0);});go.countDown();
            assertEquals(Set.of(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.Result.DAILY_LIMIT),Set.of(x.get(10,TimeUnit.SECONDS),y.get(10,TimeUnit.SECONDS)));
        }finally{pool.shutdownNow();}
        assertEquals(10,db.scalar("SELECT SUM(claims) FROM heroic_collection_daily_rewards"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_rolls WHERE claimed=TRUE"));
        // A different login account has an independent allowance.
        var c=player(92303,92303);c.setUserId(92304);db.sql("SET FOREIGN_KEY_CHECKS=0","UPDATE accounts SET userid=92304 WHERE id=92303","UPDATE characters SET userid=92304 WHERE id=92303","SET FOREIGN_KEY_CHECKS=1");
        etc(c);collect(c,0,0,0);ready(c);
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(c,4,0,0,0,0));
    }
    @Test public void boxConsumptionAndAllRewardsAreAtomicAndPacketReplayCannotOpenTheNextBox()throws Exception {
        var chr=player(92301,92301);etc(chr);collect(chr,0,0,0);assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,0,0,0,0,0));
        var box=chr.getConsumeInventory().getItemByItemID(2434929);int slot=box.getBagIndex();
        var old=ServerRates.get(ServerRates.Rate.MESO);ServerRates.putActive(ServerRates.Rate.MESO,2);
        try{
            assertEquals(HeroicMonsterCollection.Result.RETRY,HeroicMonsterCollection.openBox(chr,slot,12,fault(false)));
            assertEquals(1,box.getQuantity());assertEquals(0,chr.getConsumeInventory().getQuantity(2434933));
            assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.openBox(chr,slot,12,fault(true)));
            assertEquals(0,chr.getConsumeInventory().getQuantity(2434929));assertEquals(1,chr.getConsumeInventory().getQuantity(2434933));
            assertTrue(Set.of(5270000L,5280000L,5290000L).contains(chr.getMoney()));
            assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_rolls WHERE claimed=TRUE"));
            assertEquals(chr.getConsumeInventory().getItems().size(),chr.getConsumeInventory().getItems().stream().map(Item::getBagIndex).distinct().count());
            assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.openBox(chr,slot,12));
        }finally{ServerRates.putActive(ServerRates.Rate.MESO,old);}
    }
    @Test public void nativeButtonsRoutePageClaimsAndExplorationToDurableAuthority()throws Exception {
        var chr=player(92301,92301);collect(chr,9,0,-1);
        var p=new OutPacket();for(int v:new int[]{1,9,0,0,0})p.encodeInt(v);
        UserHandler.handleMonsterCollectionCompleteRewardReq(chr,new InPacket(p.getData()));
        assertEquals(1,chr.getConsumeInventory().getQuantity(2434964));
        var e=new OutPacket();for(int v:new int[]{9,0,0})e.encodeInt(v);
        UserHandler.handleMonsterCollectionExploreReq(chr,new InPacket(e.getData()));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));
    }
    @Test public void boxRollStaysFixedOnFullInventoryAndTickReplayDoesNotConsumeAnotherFromStack()throws Exception {
        var chr=player(92301,92301);etc(chr);collect(chr,0,0,0);assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,0,0,0,0,0));
        var box=chr.getConsumeInventory().getItemByItemID(2434929);box.setQuantity(2);chr.getConsumeInventory().setSlots(1);
        assertEquals(HeroicMonsterCollection.Result.FULL_INVENTORY,HeroicMonsterCollection.openBox(chr,1,1));
        long before=chr.getMoney();String saved;
        try(var c=db.open();var s=c.createStatement();var r=s.executeQuery("SELECT payload FROM heroic_collection_rolls")){r.next();saved=r.getString(1);}
        var bundle=HeroicCollectionRewards.decode(saved);var old=ServerRates.get(ServerRates.Rate.MESO);
        try{
            ServerRates.putActive(ServerRates.Rate.MESO,100);chr.getConsumeInventory().setSlots(24);
            var client=new Client(null,new byte[4],new byte[4]);client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());
            for(int n=0;n<2;n++){var p=new OutPacket();p.encodeInt(2);p.encodeShort(1);p.encodeInt(2434929);p.encodeInt(99);
                ItemHandler.handleUserScriptItemUseRequest(client,new InPacket(p.getData()));}
            assertEquals(1,box.getQuantity());assertEquals(1,chr.getConsumeInventory().getQuantity(2434933));assertEquals(before+bundle.mesos(),chr.getMoney());
            assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_rolls WHERE claimed=TRUE"));
        }finally{ServerRates.putActive(ServerRates.Rate.MESO,old);}
    }
    @Test public void consumedBoxSerialSurvivesRestartAllocator()throws Exception {
        db.sql("INSERT INTO heroic_collection_box_states(item_serial,account_id) VALUES(876543210123,92301)");
        Item.setIdAssigner(new IdAssigner<>(Item.class));var item=ItemData.getItemDeepCopy(2434929);item.assignId();assertTrue(item.getId()>876543210123L);
    }
    @Test public void hydrationRestoresOwnedLegacyTimerBeforeCharacterEncoding()throws Exception {
        var chr=player(92301,92301);
        db.sql("INSERT INTO monster_collection_explorations(collectionid,collectionkey,monsterkey,position,endDate) VALUES(92301,0,'0:0:0:0',20,'2030-01-01 00:00:00')");
        var fresh=new MonsterCollection();fresh.setId(92301);chr.getAccount().setMonsterCollection(fresh);HeroicMonsterCollection.hydrate(chr);
        assertTrue(fresh.isHeroicAuthority());assertEquals(1,fresh.getMonsterCollectionExplorations().size());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));
        HeroicMonsterCollection.hydrate(chr);assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_runs"));
    }
    @Test public void collectionSlotsRemainLimitedUntilTheSharedThreshold()throws Exception {
        var chr=player(92301,92301);for(int group=0;group<3;group++)collect(chr,0,0,group);
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,1));
        assertEquals(HeroicMonsterCollection.Result.NO_SLOTS,HeroicMonsterCollection.start(chr,0,0,2));
        var ids=new HashSet<Integer>();for(var row:HeroicMonsterCollectionCatalog.all())ids.addAll(row.required());
        try(var c=db.open();var s=c.prepareStatement("INSERT IGNORE INTO heroic_collection_mobs(account_id,mob_id) VALUES(92301,?)")){for(int id:ids.stream().limit(150).toList()){s.setInt(1,id);s.executeUpdate();}}
        assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,2));
    }
    @Test public void uncertainCommitQuarantinesWithoutPublishingAndReconnectCannotReplay()throws Exception {
        var chr=player(92301,92301);collect(chr,0,0,0);var opens=new java.util.concurrent.atomic.AtomicInteger();
        var tx=new EconomicTransaction(()->{
            if(opens.incrementAndGet()>1)throw new java.sql.SQLException("reconciliation unavailable");var real=db.open();
            return (java.sql.Connection)java.lang.reflect.Proxy.newProxyInstance(java.sql.Connection.class.getClassLoader(),new Class[]{java.sql.Connection.class},(p,m,args)->{
                try{var v=m.invoke(real,args);if(m.getName().equals("commit"))throw new java.sql.SQLException("lost ack");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        assertEquals(HeroicMonsterCollection.Result.RETRY,HeroicMonsterCollection.claim(chr,0,0,0,0,0,tx));assertTrue(CharacterMutation.isQuarantined(chr));
        assertEquals(0,chr.getConsumeInventory().getQuantity(2434929));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_claims"));
        var other=player(92302,92301);assertEquals(HeroicMonsterCollection.Result.ALREADY_CLAIMED,HeroicMonsterCollection.claim(other,0,0,0,0,0));
    }
    @Test public void otherTimedRewardsKeepTheirListedPeriodWhilePointCouponsStayPermanent()throws Exception {
        int id=2434579;var info=new ItemInfo();info.setItemId(id);info.setInvType(InvType.CONSUME);info.setSlotMax(1);previous.put(id,ItemData.items.put(id,info));
        var chr=player(92301,92301);collect(chr,0,1,-1);assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,1,0,1,0,0));
        assertEquals(NOW+6000*60_000L,chr.getConsumeInventory().getItemByItemID(id).getDateExpire().toMillis());
    }
    @Test public void bulkBloomOpeningStopsWhenAnotherBloomTakesTheSlot()throws Exception {
        var chr=player(92301,92301);var other=bloom(chr,2434942,2);
        var run=HeroicMonsterCollection.openBlooms(chr,1,2434943,2);
        assertEquals(0,run.opened());assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,run.stop());
        assertEquals(2,other.getQuantity());assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
        run=HeroicMonsterCollection.openBlooms(chr,1,2434942,1);
        assertEquals(1,run.opened());assertEquals(1,other.getQuantity());
    }
    private Item bloom(Char chr,int id,int quantity)throws Exception {
        ItemData.items.get(id).setSlotMax(100);
        CharacterMutation.LOCK.lock();
        try(var c=db.open()){
            c.setAutoCommit(false);
            var grant=HeroicItemReward.prepare(chr,id,quantity);grant.write(c);c.commit();grant.publish();
            return chr.getConsumeInventory().getItemByItemID(id);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    @Test public void bloomRollbackKeepsItemAndLostAcknowledgementCommitsCaptureAndDebitTogether()throws Exception {
        var chr=player(92301,92301);var item=bloom(chr,2434942,2);
        assertEquals(HeroicMonsterCollection.Result.RETRY,HeroicMonsterCollection.openBloom(chr,1,100,fault(false),bound->0));
        assertEquals(2,item.getQuantity());assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.openBloom(chr,1,100,fault(true),bound->0));
        assertEquals(1,item.getQuantity());assertEquals(1,db.scalar("SELECT quantity FROM items WHERE id="+item.getId()));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
        assertEquals(HeroicMonsterCollection.Result.ALREADY_CLAIMED,HeroicMonsterCollection.openBloom(chr,1,100));
        assertEquals(1,item.getQuantity());
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.openBloom(chr,1,101,new EconomicTransaction(db::open),bound->0));
        assertEquals(0,chr.getConsumeInventory().getQuantity(2434942));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
    }
    @Test public void nativeBloomRouteIgnoresQuantityAndCannotReplayIntoTheNextStackUnit()throws Exception {
        var chr=player(92301,92301);var item=bloom(chr,2434942,2);
        var client=new Client(null,new byte[4],new byte[4]);client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());
        for(int n=0;n<2;n++){
            var packet=new OutPacket();packet.encodeInt(200);packet.encodeShort(1);packet.encodeInt(2434942);packet.encodeInt(99);
            ItemHandler.handleUserScriptItemUseRequest(client,new InPacket(packet.getData()));
        }
        assertEquals(1,item.getQuantity());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
        assertEquals(1,db.scalar("SELECT quantity FROM items WHERE id="+item.getId()));
    }
    @Test public void fixedBloomDuplicatesKeepTheItemAndExpiredOrForgedItemsCannotCapture()throws Exception {
        var chr=player(92301,92301);var item=bloom(chr,2435366,2);
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.openBloom(chr,1,1));
        assertEquals(HeroicMonsterCollection.Result.ALREADY_CLAIMED,HeroicMonsterCollection.openBloom(chr,1,2));assertEquals(1,item.getQuantity());
        var expired=bloom(chr,2434942,1);expired.setDateExpire(FileTime.fromEpochMillis(NOW-1));
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.openBloom(chr,expired.getBagIndex(),3));
        expired.setDateExpire(FileTime.MAX_TIME());chr.setUserId(999);
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.openBloom(chr,expired.getBagIndex(),4));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));assertEquals(1,expired.getQuantity());
    }
    @Test public void mysteriousBloomKeepsChosenBoxWhenFullAndDeliversItOnce()throws Exception {
        var chr=player(92301,92301);var item=bloom(chr,2436577,2);chr.getConsumeInventory().setSlots(1);
        assertEquals(HeroicMonsterCollection.Result.FULL_INVENTORY,HeroicMonsterCollection.openBloom(chr,1,1,new EconomicTransaction(db::open),bound->0));
        assertEquals(2,item.getQuantity());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_rolls WHERE claimed=FALSE"));
        chr.getConsumeInventory().setSlots(24);
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.openBloom(chr,1,2,new EconomicTransaction(db::open),bound->{throw new AssertionError("Must retain selected box");}));
        assertEquals(1,item.getQuantity());assertEquals(1,chr.getConsumeInventory().getQuantity(2434932));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
    }
    @Test public void uncertainBloomCommitQuarantinesAndReconnectSeesBothDebitAndCapture()throws Exception {
        var chr=player(92301,92301);var item=bloom(chr,2434942,1);var opens=new java.util.concurrent.atomic.AtomicInteger();
        var tx=new EconomicTransaction(()->{
            if(opens.incrementAndGet()>1)throw new java.sql.SQLException("reconciliation unavailable");var real=db.open();
            return (java.sql.Connection)java.lang.reflect.Proxy.newProxyInstance(java.sql.Connection.class.getClassLoader(),new Class[]{java.sql.Connection.class},(p,m,args)->{
                try{var v=m.invoke(real,args);if(m.getName().equals("commit"))throw new java.sql.SQLException("lost ack");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        assertEquals(HeroicMonsterCollection.Result.RETRY,HeroicMonsterCollection.openBloom(chr,1,1,tx,bound->0));assertTrue(CharacterMutation.isQuarantined(chr));
        assertEquals(1,item.getQuantity());assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE id="+item.getId()));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_collection_mobs"));
        var other=player(92302,92301);HeroicMonsterCollection.hydrate(other);assertEquals(1,other.getAccount().getMonsterCollection().getMobs().size());
        assertEquals(HeroicMonsterCollection.Result.INELIGIBLE,HeroicMonsterCollection.openBloom(other,1,1));
    }
    @Test public void poisonFlowerCompletesItsRewardlessTutorialInTheSameCommit()throws Exception {
        var chr=player(92301,92301);bloom(chr,2434971,1);
        db.sql("DELETE FROM quests WHERE questmanager_id=92301","REPLACE INTO questmanagers(id) VALUES(92301)","UPDATE characters SET questmanager=92301 WHERE id=92301");
        chr.getQuestManager().setId(92301);
        var quest=new Quest(7269,QuestStatus.Started);
        chr.getQuestManager().getQuests().put(7269,quest);
        var record=new Quest(18822,QuestStatus.Started);record.setQrValue("other=keep;q7269=waiting");
        chr.getQuestManager().getQuests().put(18822,record);
        assertEquals(HeroicMonsterCollection.Result.RETRY,HeroicMonsterCollection.openBloom(chr,1,1,fault(false),bound->0));
        assertEquals(QuestStatus.Started,chr.getQuestManager().getQuestById(7269).getStatus());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM quests WHERE questmanager_id=92301"));
        assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.openBloom(chr,1,1,fault(true),bound->0));
        assertEquals(QuestStatus.Completed,chr.getQuestManager().getQuestById(7269).getStatus());
        assertEquals(QuestStatus.Completed.ordinal(),db.scalar("SELECT status FROM quests WHERE questmanager_id=92301 AND QRKey=7269"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM quests WHERE questmanager_id=92301 AND QRKey=18822 AND qrValue LIKE '%q7269=register%'"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM quests WHERE questmanager_id=92301 AND QRKey=18822 AND qrValue LIKE '%other=keep%'"));
        assertEquals(0,chr.getConsumeInventory().getQuantity(2434971));
    }
    @Test public void rowClaimShowsItsReceiptAndRefusalsStaySilent()throws Exception {
        var chr=player(92301,92301);collect(chr,0,0,0);chr.getConsumeInventory().setSlots(0);
        String name="Monster Collection Box",previousName=StringData.getItemStrings().put(2434929,name);
        try(var chats=new Chats(chr)) {
            assertEquals(HeroicMonsterCollection.Result.FULL_INVENTORY,HeroicMonsterCollection.claim(chr,0,0,0,0,0));
            assertEquals(List.of(),chats.read());
            chr.getConsumeInventory().setSlots(24);
            assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,0,0,0,0,0));
            // the window's result and the gain effect show the box since 85cb2d89e (GMS), not a chat line
            assertEquals(List.of(),chats.read());
            assertEquals(1,chr.getConsumeInventory().getQuantity(2434929));
            assertEquals(HeroicMonsterCollection.Result.ALREADY_CLAIMED,HeroicMonsterCollection.claim(chr,0,0,0,0,0));
            assertEquals(List.of(),chats.read());
        }finally{if(previousName==null)StringData.getItemStrings().remove(2434929);else StringData.getItemStrings().put(2434929,previousName);}
    }
    @Test public void explorationClaimShowsEveryItemAndTheMesos()throws Exception {
        var chr=player(92301,92301);etc(chr);collect(chr,0,0,0);assertEquals(HeroicMonsterCollection.Result.STARTED,HeroicMonsterCollection.start(chr,0,0,0));time(NOW+3600000);
        long before=chr.getMoney();
        try(var chats=new Chats(chr)) {
            assertEquals(HeroicMonsterCollection.Result.CLAIMED,HeroicMonsterCollection.claim(chr,4,0,0,0,0));
            var lines=chats.read();
            // the window's result lists the items since 85cb2d89e (GMS); only the mesos still get a chat line
            assertEquals(lines.toString(),0,lines.stream().filter(line->line.startsWith("You've gained items: ")).count());
            long mesos=chr.getMoney()-before;
            assertEquals(lines.toString(),mesos>0,lines.contains(String.format(Locale.ROOT,"You've gained mesos: %,d.",mesos)));
            assertEquals(lines.toString(),mesos>0?1:0,lines.size());
        }
    }
    /** The GameDesc chat lines the character is sent while it's open. */
    private static final class Chats implements AutoCloseable {
        private final Char chr;private final BlockingQueue<OutPacket> packets=new LinkedBlockingQueue<>();
        Chats(Char chr) {
            this.chr=chr;
            var channel=new EmbeddedChannel(new ChannelOutboundHandlerAdapter(){
                @Override public void write(ChannelHandlerContext context,Object message,ChannelPromise promise){packets.add((OutPacket)message);promise.setSuccess();}
            });
            var client=new Client(channel,new byte[4],new byte[4]);client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);
        }
        List<String> read() {
            var lines=new ArrayList<String>();OutPacket packet;
            while((packet=packets.poll())!=null) {
                var in=new InPacket(packet.getData());
                if(in.decodeShort()==OutHeader.CHAT_MSG.getValue() && in.decodeShort()==ChatType.GameDesc.getVal())lines.add(in.decodeString());
            }
            return lines;
        }
        @Override public void close(){chr.setClient(null);}
    }
}
