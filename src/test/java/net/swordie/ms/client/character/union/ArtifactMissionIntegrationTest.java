package net.swordie.ms.client.character.union;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.partyquests.towerofoz.OzTowerModule;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.connection.packet.UnionArtifactPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.jwzlib.*;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.pq.TowerOfOzInstanceHelper;
import org.junit.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.union.ArtifactMissionService.*;
import static net.swordie.ms.client.character.union.ArtifactMissionService.Result.*;

public class ArtifactMissionIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    @Before public void setup()throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),java.util.Map.of());
        db.migrate("V254_Heroic_Economic_Transactions.sql","V264_Account_Artifact_State.sql");
        db.sql("DELETE FROM heroic_artifact_receipts","DELETE FROM heroic_artifact_events","DELETE FROM heroic_artifact_progress","DELETE FROM heroic_artifact_crystals","DELETE FROM heroic_artifact_state",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'artifact:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'artifact:%'",
                "DELETE FROM quests WHERE questmanager_id IN (91101,91102,91103)");
        var load=ArtifactData.class.getDeclaredMethod("loadFromWz",WzObject.class);load.setAccessible(true);
        load.invoke(null,new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img"));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-05T20:00:00Z"),ZoneOffset.UTC));
    }
    @After public void restore(){FeatureOverrides.clear();ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private Char player(int id)throws Exception {
        var chr=db.player(id,91101,90012,WorldType.Reboot);chr.getAccount().setCompletedAccountQuests(new HashSet<>());
        chr.getQuestManager().getQuests().put(16013,new Quest(16013,QuestStatus.Completed));
        db.sql("REPLACE INTO questmanagers(id) VALUES("+id+")","UPDATE characters SET questmanager="+id+" WHERE id="+id);chr.getQuestManager().setId(id);
        AccountArtifactService.onLogin(chr);return chr;
    }
    private void completed(Char c,int quest){c.getQuestManager().getQuests().put(quest,new Quest(quest,QuestStatus.Completed));}
    private EmbeddedChannel connectGatedClient(Char chr){
        var channel=new EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,new byte[4],new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);return channel;
    }
    /** The Artifact gain and mission notices the client got since the last call (the seed follows the client's send IV). */
    private List<String> receipts(EmbeddedChannel channel,byte[] seed){
        var notices=new ArrayList<String>();
        for(ByteBuf frame=channel.readOutbound();frame!=null;frame=channel.readOutbound()){
            try{
                frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
                MapleCrypto.encInit(seed[0],body,true);
                MapleCrypto.getNewIv(seed);
                var packet=new InPacket(body);short op=packet.decodeShort();
                if(op==OutHeader.UNION_ARTIFACT_MSG.getValue())notices.add("gain "+packet.decodeInt()+" "+packet.decodeInt()+" "+packet.decodeInt());
                else if(op==OutHeader.UNION_ARTIFACT_QUEST_MSG.getValue() && packet.decodeInt()==1)
                    notices.add("mission "+packet.decodeInt()+" "+packet.decodeInt()+" "+packet.decodeInt()+" "+packet.decodeInt()+" "+packet.decodeByte()+" "+packet.decodeByte());
            }finally{frame.release();}
        }
        return notices;
    }
    @Test public void onlyCommittedGainsAreAnnounced()throws Exception {
        var a=player(91101);completed(a,34120);var channel=connectGatedClient(a);byte[] seed=new byte[4];
        try{
            assertEquals(GRANTED,claim(a,12));assertEquals(List.of("gain 500 0 0","mission 2 12 500 0 0 0"),receipts(channel,seed));
            assertEquals(ALREADY_CLAIMED,claim(a,12));assertEquals(INELIGIBLE,claim(a,13));assertEquals(List.of(),receipts(channel,seed));
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-06T20:00:00Z"),ZoneOffset.UTC));
            AccountArtifactService.onLogin(a);
            int mission=-1;var common=ArtifactData.getCommonMissions();
            for(int i=0;i<common.size();i++)if(common.get(i).type.equals("weeklyAttendance") && common.get(i).value==2)mission=i;
            assertEquals(List.of("gain 200 200 0","mission 0 "+mission+" 200 200 0 0"),receipts(channel,seed));
            AccountArtifactService.onLogin(a);assertEquals(List.of(),receipts(channel,seed));
        }finally{channel.finishAndReleaseAll();a.setClient(null);}
    }
    @Test public void completedQuestReconcilesAfterRelogAndRequiresManualClaim()throws Exception {
        var a=player(91101);db.sql("INSERT INTO quests(QRKey,status,questmanager_id) VALUES(34120,2,91101)");
        var b=player(91102);reconcile(b);assertEquals(100,AccountArtifactService.snapshot(b).exp());
        assertEquals('1',b.getQuestManager().getQuestById(503135).getProperty("missionState").charAt(12));
        assertEquals(GRANTED,claim(b,12));assertEquals(600,AccountArtifactService.snapshot(a).exp());assertEquals(100,AccountArtifactService.snapshot(a).points());
        assertEquals(ALREADY_CLAIMED,claim(a,12));assertEquals('2',a.getQuestManager().getQuestById(503135).getProperty("missionState").charAt(12));
    }
    @Test public void sameMissionAcrossCharactersAwardsOnce()throws Exception {
        var a=player(91101);var b=player(91102);completed(a,34120);completed(b,34120);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try{var first=pool.submit(()->{go.await();return claim(a,12);});var second=pool.submit(()->{go.await();return claim(b,12);});go.countDown();
            var results=List.of(first.get(10,TimeUnit.SECONDS),second.get(10,TimeUnit.SECONDS));assertEquals(1,results.stream().filter(r->r==GRANTED).count());assertEquals(1,results.stream().filter(r->r==ALREADY_CLAIMED).count());
        }finally{pool.shutdownNow();}
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_artifact_receipts WHERE receipt_key='special:12'"));
    }
    @Test public void bossSpecialMissionsRequireRealClearAndIgnorePracticeAndForgedQuestProjection()throws Exception {
        var a=player(91101);var q=new Quest(39389,QuestStatus.Started);q.setProperty("8850111",1);a.getQuestManager().getQuests().put(39389,q);
        assertEquals(INELIGIBLE,claim(a,112));a.setBossPractice(true);AccountArtifactService.recordBossClear(a,8850111);assertEquals(INELIGIBLE,claim(a,112));
        a.setBossPractice(false);AccountArtifactService.recordBossClear(a,8850111);assertEquals(GRANTED,claim(a,112));
        assertEquals(400,AccountArtifactService.snapshot(a).exp());assertEquals(200,AccountArtifactService.snapshot(a).points());
    }
    @Test public void lifetimeReceiptSurvivesWeeklyResetAndDisabledOrUnknownCannotClaim()throws Exception {
        var a=player(91101);completed(a,34120);assertEquals(GRANTED,claim(a,12));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-12T20:00:00Z"),ZoneOffset.UTC));reconcile(a);
        assertEquals(ALREADY_CLAIMED,claim(a,12));for(int id:List.of(-1,48,198,253,999999))assertEquals(INELIGIBLE,claim(a,id));
    }
    private EconomicTransaction fault(boolean committed){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!committed && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE heroic_artifact_state"))throw new SQLException("After receipt insert");
            try{var v=m.invoke(real,args);if(committed && m.getName().equals("commit"))throw new SQLException("Lost ACK");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void receiptEligibilityAndRewardRollbackTogetherAndLostAckDoesNotRepeat()throws Exception {
        var a=player(91101);completed(a,34120);assertEquals(RETRY,claim(a,12,fault(false)));
        assertEquals(100,AccountArtifactService.snapshot(a).exp());assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_artifact_receipts WHERE receipt_key='special:12'"));
        assertEquals(GRANTED,claim(a,12,fault(true)));assertEquals(600,AccountArtifactService.snapshot(a).exp());assertEquals(ALREADY_CLAIMED,claim(a,12));
    }
    @Test public void interactiveAndForeignAccountQuestsDoNotImportRewards()throws Exception {
        var a=player(91101);var other=db.player(91103,91103,90013,WorldType.Reboot);
        db.sql("REPLACE INTO questmanagers(id) VALUES(91103)","UPDATE characters SET questmanager=91103 WHERE id=91103","INSERT INTO quests(QRKey,status,questmanager_id) VALUES(34120,2,91103)");
        assertEquals(INELIGIBLE,claim(a,12));
        var unsaved=WorldTestUtil.player(WorldType.Normal);completed(unsaved,34120);assertEquals(INELIGIBLE,claim(unsaved,12));reconcile(unsaved);assertNull(unsaved.getQuestManager().getQuestById(503135));
    }
    @Test public void ordinaryAndSilentQuestCompletionsLatchEligibilityWithoutAwarding()throws Exception {
        var a=player(91101);var info=new QuestInfo();info.setQuestID(39209);
        var old=QuestData.getBaseQuests().put(39209,info);
        try{
            a.getQuestManager().getQuests().put(39209,new Quest(39209,QuestStatus.Started));
            assertTrue(a.getQuestManager().completeQuest(39209,false));
            a.getQuestManager().getQuests().put(34120,new Quest(34120,QuestStatus.Started));
            assertTrue(a.getQuestManager().completeQuestSilently(34120));
            assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_artifact_progress WHERE account_id=91101 AND kind='special' AND value=1"));
            assertEquals(100,AccountArtifactService.snapshot(a).exp());assertEquals(GRANTED,claim(a,60));assertEquals(GRANTED,claim(a,12));
            onQuestCompleted(a,34120);reconcile(a);assertEquals(ALREADY_CLAIMED,claim(a,12));assertEquals(1100,AccountArtifactService.snapshot(a).exp());
        }finally{if(old==null)QuestData.getBaseQuests().remove(39209);else QuestData.getBaseQuests().put(39209,old);}
    }
    @Test public void rankSymbolCollectionAndNumericQuestConditionsUseOwnedEvidence()throws Exception {
        var a=player(91101);var rank=new Quest(18771,QuestStatus.Started);rank.setProperty("rank",505);a.getQuestManager().getQuests().put(18771,rank);
        assertEquals(INELIGIBLE,claim(a,0));var union=new Union();union.setUnionRank(102);a.getAccount().setUnion(union);assertEquals(GRANTED,claim(a,0));
        var symbol=new Equip();symbol.setItemId(1712001);symbol.setSymbolLevel((short)19);a.getEquipInventory().getItems().add(symbol);
        assertEquals(INELIGIBLE,claim(a,154));symbol.setSymbolLevel((short)20);assertEquals(GRANTED,claim(a,154));
        Set<Integer> collection=new HashSet<>();for(int i=0;i<199;i++)collection.add(i);a.getAccount().getMonsterCollection().setMobs(collection);
        assertEquals(INELIGIBLE,claim(a,231));collection.add(199);assertEquals(GRANTED,claim(a,231));
        var oz=new Quest(42002,QuestStatus.Started);oz.setProperty("tf","malformed");a.getQuestManager().getQuests().put(42002,oz);
        assertEquals(INELIGIBLE,claim(a,175));oz.setProperty("tf",9);assertEquals(INELIGIBLE,claim(a,175));oz.setProperty("tf",10);assertEquals(GRANTED,claim(a,175));
        assertEquals(2100,AccountArtifactService.snapshot(a).exp());
    }
    private net.swordie.ms.connection.InPacket packet(int... values){var b=java.nio.ByteBuffer.allocate(values.length*4).order(java.nio.ByteOrder.LITTLE_ENDIAN);for(int v:values)b.putInt(v);return new InPacket(b.array());}
    @Test public void nativeSingleAllAndRefreshHaveStrictLengthsAndNoExtraReplyFields()throws Exception {
        var a=player(91101);completed(a,34120);completed(a,37620);
        UnionArtifactModule.handleUpdateRequest(a,packet(5,12,99));assertEquals(100,AccountArtifactService.snapshot(a).exp());
        UnionArtifactModule.handleUpdateRequest(a,packet(8));assertEquals('1',a.getQuestManager().getQuestById(503135).getProperty("missionState").charAt(12));
        UnionArtifactModule.handleUpdateRequest(a,packet(5,12));assertEquals(600,AccountArtifactService.snapshot(a).exp());
        UnionArtifactModule.handleUpdateRequest(a,packet(6,13));assertEquals(600,AccountArtifactService.snapshot(a).exp());
        UnionArtifactModule.handleUpdateRequest(a,packet(6));assertEquals(1100,AccountArtifactService.snapshot(a).exp());
        UnionArtifactModule.handleUpdateRequest(a,packet(6));assertEquals(1100,AccountArtifactService.snapshot(a).exp());
        for(int action:List.of(5,6,8))assertEquals(10,UnionArtifactPacket.update(action,0,12).getData().length);
    }
    @Test public void unknownCommitQuarantinesUntilReconnectThenReceiptPreventsDuplicate()throws Exception {
        var a=player(91101);completed(a,34120);var calls=new java.util.concurrent.atomic.AtomicInteger();
        var tx=new EconomicTransaction(()->{if(calls.incrementAndGet()>1)throw new SQLException("Reconciliation unavailable");Connection c=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            try{var v=m.invoke(c,args);if(m.getName().equals("commit"))throw new SQLException("Lost ACK");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });});
        assertEquals(RETRY,claim(a,12,tx));assertTrue(CharacterMutation.isQuarantined(a));
        var b=player(91102);assertEquals(ALREADY_CLAIMED,claim(b,12));assertEquals(600,AccountArtifactService.snapshot(b).exp());
    }
    @Test public void claimAllRollsBackEveryReceiptWhenTheSecondAwardFails()throws Exception {
        var a=player(91101);completed(a,34120);completed(a,37620);var updates=new java.util.concurrent.atomic.AtomicInteger();
        var tx=new EconomicTransaction(()->{Connection c=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE heroic_artifact_state") && updates.incrementAndGet()==2)throw new SQLException("Second award failed");
            try{return m.invoke(c,args);}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });});
        assertEquals(RETRY,claimAll(a,tx));assertEquals(100,AccountArtifactService.snapshot(a).exp());assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_artifact_receipts WHERE receipt_key LIKE 'special:%'"));
        assertEquals(GRANTED,claimAll(a));assertEquals(1100,AccountArtifactService.snapshot(a).exp());
    }
    @Test public void realDojoClearHookReachesItsMissionThreshold()throws Exception {
        db.migrate("V193_Dojo_Ranking.sql");var a=player(91101);
        DojoRanking.record(a,9,120);assertEquals(INELIGIBLE,claim(a,180));DojoRanking.record(a,10,130);assertEquals(GRANTED,claim(a,180));
    }
    @Test public void realOzClearHookReachesItsMissionThreshold()throws Exception {
        var a=player(91101);
        var instance=new Instance(a);
        int fieldId=OzTowerModule.getFieldByFloor(10);
        a.setField(new Field(fieldId));instance.addProperty(OzConstants.UNLOCKED_FLOOR,10);
        assertEquals(INELIGIBLE,claim(a,175));OzTowerModule.clearStage(instance,a,false);
        assertEquals(GRANTED,claim(a,175));assertEquals(ALREADY_CLAIMED,claim(a,175));
        assertEquals(INELIGIBLE,claim(a,179));
    }
    @Test public void dorothyClearQualifiesForFiftiethFloorButEnteringDoesNot()throws Exception {
        var a=player(91101);var instance=new Instance(a);a.setInstance(instance);
        var field=new Field(OzTowerModule.getFieldByFloor(50));a.setField(field);
        instance.addProperty(OzConstants.UNLOCKED_FLOOR,50);
        var mob=new Mob(OzConstants.DOROTHY);mob.setField(field);
        var helper=new TowerOfOzInstanceHelper();
        helper.onMobDamaged(a,mob,1,2,1);assertEquals(INELIGIBLE,claim(a,179));
        helper.onMobDamaged(a,mob,1,1,0);assertEquals(GRANTED,claim(a,179));
    }
    @Test public void ownedPersistedSymbolsCollectionAndDojoBestReconcileAcrossCharacters()throws Exception {
        var a=player(91101);var b=player(91102);
        db.sql("DELETE FROM items WHERE inventoryid IN (91120,91121)","INSERT IGNORE INTO inventories(id) VALUES(91120),(91121)",
                "UPDATE characters SET equipinventory=91120 WHERE id=91101","INSERT INTO items(itemId,symbolLevel,inventoryid) VALUES(1713000,11,91120),(1712002,20,91121)",
                "INSERT INTO quests(QRKey,status,qrValue,questmanager_id) VALUES(3887,1,'best=30',91101)",
                "INSERT IGNORE INTO monster_collections(id) VALUES(91120)","DELETE FROM monster_collection_mobs WHERE collectionid=91120",
                "UPDATE accounts SET monstercollectionid=91120 WHERE id=91101");
        StringJoiner rows=new StringJoiner(",");for(int i=0;i<200;i++)rows.add("(91120,"+(100000+i)+")");
        db.sql("INSERT INTO monster_collection_mobs(collectionid,mobid) VALUES"+rows);
        assertEquals(GRANTED,claim(b,160));assertEquals(INELIGIBLE,claim(b,155));assertEquals(GRANTED,claim(b,231));assertEquals(GRANTED,claim(b,182));
        assertEquals(ALREADY_CLAIMED,claim(a,160));
    }
}
