package net.swordie.ms.client.character;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.*;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.events.UrsusInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.pq.PartyQuestRecords;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.UrsusRewards.*;
import static net.swordie.ms.client.character.UrsusRewards.Result.*;

public class UrsusRewardsIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private ItemInfo previous;private double previousRate;
    private static final long NOW=Instant.parse("2026-11-06T02:00:00Z").toEpochMilli(); //18:00 Pacific
    // Ursus pays triple mesos and Golden Time is always on since a0e4fe187
    @Before public void setup()throws Exception{
        var enabled=new EnumMap<>(ServerFeatures.Preset.HEROIC.getValues());enabled.put(ServerFeatures.Feature.GOLDEN_LEAVES,true);enabled.put(ServerFeatures.Feature.GOLDEN_LEAF_KEEP,80);
        var world=new EnumMap<ServerFeatures.Feature,Object>(ServerFeatures.Feature.class);
        enabled.forEach((f,v)->{if(f.getScope()==ServerFeatures.Scope.WORLD)world.put(f,v);});
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),world);
        previousRate=ServerRates.get(ServerRates.Rate.MESO);ServerRates.putActive(ServerRates.Rate.MESO,2);
        db.migrate("V254_Heroic_Economic_Transactions.sql","V265_Heroic_Ursus_Rewards.sql");
        db.sql("DELETE FROM heroic_ursus_rewards","DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'ursus:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'ursus:%'",
                "DELETE FROM quests WHERE questmanager_id IN (91201,91202)");
        Item.setIdAssigner(new IdAssigner<>(Item.class));ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW),ZoneOffset.UTC));
        var info=new ItemInfo();info.setItemId(GoldenLeafModule.LEAF);info.setInvType(InvType.ETC);info.setSlotMax(9999);previous=ItemData.items.put(info.getItemId(),info);
    }
    @After public void restore()throws Exception{FeatureOverrides.clear();ServerRates.putActive(ServerRates.Rate.MESO,previousRate);if(previous==null)ItemData.items.remove(GoldenLeafModule.LEAF);else ItemData.items.put(GoldenLeafModule.LEAF,previous);ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private Char player()throws Exception{
        var a=db.player(91201,91201,90014,WorldType.Reboot);int inv=912014;
        db.sql("DELETE FROM items WHERE inventoryid="+inv,"REPLACE INTO inventories(id,type,slots) VALUES("+inv+",4,24)","INSERT IGNORE INTO questmanagers(id) VALUES(91201)","UPDATE characters SET etcinventory="+inv+",questmanager=91201 WHERE id=91201");
        a.getEtcInventory().setId(inv);a.getEtcInventory().setSlots(24);a.getQuestManager().setId(91201);return a;
    }
    private void money(Char a,long value)throws Exception{a.getAvatarData().getCharacterStat().setMoney(value);db.sql("UPDATE characterstats SET money="+value+" WHERE id=91201");}
    private Char reload(Char a)throws Exception{
        var b=WorldTestUtil.player(WorldType.Reboot);b.setId(a.getId());b.setUserId(a.getUserId());b.getAccount().setId(a.getAccount().getId());b.getAvatarData().getCharacterStat().setLevel(a.getLevel());
        b.getAvatarData().getCharacterStat().setId(91201);b.getAvatarData().getCharacterStat().setMoney(db.scalar("SELECT money FROM characterstats WHERE id=91201"));b.getQuestManager().setId(91201);
        b.getQuestManager().getQuests().putAll(new net.swordie.orm.dao.QuestDao().byQuestManager(b.getQuestManager()));b.getEtcInventory().setId(912014);b.getEtcInventory().setSlots(0);return b;
    }
    @Test public void pendingRewardSurvivesFreshCharacterLoadAndPaymentFailures()throws Exception{
        var a=player();money(a,GameConstants.MAX_MONEY);a.getEtcInventory().setSlots(0);assertEquals(PENDING_CAPACITY,recordClear(a,UUID.randomUUID(),0,NOW));
        var b=reload(a);money(b,0);ServerRates.putActive(ServerRates.Rate.MESO,9);
        assertEquals(RETRY,claimPending(b,fault(false)));assertEquals(0,b.getMoney());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_ursus_rewards WHERE paid_at IS NULL"));
        assertEquals(PAID,claimPending(b,fault(true)));assertEquals(126_360_000,b.getMoney());assertEquals(NOTHING_PENDING,claimPending(b));
    }
    private EmbeddedChannel connectGatedClient(Char chr){
        var channel=new EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,new byte[4],new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);return channel;
    }
    /** The chat receipts the client got since the last call (the seed follows the client's send IV). */
    private List<String> receipts(EmbeddedChannel channel,byte[] seed){
        var chats=new ArrayList<String>();
        for(ByteBuf frame=channel.readOutbound();frame!=null;frame=channel.readOutbound()){
            try{
                frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
                MapleCrypto.encInit(seed[0],body,true);
                MapleCrypto.getNewIv(seed);
                var packet=new InPacket(body);
                if(packet.decodeShort()==OutHeader.CHAT_MSG.getValue() && packet.decodeShort()==ChatType.GameDesc.getVal())chats.add(packet.decodeString());
            }finally{frame.release();}
        }
        return chats;
    }
    @Test public void onlyAPaymentAnnouncesItsMesos()throws Exception{
        var a=player();money(a,GameConstants.MAX_MONEY);a.getEtcInventory().setSlots(0);
        var channel=connectGatedClient(a);byte[] seed=new byte[4];
        try{
            assertEquals(PENDING_CAPACITY,recordClear(a,UUID.randomUUID(),0,NOW));
            assertEquals("a saved reward isn't paid yet",List.of(),receipts(channel,seed));
            money(a,0);a.getEtcInventory().setSlots(24);
            assertEquals(PAID,claimPending(a));
            assertEquals(List.of("You've gained mesos: 126,360,000."),receipts(channel,seed));
            assertEquals(NOTHING_PENDING,claimPending(a));assertEquals(List.of(),receipts(channel,seed));
            assertEquals(PAID,recordClear(a,UUID.randomUUID(),0,NOW));
            assertEquals(List.of("You've gained mesos: 126,360,000."),receipts(channel,seed));
        }finally{channel.finishAndReleaseAll();a.setClient(null);}
    }
    @Test public void zeroMesoGradeStillRecordsOneClearAndNeverLeavesAnUnpayableClaim()throws Exception{
        var a=player();money(a,GameConstants.MAX_MONEY);a.getEtcInventory().setSlots(0);var instance=UUID.randomUUID();
        assertEquals(PAID,recordClear(a,instance,7,NOW));assertEquals(GameConstants.MAX_MONEY,a.getMoney());assertEquals(0,db.scalar("SELECT amount FROM heroic_ursus_rewards"));
        assertEquals(NOTHING_PENDING,claimPending(a));assertEquals(ALREADY_RECORDED,recordClear(a,instance,7,NOW));assertEquals(1,a.getQuestManager().getQuestById(33562).getIntProperty("clear"));
    }
    @Test public void leafStackAndBagLocationSurviveAnAtomicOverflowCredit()throws Exception{
        var a=player();money(a,90_000_000_000L);
        var leaf=ItemData.getItemDeepCopy(GoldenLeafModule.LEAF);leaf.setQuantity(5);leaf.setDateExpire(FileTime.MAX_TIME());leaf.setBagIndex(7);leaf.setBagItemIndex(3);leaf.assignId();a.getEtcInventory().addItem(leaf);a.getEtcInventory().setSlots(0);
        assertEquals(PAID,recordClear(a,UUID.randomUUID(),0,NOW));assertEquals(15,leaf.getQuantity());assertEquals(3,leaf.getBagItemIndex());
        assertEquals(3,db.scalar("SELECT bagitemindex FROM items WHERE id="+leaf.getId()));assertEquals(80_126_360_000L,a.getMoney());
    }
    @Test public void mesoCapacityLeavesDurablePendingRewardThenPaysExactlyOnce()throws Exception{
        var a=player();money(a,GameConstants.MAX_MONEY);a.getEtcInventory().setSlots(0);UUID instance=UUID.randomUUID();
        assertEquals(PENDING_CAPACITY,recordClear(a,instance,0,NOW));assertEquals(GameConstants.MAX_MONEY,a.getMoney());
        assertEquals(126_360_000,db.scalar("SELECT amount FROM heroic_ursus_rewards WHERE character_id=91201 AND paid_at IS NULL"));
        assertEquals(ALREADY_RECORDED,recordClear(a,instance,0,NOW));assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_ursus_rewards"));
        money(a,0);ServerRates.putActive(ServerRates.Rate.MESO,9);assertEquals(PAID,claimPending(a));assertEquals(126_360_000,a.getMoney());assertEquals(NOTHING_PENDING,claimPending(a));
    }
    @Test public void automaticLeafStorageAndWalletCreditCommitTogether()throws Exception{
        var a=player();money(a,90_000_000_000L);assertEquals(PAID,recordClear(a,UUID.randomUUID(),0,NOW));
        assertEquals(80_126_360_000L,a.getMoney());assertEquals(10,a.getEtcInventory().getQuantity(GoldenLeafModule.LEAF));
        assertEquals(10,db.scalar("SELECT SUM(quantity) FROM items WHERE inventoryid=912014"));assertEquals(a.getMoney(),db.scalar("SELECT money FROM characterstats WHERE id=91201"));
    }
    private EconomicTransaction fault(boolean committed){return new EconomicTransaction(()->{Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
        if(!committed && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE characterstats"))throw new SQLException("Before wallet write");
        try{var v=m.invoke(real,args);if(committed && m.getName().equals("commit"))throw new SQLException("Lost ACK");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
    });});}
    @Test public void rollbackAndCommittedButLostResponseCannotDuplicateClearMoneyOrLeaves()throws Exception{
        var a=player();money(a,90_000_000_000L);UUID instance=UUID.randomUUID();
        assertEquals(RETRY,recordClear(a,instance,0,NOW,fault(false)));assertEquals(90_000_000_000L,a.getMoney());assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_ursus_rewards"));assertEquals(0,db.scalar("SELECT COUNT(*) FROM items WHERE inventoryid=912014"));
        assertEquals(PAID,recordClear(a,instance,0,NOW,fault(true)));assertEquals(ALREADY_RECORDED,recordClear(a,instance,0,NOW));assertEquals(80_126_360_000L,a.getMoney());assertEquals(10,a.getEtcInventory().getQuantity(GoldenLeafModule.LEAF));
        assertEquals(1,PartyQuestRecords.getClears(a,"ursus"));assertEquals(1,a.getQuestManager().getQuestById(33562).getIntProperty("clear"));
    }
    @Test public void clearTimeSnapshotSurvivesClockAndRateChanges()throws Exception{
        var a=player();money(a,GameConstants.MAX_MONEY);a.getEtcInventory().setSlots(0);UUID instance=UUID.randomUUID();
        assertEquals(PENDING_CAPACITY,recordClear(a,instance,2,NOW-1));
        ServerRates.putActive(ServerRates.Rate.MESO,7);ResetClock.useForTest(ZoneOffset.UTC,Clock.fixed(Instant.ofEpochMilli(NOW+86400000),ZoneOffset.UTC));
        money(a,0);assertEquals(PAID,claimPending(a));assertEquals(82_923_750,a.getMoney());assertEquals(1,db.scalar("SELECT golden_time FROM heroic_ursus_rewards WHERE character_id=91201"));
    }
    @Test public void realDefeatHookRecordsBeforeDeathAndCallbackCannotPayOrCountTwice()throws Exception{
        var a=player();money(a,GameConstants.MAX_MONEY);a.getEtcInventory().setSlots(0);
        var instance=new Instance(a);instance.getChars().add(a);a.setInstance(instance);
        var helper=new UrsusInstanceHelper(){
            @Override protected net.swordie.ms.world.field.instance.Instance getInstance(){return instance;}
            @Override protected synchronized java.util.concurrent.ScheduledFuture addTimer(java.util.concurrent.ScheduledFuture future){future.cancel(false);return future;}
        };
        instance.setInstanceHelper(helper);var start=helper.getClass().getSuperclass().getDeclaredField("startTime");start.setAccessible(true);start.setLong(helper,System.currentTimeMillis()-60000);
        var field=new Field(970072000);field.setInstance(instance);a.setField(field);
        var info=new MobInfo(8881000);
        var mob=new Mob(8881000){@Override public net.swordie.ms.loaders.containerclasses.MobInfo getMobInfo(){return info;}};mob.setField(field);mob.getDamageDone().put(a,1L);
        a.getQuestManager().setId(0);try{field.recordHeroicBossClear(mob);fail("Missing reward commit must keep the defeat retryable");}catch(IllegalStateException expected){}
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_ursus_rewards"));a.getQuestManager().setId(91201);
        field.recordHeroicBossClear(mob);assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_ursus_rewards WHERE paid_at IS NULL"));
        field.recordHeroicBossClear(mob);helper.onMobDeath(field,mob);helper.onMobDeath(field,mob);
        assertEquals(1,PartyQuestRecords.getClears(a,"ursus"));assertEquals(GameConstants.MAX_MONEY,a.getMoney());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_ursus_rewards"));
    }
    @Test public void oneClearSnapshotFreezesRateZoneAndGoldenTimeForEveryParticipant()throws Exception{
        var a=player();var snapshot=captureClear(0,NOW);ServerRates.putActive(ServerRates.Rate.MESO,7);ResetClock.useForTest(ZoneOffset.UTC,Clock.fixed(Instant.ofEpochMilli(NOW+86400000),ZoneOffset.UTC));
        assertEquals(PAID,recordClear(a,UUID.randomUUID(),snapshot));assertEquals(131_560_000,a.getMoney());
        assertEquals(2,db.scalar("SELECT meso_rate FROM heroic_ursus_rewards"));assertEquals(1,db.scalar("SELECT golden_time FROM heroic_ursus_rewards"));
    }
    @Test public void twoPendingClaimRequestsPayOnlyOnce()throws Exception{
        var a=player();money(a,GameConstants.MAX_MONEY);a.getEtcInventory().setSlots(0);assertEquals(PENDING_CAPACITY,recordClear(a,UUID.randomUUID(),0,NOW));money(a,0);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{var x=pool.submit(()->{go.await();return claimPending(a);});var y=pool.submit(()->{go.await();return claimPending(a);});go.countDown();
            assertEquals(Set.of(PAID,NOTHING_PENDING),Set.of(x.get(10,TimeUnit.SECONDS),y.get(10,TimeUnit.SECONDS)));assertEquals(126_360_000,a.getMoney());
        }finally{pool.shutdownNow();}
    }
    @Test public void unknownCommitQuarantinesAndReloadReadsThePaidReceipt()throws Exception{
        var a=player();UUID instance=UUID.randomUUID();var calls=new java.util.concurrent.atomic.AtomicInteger();
        var tx=new EconomicTransaction(()->{if(calls.incrementAndGet()>1)throw new SQLException("Reconciliation offline");Connection c=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            try{var v=m.invoke(c,args);if(m.getName().equals("commit"))throw new SQLException("Lost ACK");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });});
        assertEquals(RETRY,recordClear(a,instance,0,NOW,tx));assertTrue(CharacterMutation.isQuarantined(a));assertEquals(5_200_000,a.getMoney());
        var b=WorldTestUtil.player(WorldType.Reboot);b.setId(91201);b.setUserId(90014);b.getAccount().setId(91201);
        b.getAvatarData().getCharacterStat().setId(91201);b.getAvatarData().getCharacterStat().setMoney(db.scalar("SELECT money FROM characterstats WHERE id=91201"));b.getQuestManager().setId(91201);
        b.getQuestManager().getQuests().putAll(new net.swordie.orm.dao.QuestDao().byQuestManager(b.getQuestManager()));
        assertEquals(NOTHING_PENDING,claimPending(b));assertEquals(ALREADY_RECORDED,recordClear(b,instance,0,NOW));assertEquals(131_560_000,b.getMoney());
        assertEquals(1,b.getQuestManager().getQuestById(33562).getIntProperty("clear"));
    }
}
