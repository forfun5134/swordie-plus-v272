package net.swordie.ms.client.character;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.UserStatHandler;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.instance.instancehelper.arcane.ArcaneWeekly;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.ArcaneRewards.Result.*;

public class ArcaneRewardsIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private final Map<Integer,ItemInfo> previous=new HashMap<>();private long[] curve;
    @Before public void setup()throws Exception {
        if(db.scalar("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='characterstats' AND column_name='burningEnded'")==0)db.migrate("V167_Burning_Types.sql");
        db.migrate("V254_Heroic_Economic_Transactions.sql","V266_Arcane_Rewards.sql");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.ARCANE_WEEKLY_UNLIMITED,false));
        db.sql("DELETE FROM heroic_arcane_daily","DELETE FROM heroic_arcane_exp","DELETE FROM heroic_arcane_weekly","DELETE FROM heroic_arcane_completions","DELETE FROM heroic_arcane_unlocks",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'arcane:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'arcane:%'");
        Item.setIdAssigner(new IdAssigner<>(Item.class));curve=GameConstants.charExp.clone();Arrays.fill(GameConstants.charExp,1_000_000_000_000L);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-05T20:00:00Z"),ZoneOffset.UTC));
        for(int id=2635509;id<=2635514;id++){var info=new ItemInfo();info.setItemId(id);info.setInvType(InvType.CONSUME);info.setSlotMax(9999);previous.put(id,ItemData.items.put(id,info));}
    }
    @After public void restore()throws Exception{FeatureOverrides.clear();previous.forEach((id,info)->{if(info==null)ItemData.items.remove(id);else ItemData.items.put(id,info);});if(curve!=null)System.arraycopy(curve,0,GameConstants.charExp,0,curve.length);ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private Char player(int id,int account)throws Exception {
        var chr=db.player(id,account,90016,WorldType.Reboot);int inv=id*10+2;
        db.sql("DELETE FROM items WHERE inventoryid="+inv,"REPLACE INTO inventories(id,type,slots) VALUES("+inv+",2,24)",
                "DELETE FROM quests WHERE questmanager_id="+id,"REPLACE INTO questmanagers(id) VALUES("+id+")",
                "UPDATE characters SET consumeinventory="+inv+",questmanager="+id+" WHERE id="+id);
        chr.getConsumeInventory().setId(inv);chr.getConsumeInventory().setSlots(24);chr.getQuestManager().setId(id);chr.setSkills(new HashSet<>());
        var cs=chr.getAvatarData().getCharacterStat();cs.setJob(112);cs.setLevel(235);cs.setExp(0);cs.setExtendSP(new ExtendSP(0));
        for(int q:new int[]{34120,34218,34331,34478,34272,37871})chr.getQuestManager().getQuests().put(q,new Quest(q,QuestStatus.Completed));
        return chr;
    }
    private void daily(Char chr,int id,boolean complete){
        var q=new Quest(id,QuestStatus.Started);var pr=new QuestProgressMobRequirement();pr.setMobID(8641000);pr.setRequiredCount(500);pr.setCurrentCount(complete?500:499);
        q.addQuestProgressRequirement(pr);chr.getQuestManager().getQuests().put(id,q);
    }
    @Test public void everyDailyVariantGivesFortyWithoutReverseCityDoubling()throws Exception {
        GameDataAssume.wz();
        int[][] quests={{38451,38452,38453},{38455,38456,38457},{38459,38460,38461},{38463,38464,38465},{38467,38468,38469},{38471,38472,38473}};
        for(int area=0;area<6;area++)for(int variant=0;variant<3;variant++){
            var chr=player(91600+area*3+variant,91600);daily(chr,quests[area][variant],true);
            if(variant==1)chr.getQuestManager().getQuests().put(37620,new Quest(37620,QuestStatus.Completed));
            assertEquals(GRANTED,ArcaneRewards.claimDaily(chr,quests[area][variant],false));
            assertEquals(40,chr.getConsumeInventory().getQuantity(2635509+area));
            assertEquals(QuestStatus.Completed,chr.getQuestManager().getQuestById(quests[area][variant]).getStatus());
        }
    }
    @Test public void dailyExpIsWorldSharedAndDecliningDoesNotForfeitSymbols()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);var b=player(91602,91601);daily(a,38451,true);daily(b,38452,true);
        assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,false));assertEquals(0,a.getAvatarData().getCharacterStat().getExp());
        assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,true));assertEquals(732132258,a.getAvatarData().getCharacterStat().getExp());
        assertEquals(GRANTED,ArcaneRewards.claimDaily(b,38452,true));assertEquals(0,b.getAvatarData().getCharacterStat().getExp());
        assertEquals(40,a.getConsumeInventory().getQuantity(2635509));assertEquals(40,b.getConsumeInventory().getQuantity(2635509));
        daily(a,38453,true);assertEquals(ALREADY_CLAIMED,ArcaneRewards.claimDaily(a,38453,true));
        assertEquals(732132258,db.scalar("SELECT exp FROM characterstats WHERE id=91601"));
    }
    private EmbeddedChannel connectGatedClient(Char chr){
        var channel=new EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,new byte[4],new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);chr.setClient(client);client.setFieldTestGate(true);return channel;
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
    @Test public void onlyAGrantedClaimAnnouncesItsCoupons()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);var channel=connectGatedClient(a);byte[] seed=new byte[4];
        String coupons=Objects.toString(StringData.getItemStringById(2635509),"Item 2635509");
        try{
            daily(a,38451,true);a.getConsumeInventory().setSlots(0);
            assertEquals(NO_SPACE,ArcaneRewards.claimDaily(a,38451,true));assertEquals(List.of(),receipts(channel,seed));
            a.getConsumeInventory().setSlots(24);
            assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,false));
            assertEquals(List.of("You've gained items: "+coupons+". (40)"),receipts(channel,seed));
            daily(a,38452,true);
            assertEquals(ALREADY_CLAIMED,ArcaneRewards.claimDaily(a,38452,false));assertEquals(List.of(),receipts(channel,seed));
        }finally{channel.finishAndReleaseAll();a.setClient(null);}
    }
    @Test public void incompleteQuestAndFullInventoryLeaveAllRewardsClaimable()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);daily(a,38451,false);assertEquals(INELIGIBLE,ArcaneRewards.claimDaily(a,38451,true));
        daily(a,38451,true);a.getConsumeInventory().setSlots(0);assertEquals(NO_SPACE,ArcaneRewards.claimDaily(a,38451,true));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_arcane_daily"));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_arcane_exp"));
        a.getConsumeInventory().setSlots(24);assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,true));
    }
    @Test public void concurrentDailyClaimsCannotDuplicateWorldExp()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);var b=player(91602,91601);daily(a,38451,true);daily(b,38451,true);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try {var f=pool.submit(()->{go.await();return ArcaneRewards.claimDaily(a,38451,true);});var g=pool.submit(()->{go.await();return ArcaneRewards.claimDaily(b,38451,true);});go.countDown();
            assertEquals(GRANTED,f.get(10,TimeUnit.SECONDS));assertEquals(GRANTED,g.get(10,TimeUnit.SECONDS));
        }finally{pool.shutdownNow();}
        assertEquals(732132258,a.getAvatarData().getCharacterStat().getExp()+b.getAvatarData().getCharacterStat().getExp());
    }
    private EconomicTransaction fault(boolean committed){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!committed && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE characterstats"))throw new SQLException("Reject after inventory and claims");
            try{var result=m.invoke(real,args);if(committed && m.getName().equals("commit"))throw new SQLException("Lost ACK");return result;}
            catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void expItemsAndClaimsRollBackTogetherAndLostAckNeverDuplicates()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);daily(a,38451,true);
        assertEquals(RETRY,ArcaneRewards.claimDaily(a,38451,true,fault(false)));assertEquals(0,a.getConsumeInventory().getQuantity(2635509));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_arcane_daily"));assertEquals(0,a.getAvatarData().getCharacterStat().getExp());
        assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,true,fault(true)));
        assertEquals(ALREADY_CLAIMED,ArcaneRewards.claimDaily(a,38451,true));assertEquals(40,a.getConsumeInventory().getQuantity(2635509));
        assertEquals(732132258,a.getAvatarData().getCharacterStat().getExp());
    }
    private UUID clear(Char chr,int content){var id=UUID.randomUUID();assertEquals(GRANTED,ArcaneRewards.recordCompletion(chr,content,id));return id;}
    @Test public void delayedCompletionKeepsTheActualClearWeek()throws Exception {
        var a=player(91601,91601);var run=UUID.randomUUID();
        long clearedAt=Instant.parse("2026-11-05T07:59:59Z").toEpochMilli();
        // The save recovers after Thursday midnight in the configured Pacific reset zone.
        assertEquals(GRANTED,ArcaneRewards.recordCompletion(a,34170,run,clearedAt));
        assertEquals(clearedAt,db.scalar("SELECT cleared_at FROM heroic_arcane_completions WHERE character_id=91601"));
        assertEquals(1,db.scalar("SELECT clears FROM heroic_arcane_weekly WHERE character_id=91601 AND period='2026-10-29'"));
        assertEquals(0,ArcaneRewards.clears(a,34170));
        assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,false,run));
        assertEquals(1,db.scalar("SELECT claims FROM heroic_arcane_exp WHERE account_id=91601 AND kind='W' AND period='2026-10-29'"));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_arcane_exp WHERE account_id=91601 AND kind='W' AND period='2026-11-05'"));
        assertEquals(ALREADY_CLAIMED,ArcaneRewards.recordCompletion(a,34170,run,clearedAt));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_arcane_completions WHERE character_id=91601"));
    }
    @Test public void allSixManualWeekliesAwardSymbolsAndWorldLimitedExp()throws Exception {
        int[] ids={34170,34222,34341,16214,39077,34596};long[] exp={187726220L,549143140L,817717500L,847484010L,1127760555L,1161754860L};
        for(int i=0;i<ids.length;i++){
            var a=player(91601+i,91601);var b=player(91610+i,91601);
            int clears=ArcaneWeekly.limit(ids[i]);
            for(int n=0;n<clears;n++){var run=clear(a,ids[i]);assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,ids[i],false,run));assertEquals(ALREADY_CLAIMED,ArcaneRewards.claimWeekly(a,ids[i],false,run));}
            assertEquals(ArcaneWeekly.WEEKLY_SYMBOLS,a.getConsumeInventory().getQuantity(2635509+i));assertEquals(exp[i]*ArcaneWeekly.WEEKLY_EXP_CLEARS,a.getAvatarData().getCharacterStat().getExp());
            assertEquals(INELIGIBLE,ArcaneRewards.recordCompletion(a,ids[i],UUID.randomUUID()));
            assertEquals(GRANTED,ArcaneRewards.claimWeekly(b,ids[i],false,clear(b,ids[i])));assertEquals(0,b.getAvatarData().getCharacterStat().getExp());
        }
    }
    @Test public void clearProofSurvivesFullInventoryAndResetAndCannotBeBorrowed()throws Exception {
        var a=player(91601,91601);var b=player(91602,91601);var run=clear(a,34170);a.getConsumeInventory().setSlots(0);
        assertEquals(NO_SPACE,ArcaneRewards.claimWeekly(a,34170,false,run));assertEquals(INELIGIBLE,ArcaneRewards.claimWeekly(b,34170,false,run));
        assertEquals(INELIGIBLE,ArcaneRewards.claimWeekly(a,34170,false,UUID.randomUUID()));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-12T20:00:00Z"),ZoneOffset.UTC));
        a.getConsumeInventory().setSlots(24);assertEquals(run,ArcaneRewards.pending(a,34170));assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,false,run));
        assertEquals(0,ArcaneRewards.clears(a,34170));assertEquals(563_178_660L,a.getAvatarData().getCharacterStat().getExp());
        assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,false,clear(a,34170)));assertEquals(1,ArcaneRewards.clears(a,34170));
    }
    @Test public void instantAndManualShareCapButInstantNeverAwardsExp()throws Exception {
        Assume.assumeTrue("instant clears need three weekly clears",ArcaneWeekly.limit(34170)==3);
        var a=player(91601,91601);assertEquals(INELIGIBLE,ArcaneRewards.claimWeekly(a,34170,true,null));
        for(int content:new int[]{34170,34222,34341})assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,content,false,clear(a,content)));
        long before=a.getAvatarData().getCharacterStat().getExp();assertEquals(2,ArcaneRewards.instantLeft(a,34170));
        assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,true,null));assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,true,null));
        assertEquals(INELIGIBLE,ArcaneRewards.claimWeekly(a,34170,true,null));assertEquals(3,ArcaneRewards.clears(a,34170));assertEquals(before,a.getAvatarData().getCharacterStat().getExp());
    }
    @Test public void fixedExpPersistsBurningLevelsAndApWithTheReward()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);var cs=a.getAvatarData().getCharacterStat();cs.setLevel(200);cs.setExp(999999900);cs.setAp(3);
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);cs.setBurningStartLevel(10);Arrays.fill(GameConstants.charExp,1_000_000_000L);daily(a,38451,true);
        assertEquals(RETRY,ArcaneRewards.claimDaily(a,38451,true,fault(false)));assertEquals(200,a.getLevel());assertEquals(3,cs.getAp());
        assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,true));assertEquals(205,a.getLevel());assertEquals(28,cs.getAp());assertEquals(732132158,cs.getExp());
        assertEquals(205,db.scalar("SELECT level FROM characterstats WHERE id=91601"));assertEquals(28,db.scalar("SELECT ap FROM characterstats WHERE id=91601"));
        assertEquals(BurningModule.TYPE_HYPER_MAX,db.scalar("SELECT burningType FROM characterstats WHERE id=91601"));
    }
    @Test public void zeroSpPoolsCommitWithLevelAndCannotBeGrantedTwice()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);var cs=a.getAvatarData().getCharacterStat();cs.setJob(10112);cs.setLevel(202);cs.setExp(999999900);Arrays.fill(GameConstants.charExp,1_000_000_000L);
        cs.setExtendSP(new ExtendSP(2));cs.getExtendSP().setId(91601);cs.getExtendSP().setSpToJobLevel(1,10);cs.getExtendSP().setSpToJobLevel(2,20);
        db.sql("REPLACE INTO extendsp(id) VALUES(91601)","DELETE FROM spset WHERE extendSP_id=91601","INSERT INTO spset(extendSP_id,jobLevel,sp) VALUES(91601,1,10),(91601,2,20)","UPDATE characterstats SET extendSP=91601 WHERE id=91601");
        daily(a,38451,true);assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,true));assertEquals(203,a.getLevel());
        assertEquals(16,db.scalar("SELECT sp FROM spset WHERE extendSP_id=91601 AND jobLevel=1"));assertEquals(26,db.scalar("SELECT sp FROM spset WHERE extendSP_id=91601 AND jobLevel=2"));
        assertEquals(ALREADY_CLAIMED,ArcaneRewards.claimDaily(a,38451,true));assertEquals(16,cs.getExtendSP().getSpByJobLevel((byte)1));
    }
    @Test public void weeklyRollbackAndUnknownCommitAcknowledgementKeepExactlyOneReward()throws Exception {
        var a=player(91601,91601);var run=clear(a,34170);
        assertEquals(RETRY,ArcaneRewards.claimWeekly(a,34170,false,run,fault(false)));assertEquals(run,ArcaneRewards.pending(a,34170));assertEquals(0,a.getConsumeInventory().getQuantity(2635509));
        assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,false,run,fault(true)));assertNull(ArcaneRewards.pending(a,34170));assertEquals(ArcaneWeekly.symbolsPerClear(34170),a.getConsumeInventory().getQuantity(2635509));
        assertEquals(ALREADY_CLAIMED,ArcaneRewards.claimWeekly(a,34170,false,run));assertEquals(1,ArcaneRewards.clears(a,34170));
    }
    @Test public void dailyResetAcrossDstDoesNotRepeatTheSameDay()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-01T08:30:00Z"),ZoneOffset.UTC));daily(a,38451,true);
        assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38451,true));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-01T09:30:00Z"),ZoneOffset.UTC));daily(a,38452,true);assertEquals(ALREADY_CLAIMED,ArcaneRewards.claimDaily(a,38452,true));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-02T08:00:00Z"),ZoneOffset.UTC));assertEquals(GRANTED,ArcaneRewards.claimDaily(a,38452,true));assertEquals(80,a.getConsumeInventory().getQuantity(2635509));
    }
    @Test public void manualAndInstantRaceRespectsLastClearAndUnlimitedStillCapsExp()throws Exception {
        Assume.assumeTrue("instant clears need three weekly clears",ArcaneWeekly.limit(34170)==3);
        var a=player(91601,91601);
        for(int content:new int[]{34170,34222,34341})assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,content,false,clear(a,content)));
        assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,true,null));
        var run=UUID.randomUUID();var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{var normal=pool.submit(()->{go.await();return ArcaneRewards.recordCompletion(a,34170,run);});var instant=pool.submit(()->{go.await();return ArcaneRewards.claimWeekly(a,34170,true,null);});go.countDown();
            assertNotEquals(normal.get(10,TimeUnit.SECONDS)==GRANTED,instant.get(10,TimeUnit.SECONDS)==GRANTED);
        }finally{pool.shutdownNow();}
        assertEquals(3,ArcaneRewards.clears(a,34170));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());
        for(int i=0;i<4;i++)assertEquals(GRANTED,ArcaneRewards.claimWeekly(a,34170,false,clear(a,34170)));
        assertEquals(3,db.scalar("SELECT claims FROM heroic_arcane_exp WHERE region=38451 AND kind='W'"));assertEquals(7,ArcaneRewards.clears(a,34170));
    }
    @Test public void questCompletionCannotBypassProgressAndInteractiveDoesNotEnterHeroicService()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);daily(a,38451,false);assertFalse(a.getQuestManager().completeQuestSilently(38451));assertFalse(a.getQuestManager().completeQuest(38451));
        daily(a,38451,true);assertTrue(a.getQuestManager().completeQuestSilently(38451));assertEquals(40,a.getConsumeInventory().getQuantity(2635509));
        var other=db.player(91603,91603,90016,WorldType.Normal);assertFalse(ArcaneRewards.handles(other,38451));assertEquals(INELIGIBLE,ArcaneRewards.claimDaily(other,38451,true));
    }
    @Test public void apAllocationWaitsForRewardPublicationInsteadOfBeingOverwritten()throws Exception {
        GameDataAssume.wz();
        var a=player(91601,91601);var cs=a.getAvatarData().getCharacterStat();cs.setAp(10);cs.setStr(4);daily(a,38451,true);
        var writing=new CountDownLatch(1);var release=new CountDownLatch(1);var attempting=new CountDownLatch(1);
        var paused=new EconomicTransaction(()->{Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE characterstats")){writing.countDown();if(!release.await(10,TimeUnit.SECONDS))throw new SQLException("Test timed out");}
            try{return m.invoke(real,args);}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });});
        var pool=Executors.newFixedThreadPool(2);
        try{var claim=pool.submit(()->ArcaneRewards.claimDaily(a,38451,true,paused));assertTrue(writing.await(10,TimeUnit.SECONDS));
            var allocate=pool.submit(()->{attempting.countDown();return UserStatHandler.assignAbilityPoints(a,Map.of(Stat.str,1));});assertTrue(attempting.await(10,TimeUnit.SECONDS));
            assertThrows(TimeoutException.class,()->allocate.get(100,TimeUnit.MILLISECONDS));release.countDown();assertEquals(GRANTED,claim.get(10,TimeUnit.SECONDS));assertTrue(allocate.get(10,TimeUnit.SECONDS));
            assertEquals(9,cs.getAp());assertEquals(5,cs.getStr());
        }finally{release.countDown();pool.shutdownNow();}
    }
}
