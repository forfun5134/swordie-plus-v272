package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.RewardPointHandler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.RewardPointWallet.Result.*;

public class RewardPointWalletIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        db.migrate("V254_Heroic_Economic_Transactions.sql","V262_Heroic_Reward_Points.sql");
        db.sql("DELETE FROM heroic_rp_sources","DELETE FROM heroic_rp_evidence","DELETE FROM heroic_rp_lots","DELETE FROM heroic_rp_redemptions","DELETE FROM heroic_rp_wallets",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'rp:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'rp:%'");
        time(NOW);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());
    }
    @After public void restore(){FeatureOverrides.clear();ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private void time(long now){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(now),ZoneOffset.UTC));}
    private Char player(int id)throws Exception {
        var chr=db.player(id,90801,90008,WorldType.Reboot);
        db.sql("DELETE FROM quests WHERE questmanager_id="+id,"REPLACE INTO questmanagers(id) VALUES("+id+")","UPDATE characters SET questmanager="+id+" WHERE id="+id);
        chr.getQuestManager().setId(id);chr.setUser(new User());chr.getAccount().setCompletedAccountQuests(new java.util.HashSet<>());return chr;
    }
    private void clear(Char c,int quest){RewardPointWallet.recordBossDefeat(c,RewardPointWallet.sources().get("boss:"+quest).mobId());}
    @Test public void loginHydratesBossQuestsWithoutSendingThemBeforeCharacterData()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);chr.setStat(Stat.level,206);
        var channel=new io.netty.channel.embedded.EmbeddedChannel();
        var client=new Client(channel,new byte[4],new byte[4]);chr.setClient(client);
        try {
            client.beginFieldInitialization();RewardPointWallet.sync(chr);
            assertEquals("000",chr.getQuestManager().getQuestById(26438).getQRValue());
            assertNull("Real RP hydration must wait for field entry",channel.readOutbound());
            client.setChr(chr);
            var field=new OutPacket(OutHeader.SET_FIELD);
            client.write(field);assertSame(field,channel.readOutbound());
            int messages=0;net.swordie.ms.connection.OutPacket packet;
            while((packet=channel.readOutbound())!=null){
                assertEquals(OutHeader.MESSAGE.getValue(),packet.getHeader());messages++;
            }
            assertTrue("Eligible boss records and wallet projections reach the client",messages>30);
            assertEquals(new RewardPointWallet.Balance(0,0),RewardPointWallet.snapshot(chr));
        } finally {channel.finishAndReleaseAll();}
    }
    @Test public void sourceRequiresActualCompletionAndReplayAcrossCharactersIsRejected()throws Exception {
        GameDataAssume.wz();
        var a=player(90801);var b=player(90802);
        assertEquals(INELIGIBLE,RewardPointWallet.recordSource(a,"boss:26430","forged"));
        assertEquals(INELIGIBLE,RewardPointWallet.claimQuest(a,26430));
        clear(a,26430);clear(b,26430);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{
            var f=pool.submit(()->{go.await();return RewardPointWallet.claimQuest(a,26430);});
            var g=pool.submit(()->{go.await();return RewardPointWallet.claimQuest(b,26430);});go.countDown();
            var results=java.util.List.of(f.get(10,TimeUnit.SECONDS),g.get(10,TimeUnit.SECONDS));
            assertTrue(results.contains(RECORDED));assertTrue(results.contains(ALREADY_CLAIMED));
        }finally{pool.shutdownNow();}
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_sources"));
        assertEquals(30,RewardPointWallet.snapshot(a).pending());assertEquals(RewardPointWallet.snapshot(a),RewardPointWallet.snapshot(b));
    }
    private static java.util.List<byte[]> recording(Char chr){
        var sent=new java.util.ArrayList<byte[]>();
        chr.setClient(new Client(null,new byte[4],new byte[4]){
            @Override public void write(net.swordie.ms.connection.Packet packet){sent.add(packet.getData());}
        });
        return sent;
    }
    private static long chats(java.util.List<byte[]> sent,String text){
        byte[] expected=UserLocal.chatMsg(ChatType.GameDesc,text).getData();
        return sent.stream().filter(p->java.util.Arrays.equals(p,expected)).count();
    }
    private static long anyChat(java.util.List<byte[]> sent){
        int chat=OutHeader.CHAT_MSG.getValue();
        return sent.stream().filter(p->p.length>=2 && ((p[0]&0xFF)|(p[1]&0xFF)<<8)==chat).count();
    }
    @Test public void claimAndCashShopCreditEachShowTheirCommittedAmountOnce()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);var sent=recording(chr);clear(chr,26430);
        String earned="You've earned Reward Points: 30. Enter the Cash Shop within 7 days to credit them.";
        String credited="You've gained Reward Points: 30. They are ready to spend.";
        assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,26430));
        assertEquals(1,chats(sent,earned));
        sent.clear();
        assertEquals(ALREADY_CLAIMED,RewardPointWallet.claimQuest(chr,26430));
        assertEquals("A repeated claim announces nothing",0,anyChat(sent));
        chr.setInCashShop(true);
        assertEquals(REDEEMED,RewardPointWallet.redeem(chr));
        assertEquals("Cash Shop has no field chat: the receipt waits",0,anyChat(sent));
        assertEquals(ALREADY_CLAIMED,RewardPointWallet.redeem(chr));
        chr.setInCashShop(false);
        chr.write(new OutPacket(OutHeader.SET_FIELD));
        assertEquals("The credit receipt arrives on field return, once",1,chats(sent,credited));
        assertEquals(1,anyChat(sent));
    }
    @Test public void pendingRedeemedExactlyOnceAndStaleLegacySaveCannotOverwriteWallet()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,26430));
        assertEquals(REDEEMED,RewardPointWallet.redeem(chr));assertEquals(ALREADY_CLAIMED,RewardPointWallet.redeem(chr));
        chr.setRewardPoints(98765);db.sql("UPDATE characters SET rewardpoints=98765 WHERE id=90801");
        assertEquals(new RewardPointWallet.Balance(0,30),RewardPointWallet.snapshot(chr));
        assertEquals(30,db.scalar("SELECT SUM(remaining) FROM heroic_rp_lots"));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_redemptions"));
    }
    @Test public void dailyAndMonthlyCapsRetainUncreditedRemainder()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,26430));
        db.sql("INSERT INTO heroic_rp_redemptions(request_id,user_id,day_key,month_key,amount,credited_at) VALUES('fixture',90008,'2026-11-05','2026-11',4990,"+NOW+")");
        assertEquals(REDEEMED,RewardPointWallet.redeem(chr));assertEquals(new RewardPointWallet.Balance(20,10),RewardPointWallet.snapshot(chr));
        assertEquals(CAP_REACHED,RewardPointWallet.redeem(chr));
        time(NOW+86_400_000L);assertEquals(REDEEMED,RewardPointWallet.redeem(chr));assertEquals(30,RewardPointWallet.snapshot(chr).spendable());
        clear(chr,26431);assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,26431));
        db.sql("UPDATE heroic_rp_redemptions SET amount=49980 WHERE request_id='fixture'");
        assertEquals(CAP_REACHED,RewardPointWallet.redeem(chr));assertEquals(30,RewardPointWallet.snapshot(chr).pending());
    }
    @Test public void pendingAndCreditedLotsExpireWithoutLosingReceipts()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);RewardPointWallet.claimQuest(chr,26430);
        time(NOW+604_800_000L);assertEquals(0,RewardPointWallet.snapshot(chr).pending());
        assertEquals(ALREADY_CLAIMED,RewardPointWallet.redeem(chr));
        clear(chr,26431);RewardPointWallet.claimQuest(chr,26431);RewardPointWallet.redeem(chr);
        time(Instant.parse("2027-01-01T08:00:00Z").toEpochMilli());assertEquals(0,RewardPointWallet.snapshot(chr).spendable());
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_rp_sources"));
    }
    @Test public void resetBoundaryAcrossDstAndOwnershipAndPractice()throws Exception {
        GameDataAssume.wz();
        var a=player(90801);time(Instant.parse("2026-11-01T06:59:59Z").toEpochMilli());clear(a,26430);assertEquals(RECORDED,RewardPointWallet.claimQuest(a,26430));
        time(Instant.parse("2026-11-01T07:00:00Z").toEpochMilli());clear(a,26430);assertEquals(RECORDED,RewardPointWallet.claimQuest(a,26430));
        time(Instant.parse("2026-11-01T09:00:00Z").toEpochMilli());clear(a,26430);assertEquals(ALREADY_CLAIMED,RewardPointWallet.claimQuest(a,26430));
        a.setBossPractice(true);clear(a,26431);assertEquals(INELIGIBLE,RewardPointWallet.claimQuest(a,26431));
        a.setBossPractice(false);a.setUserId(12345);assertEquals(INELIGIBLE,RewardPointWallet.claimQuest(a,26430));
    }
    private EconomicTransaction lostAck(){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            try{var r=m.invoke(real,args);if(m.getName().equals("commit"))throw new SQLException("Lost acknowledgment");return r;}
            catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void unknownCommitDoesNotDoubleCreditAndInteractiveBalanceUnchanged()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,26430,lostAck()));
        assertEquals(REDEEMED,RewardPointWallet.redeem(chr,lostAck()));assertEquals(ALREADY_CLAIMED,RewardPointWallet.redeem(chr));
        assertEquals(30,RewardPointWallet.snapshot(chr).spendable());
        var interactive=db.player(90803,90803,90009,WorldType.Normal);interactive.setRewardPoints(777);
        assertEquals(INELIGIBLE,RewardPointWallet.redeem(interactive));assertEquals(new RewardPointWallet.Balance(0,777),RewardPointWallet.snapshot(interactive));
    }
    @Test public void activeHoldingLimitIsFiveThousandPointsNotTwentyClaims()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);chr.setStat(Stat.level,300);
        var selected=RewardPointWallet.sources().values().stream().limit(21).toList();
        for(var source:selected){clear(chr,source.questId());assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,source.questId()));}
        assertEquals(21,db.scalar("SELECT COUNT(*) FROM heroic_rp_sources"));
        assertTrue(RewardPointWallet.snapshot(chr).pending()<5000);
        assertEquals(REDEEMED,RewardPointWallet.redeem(chr));
        var next=RewardPointWallet.sources().values().stream().skip(21).findFirst().orElseThrow();clear(chr,next.questId());
        db.sql("UPDATE heroic_rp_sources SET pending=5000 WHERE source_key='boss:26430'");
        assertEquals(CAP_REACHED,RewardPointWallet.claimQuest(chr,next.questId()));
        db.sql("UPDATE heroic_rp_sources SET pending="+(5000-next.amount())+" WHERE source_key='boss:26430'");
        assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,next.questId()));assertEquals(5000,RewardPointWallet.snapshot(chr).pending());
    }
    @Test public void failedReceiptRollsBackQuestEvidenceAndPoints()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);
        var rollback=new EconomicTransaction(()->{
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                if(m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("INSERT INTO heroic_economic_receipts"))throw new SQLException("Before receipt");
                try{return m.invoke(real,args);}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        assertEquals(RETRY,RewardPointWallet.claimQuest(chr,26430,rollback));assertEquals(0,RewardPointWallet.snapshot(chr).pending());
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM quests WHERE questmanager_id=90801 AND QRKey=26430 AND status=2"));
        assertEquals(RECORDED,RewardPointWallet.claimQuest(chr,26430));
    }
    @Test public void questCompletionRoutesAwardOnlyVerifiedClearAndCashBalanceUsesWallet()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);
        assertTrue(chr.getQuestManager().completeQuest(26430,true));assertEquals(30,RewardPointWallet.snapshot(chr).pending());
        clear(chr,26431);assertTrue(chr.getQuestManager().completeQuestSilently(26431));assertEquals(60,RewardPointWallet.snapshot(chr).pending());
        assertFalse(chr.getQuestManager().completeQuestSilently(26432));
        RewardPointWallet.redeem(chr);chr.setRewardPoints(99999);
        var packet=CCashShop.queryCashResult(chr).getData();
        assertEquals(60,java.nio.ByteBuffer.wrap(packet,packet.length-4,4).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt());
    }
    @Test public void actualBossClearRecordsEvidenceForParticipantsButPracticeDoesNot()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);var left=player(90802);
        var instance=new Instance(chr);instance.getCharIds().add(left.getId());
        var field=new Field(100000000);field.setInstance(instance);
        var info=new MobInfo(8800002);
        var mob=new Mob(8800002){@Override public net.swordie.ms.loaders.containerclasses.MobInfo getMobInfo(){return info;}};
        mob.getDamageDone().put(chr,1L);field.recordHeroicBossClear(mob);
        assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_rp_evidence WHERE source_key='boss:26430'"));
        assertEquals(RECORDED,RewardPointWallet.claimQuest(left,26430));
        time(NOW+86_400_000L);chr.setBossPractice(true);
        var practice=new Instance(chr);chr.setInstance(practice);chr.setInstance(null);field.setInstance(practice);
        db.sql("DELETE FROM heroic_rp_evidence");field.recordHeroicBossClear(mob);
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_rp_evidence"));
    }
    @Test public void nativeBossRewardSelectionUsesQuestIdsAndRejectsMalformedBundle()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);clear(chr,26431);
        var p=new OutPacket();p.encodeInt(7);p.encodeInt(2);p.encodeInt(26430);
        RewardPointHandler.handlePlanner(chr,new InPacket(p.getData()));
        assertEquals(0,RewardPointWallet.snapshot(chr).pending());
        p.encodeInt(26431);RewardPointHandler.handlePlanner(chr,new InPacket(p.getData()));
        assertEquals(60,RewardPointWallet.snapshot(chr).pending());
        RewardPointHandler.handlePlanner(chr,new InPacket(p.getData()));
        assertEquals(60,RewardPointWallet.snapshot(chr).pending());
        assertEquals(1173,InHeader.MAPLE_PLANNER_MODIFIED.getValue());
    }
    @Test public void debitIsExpiryFirstCallerOwnedAndNeverInteractive()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);RewardPointWallet.claimQuest(chr,26430);RewardPointWallet.redeem(chr);
        db.sql("INSERT INTO heroic_rp_lots(request_id,user_id,remaining,expires_at) VALUES('earlier',90008,20,"+(NOW+10000)+"),('expired',90008,900,"+NOW+")");
        try(var c=db.open()){
            c.setAutoCommit(false);assertEquals(50,RewardPointWallet.lockWallet(c,chr).spendable());
            assertTrue(RewardPointWallet.debit(c,chr,25));c.rollback();
        }
        assertEquals(50,RewardPointWallet.snapshot(chr).spendable());
        try(var c=db.open()){c.setAutoCommit(false);assertTrue(RewardPointWallet.debit(c,chr,25));c.commit();}
        assertEquals(0,db.scalar("SELECT remaining FROM heroic_rp_lots WHERE request_id='earlier'"));assertEquals(25,RewardPointWallet.snapshot(chr).spendable());
        var interactive=db.player(90803,90801,90008,WorldType.Normal);interactive.getQuestManager().setId(90803);db.sql("INSERT IGNORE INTO questmanagers(id) VALUES(90803)","UPDATE characters SET questmanager=90803 WHERE id=90803");
        try(var c=db.open()){c.setAutoCommit(false);assertFalse(RewardPointWallet.debit(c,interactive,10));c.commit();}
        assertEquals(25,RewardPointWallet.snapshot(chr).spendable());
    }
    @Test public void unresolvedCommitQuarantinesAndDoesNotPublishOrCreditTwice()throws Exception {
        GameDataAssume.wz();
        var chr=player(90801);clear(chr,26430);var calls=new java.util.concurrent.atomic.AtomicInteger();
        var uncertain=new EconomicTransaction(()->{
            if(calls.incrementAndGet()>1)throw new SQLException("Reconciliation unavailable");
            Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
                try{var value=m.invoke(real,args);if(m.getName().equals("commit"))throw new SQLException("Lost commit");return value;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
        assertEquals(RETRY,RewardPointWallet.claimQuest(chr,26430,uncertain));assertTrue(CharacterMutation.isQuarantined(chr));
        assertEquals(30,RewardPointWallet.snapshot(chr).pending());assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_rp_sources"));
        var reconnected=player(90801);assertEquals(ALREADY_CLAIMED,RewardPointWallet.claimQuest(reconnected,26430));
        assertEquals(REDEEMED,RewardPointWallet.redeem(reconnected));assertEquals(30,RewardPointWallet.snapshot(reconnected).spendable());
    }
    @Test public void missingRewardScriptsKeepInteractiveFallback()throws Exception {
        var method=ScriptManagerImpl.class.getDeclaredMethod("getScriptDir",String.class,ScriptType.class);method.setAccessible(true);
        var chr=player(90801);
        assertTrue(((String)method.invoke(new ScriptManagerImpl(chr),"q26431e",ScriptType.Quest)).endsWith("/heroic_reward_points.py"));
        var interactive=db.player(90803,90803,90009,WorldType.Normal);
        assertTrue(((String)method.invoke(new ScriptManagerImpl(interactive),"q26431e",ScriptType.Quest)).endsWith("/undefined.py"));
    }
    @Test public void onlineDailyResetRefreshesWorldClaimProjectionAndRetainsProof()throws Exception {
        GameDataAssume.wz();
        var a=player(90801);var b=player(90802);clear(a,26430);clear(b,26430);
        RewardPointWallet.claimQuest(a,26430);RewardPointWallet.sync(b);
        assertEquals("1",b.getQuestManager().getQuestById(18194).getProperty("MA"));
        time(NOW+86_400_000L);b.onNewDay();
        assertEquals("0",b.getQuestManager().getQuestById(18194).getProperty("MA"));
        assertEquals("001",b.getQuestManager().getQuestById(26430).getQRValue());
        assertEquals(RECORDED,RewardPointWallet.claimQuest(b,26430));
    }
}
