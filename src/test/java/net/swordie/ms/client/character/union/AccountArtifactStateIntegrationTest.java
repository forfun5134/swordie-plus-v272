package net.swordie.ms.client.character.union;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.connection.packet.UnionArtifactPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.jwzlib.*;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.mockutil.SettingsRouteFixture.Session;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import jakarta.ws.rs.BadRequestException;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;
import static net.swordie.ms.client.character.union.AccountArtifactService.*;
import static net.swordie.ms.client.character.union.AccountArtifactService.Result.*;
import static net.swordie.ms.mockutil.SettingsRouteFixture.clearWorldSettings;
import static net.swordie.ms.mockutil.SettingsRouteFixture.features;
import static net.swordie.ms.mockutil.SettingsRouteFixture.freshWorlds;
import static net.swordie.ms.mockutil.SettingsRouteFixture.install;
import static net.swordie.ms.mockutil.SettingsRouteFixture.row;
import static net.swordie.ms.mockutil.SettingsRouteFixture.worldSave;

public class AccountArtifactStateIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    @Rule public TemporaryFolder folder=new TemporaryFolder();
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),java.util.Map.of());
        db.migrate("V254_Heroic_Economic_Transactions.sql","V264_Account_Artifact_State.sql");
        db.sql("DELETE FROM heroic_artifact_receipts","DELETE FROM heroic_artifact_events","DELETE FROM heroic_artifact_progress","DELETE FROM heroic_artifact_crystals","DELETE FROM heroic_artifact_state",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'artifact:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'artifact:%'");
        var load=ArtifactData.class.getDeclaredMethod("loadFromWz",WzObject.class);load.setAccessible(true);
        load.invoke(null,new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img"));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW),ZoneOffset.UTC));
    }
    @After public void restore(){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());FeatureOverrides.clear();}
    private Char player(int id)throws Exception {
        var chr=db.player(id,91001,90010,WorldType.Reboot);chr.getAccount().setCompletedAccountQuests(new HashSet<>());
        chr.getQuestManager().getQuests().put(16013,new Quest(16013,QuestStatus.Completed));return chr;
    }
    private Mutation mutation(Kind k,int crystal){return new Mutation(k,crystal,List.of());}
    @Test public void newArtifactStartsAtZeroBeforeFirstMission()throws Exception {
        var a=player(91001);assertEquals(0,snapshot(a).points());assertEquals(0,snapshot(a).exp());
        onLogin(a);assertEquals(100,snapshot(a).points());assertEquals(100,snapshot(a).exp());
        onLogin(a);assertEquals(100,snapshot(a).points());
    }
    @Test public void configuredStartingPointsApplyOnceAcrossConcurrentCharacters()throws Exception {
        var feature=ServerFeatures.Feature.getByKey("heroic_artifact_starting_points");
        assertNotNull("Launcher setting must be discoverable",feature);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(feature,500));
        var a=player(91001);var b=player(91002);
        var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try {
            var f=pool.submit(()->{go.await();return snapshot(a);});
            var g=pool.submit(()->{go.await();return snapshot(b);});go.countDown();
            assertEquals(500,f.get(10,TimeUnit.SECONDS).points());assertEquals(500,g.get(10,TimeUnit.SECONDS).points());
        }finally{pool.shutdownNow();}
        assertEquals(0,snapshot(a).exp());
        onLogin(a);onLogin(b);assertEquals(600,snapshot(b).points());assertEquals(100,snapshot(b).exp());
        // Live setting changes affect the next fresh world-account, never a saved balance.
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(feature,750));
        assertEquals(600,snapshot(a).points());onLogin(b);assertEquals(600,snapshot(b).points());
        var fresh=db.player(91003,91003,90012,WorldType.Reboot);
        fresh.getAccount().setCompletedAccountQuests(new HashSet<>());
        fresh.getQuestManager().getQuests().put(16013,new Quest(16013,QuestStatus.Completed));
        assertEquals(750,snapshot(fresh).points());
        FeatureOverrides.clear();FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());assertEquals(750,snapshot(fresh).points());
    }
    /** The launcher's scoped save of the world's starting points reaches play; a reset only changes later unlocks. */
    @Test public void launcherSaveReloadsStartingPointsAndResetOnlyAffectsFutureUnlocks()throws Exception {
        var feature=ServerFeatures.Feature.HEROIC_ARTIFACT_STARTING_POINTS;int bera=WorldId.Bera.getVal();String world=String.valueOf(bera);
        db.migrate("V156_Server_Features.sql");
        File worlds=freshWorlds(db,folder,List.of("world.enabled=true","world.id=Bera","world.name=Bera","world.type=heroic","world.maxChannels=2"));
        try(var session=Session.open(db,bera)) {
            var service=install(db,worlds,db::open);
            var route=features(new AtomicBoolean(),db::open);
            Map<String,String> unrelated;
            try(var c=db.open()){unrelated=ServerFeatures.readRaw(c);}
            var initial=row(route.features("world",world,session.admin),feature);
            assertEquals("INT",initial.get("type"));assertEquals(0,initial.get("saved"));assertEquals(0,initial.get("active"));assertEquals(true,initial.get("applicable"));
            assertEquals(0,initial.get("default"));assertEquals(0,initial.get("vanilla"));assertEquals(false,initial.get("restartRequired"));
            long revision=service.state(bera).profile().revision();
            var saved=row(route.save(worldSave(revision,Map.of(feature,"500")),"world",world,session.admin),feature);
            assertEquals(500,saved.get("saved"));assertEquals(500,saved.get("active"));assertEquals(true,saved.get("savedRow"));
            // what the world's players get after the launcher's save
            var a=player(91001);assertEquals(500,snapshot(a).points());
            onLogin(a);assertEquals(600,snapshot(a).points());
            for(String invalid:List.of("-1","10101","1.5")) {
                assertThrows("Invalid starting points accepted",BadRequestException.class,()->route.save(worldSave(revision+1,Map.of(feature,invalid)),"world",world,session.admin));
            }
            assertEquals(revision+1,service.state(bera).profile().revision());
            var reset=row(route.save(worldSave(revision+1,Map.of(feature,initial.get("default"))),"world",world,session.admin),feature);
            assertEquals(0,reset.get("saved"));assertEquals(0,reset.get("active"));assertEquals(false,reset.get("savedRow"));assertEquals(600,snapshot(a).points());
            var fresh=db.player(91003,91003,90012,WorldType.Reboot);
            fresh.getAccount().setCompletedAccountQuests(new HashSet<>());
            fresh.getQuestManager().getQuests().put(16013,new Quest(16013,QuestStatus.Completed));
            assertEquals(0,snapshot(fresh).points());onLogin(fresh);assertEquals(100,snapshot(fresh).points());
            try(var c=db.open()){assertEquals("a world's save leaves the shared table alone",unrelated,ServerFeatures.readRaw(c));}
        }finally {
            clearWorldSettings(db);
        }
    }
    @Test public void twoCharactersShareLevelPointsCrystalsAndOneDailyAttendance()throws Exception {
        var a=player(91001);var b=player(91002);onLogin(a);var initial=snapshot(a);onLogin(b);
        assertEquals(initial,snapshot(b));assertEquals(100,initial.points());assertEquals(100,initial.exp());assertEquals(3,initial.crystals().size());assertEquals(1,initial.freeAp());
        assertEquals(APPLIED,mutate(a,mutation(Kind.LEVEL_UP,0)));assertEquals(0,snapshot(b).freeAp());assertEquals(2,snapshot(b).crystals().get(0).level());
        assertEquals(INSUFFICIENT_POINTS,mutate(b,mutation(Kind.LEVEL_UP,1)));
    }
    @Test public void threeDistinctStatsAndStaleProjectionsCannotOverwriteSharedState()throws Exception {
        GameDataAssume.wz();
        var a=player(91001);var b=player(91002);onLogin(a);db.sql("UPDATE heroic_artifact_state SET points=1000 WHERE account_id=91001");
        assertEquals(INELIGIBLE,mutate(a,new Mutation(Kind.CHANGE_STATS,0,List.of(80003519,80003519,80003520))));
        assertEquals(APPLIED,mutate(a,new Mutation(Kind.CHANGE_STATS,0,List.of(80003519,80003520,80003521))));
        var state=snapshot(a);b.getQuestManager().addQuestWithQr(b,503392,"level=60;point=999999;exp=999999;start=1");
        b.getAccount().getUnionArtifacts().put(0,new UnionArtifact());onLogin(b);
        assertEquals(state,snapshot(b));assertEquals(500,state.points());assertEquals(List.of(80003519,80003520,80003521),state.crystals().get(0).skillIds());
        assertEquals(500,b.getQuestManager().getQuestById(503392).getIntProperty("point"));
    }
    @Test public void simultaneousFinalApAndResetCannotOverspend()throws Exception {
        var a=player(91001);var b=player(91002);onLogin(a);var pool=Executors.newFixedThreadPool(2);var go=new CountDownLatch(1);
        try {var f=pool.submit(()->{go.await();return mutate(a,mutation(Kind.LEVEL_UP,0));});var g=pool.submit(()->{go.await();return mutate(b,mutation(Kind.LEVEL_UP,1));});go.countDown();
            var results=List.of(f.get(10,TimeUnit.SECONDS),g.get(10,TimeUnit.SECONDS));assertEquals(1,results.stream().filter(r->r==APPLIED).count());
        }finally{pool.shutdownNow();}
        db.sql("UPDATE heroic_artifact_state SET points=500 WHERE account_id=91001");
        assertEquals(APPLIED,mutate(a,mutation(Kind.RESET_LEVELS,0)));assertEquals(INSUFFICIENT_POINTS,mutate(b,mutation(Kind.RESET_LEVELS,0)));
        assertEquals(0,snapshot(a).points());assertEquals(1,snapshot(a).freeAp());
    }
    @Test public void renewalTargetsThirtyDaysAndDoesNotConsumeOnCooldown()throws Exception {
        var a=player(91001);onLogin(a);db.sql("UPDATE heroic_artifact_state SET points=5000 WHERE account_id=91001","UPDATE heroic_artifact_crystals SET expires_at="+(NOW+7*86400000L)+" WHERE account_id=91001 AND crystal_id=0");
        assertEquals(APPLIED,mutate(a,mutation(Kind.EXTEND_ONE,0)));assertEquals(4230,snapshot(a).points());assertEquals(NOW+30*86400000L,snapshot(a).crystals().get(0).expiresAt());
        assertEquals(INELIGIBLE,mutate(a,mutation(Kind.EXTEND_ONE,0)));assertEquals(4230,snapshot(a).points());
        db.sql("UPDATE heroic_artifact_crystals SET expires_at="+(NOW-1)+" WHERE account_id=91001");
        assertEquals(APPLIED,mutate(a,mutation(Kind.EXTEND_ALL,0)));assertEquals(1230,snapshot(a).points());
        assertTrue(snapshot(a).crystals().values().stream().allMatch(c->c.expiresAt()==NOW+30*86400000L));
    }
    @Test public void topThreeBossMissionsReplaceLowestAndDeduplicateAcrossCharacters()throws Exception {
        var a=player(91001);var b=player(91002);onLogin(a);
        for(int mob:new int[]{8850111,8870100,8820212})assertEquals(APPLIED,recordBossClear(a,mob));
        assertEquals(400,snapshot(a).points());assertEquals(INELIGIBLE,recordBossClear(b,8850111));
        assertEquals(APPLIED,recordBossClear(b,8881203));assertEquals(2100,snapshot(a).points()); // WZ rank16:1800, replaces100
        assertEquals(INELIGIBLE,recordBossClear(a,8881203));assertEquals(3,snapshot(a).missionProgress().entrySet().stream().filter(e->e.getKey()<0).count());
        b.setBossPractice(true);assertEquals(INELIGIBLE,recordBossClear(b,8880975));
    }
    @Test public void weeklyResetOccursOnceAndHuntingRewardsShareProgress()throws Exception {
        var a=player(91001);var b=player(91002);onLogin(a);
        assertEquals(APPLIED,recordProgress(a,"mobKill","kill-batch-a",2000));assertEquals(150,snapshot(a).points());
        assertEquals(INELIGIBLE,recordProgress(b,"mobKill","kill-batch-a",2000));assertEquals(APPLIED,recordProgress(b,"mobKill","kill-batch-b",3000));assertEquals(300,snapshot(a).points());
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-12T08:00:00Z"),ZoneOffset.UTC));onLogin(a);onLogin(b);
        assertEquals(400,snapshot(a).points());assertEquals(0,snapshot(b).mobCount());assertEquals(1,snapshot(b).attendance());
    }
    private EconomicTransaction fault(boolean committed){return new EconomicTransaction(()->{
        Connection real=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            if(!committed && m.getName().equals("prepareStatement") && ((String)args[0]).startsWith("UPDATE heroic_artifact_state"))throw new SQLException("After crystal update");
            try{var value=m.invoke(real,args);if(committed && m.getName().equals("commit"))throw new SQLException("Lost acknowledgment");return value;}
            catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });
    });}
    @Test public void rollbackAndLostAckKeepCrystalsAndApAtomic()throws Exception {
        var a=player(91001);onLogin(a);var before=snapshot(a);
        assertEquals(RETRY,mutate(a,mutation(Kind.LEVEL_UP,0),fault(false)));assertEquals(before,snapshot(a));
        assertEquals(APPLIED,mutate(a,mutation(Kind.LEVEL_UP,0),fault(true)));assertEquals(2,snapshot(a).crystals().get(0).level());assertEquals(0,snapshot(a).freeAp());
    }
    @Test public void unknownCommitQuarantinesHeroicCharacters()throws Exception {
        var a=player(91001);onLogin(a);var calls=new java.util.concurrent.atomic.AtomicInteger();
        var tx=new EconomicTransaction(()->{if(calls.incrementAndGet()>1)throw new SQLException("Offline reconciliation");Connection c=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            try{var v=m.invoke(c,args);if(m.getName().equals("commit"))throw new SQLException("Lost ACK");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });});
        assertEquals(RETRY,mutate(a,mutation(Kind.LEVEL_UP,0),tx));assertTrue(CharacterMutation.isQuarantined(a));
        var unsaved=WorldTestUtil.player(WorldType.Normal);assertEquals(INELIGIBLE,mutate(unsaved,mutation(Kind.LEVEL_UP,0)));
    }
    private Char interactive(int id)throws Exception {
        var chr=db.player(id,91001,90010,WorldType.Normal);chr.getAccount().setCompletedAccountQuests(new HashSet<>());
        chr.getQuestManager().getQuests().put(16013,new Quest(16013,QuestStatus.Completed));return chr;
    }
    @Test public void interactiveCharactersShareOneArtifactWithoutTheHeroicLock()throws Exception {
        var a=interactive(91001);var b=interactive(91002);onLogin(a);onLogin(b);
        assertEquals(snapshot(a),snapshot(b));assertEquals(100,snapshot(b).exp());assertEquals(100,snapshot(b).points());
        assertEquals(APPLIED,mutate(a,mutation(Kind.LEVEL_UP,0)));assertEquals(2,snapshot(b).crystals().get(0).level());
        var calls=new AtomicInteger();
        var tx=new EconomicTransaction(()->{if(calls.incrementAndGet()>1)throw new SQLException("Offline reconciliation");Connection c=db.open();return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(p,m,args)->{
            assertFalse("Interactive worlds never take the Heroic lock",CharacterMutation.LOCK.isHeldByCurrentThread());
            try{var v=m.invoke(c,args);if(m.getName().equals("commit"))throw new SQLException("Lost ACK");return v;}catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
        });});
        db.sql("UPDATE heroic_artifact_state SET points=1000 WHERE account_id=91001");assertEquals(RETRY,mutate(b,mutation(Kind.RESET_LEVELS,0),tx));assertFalse(CharacterMutation.isQuarantined(b));
    }
    private net.swordie.ms.connection.InPacket packet(int... values){var b=java.nio.ByteBuffer.allocate(values.length*4).order(java.nio.ByteOrder.LITTLE_ENDIAN);for(int v:values)b.putInt(v);return new InPacket(b.array());}
    @Test public void existingNativeHandlerUsesAuthorityAndRejectsMalformedRequests()throws Exception {
        var a=player(91001);var b=player(91002);onLogin(a);onLogin(b);
        UnionArtifactModule.handleUpdateRequest(a,packet(4,0));
        assertEquals(2,snapshot(a).crystals().get(0).level());assertEquals(0,UnionArtifactModule.getFreeAp(b));
        var before=snapshot(b);UnionArtifactModule.handleUpdateRequest(b,packet(2,0,80003519));
        UnionArtifactModule.handleUpdateRequest(b,packet(4,1,1234));assertEquals(before,snapshot(b));
        b.getQuestManager().getQuestById(503392).setProperty("level",60);assertEquals(1,UnionArtifactModule.getLevel(b));
    }
    @Test public void nativeExtensionRequestsCarryTheQuotedCostAndExtendAllPricesEveryCrystal()throws Exception {
        var a=player(91001);onLogin(a);long day=86_400_000L;
        db.sql("UPDATE heroic_artifact_state SET points=5000 WHERE account_id=91001",
                "UPDATE heroic_artifact_crystals SET expires_at="+(NOW+7*day)+" WHERE account_id=91001 AND crystal_id=0",
                "UPDATE heroic_artifact_crystals SET expires_at="+(NOW+29*day)+" WHERE account_id=91001 AND crystal_id=1",
                "UPDATE heroic_artifact_crystals SET expires_at="+(NOW+30*day-1_800_000)+" WHERE account_id=91001 AND crystal_id=2");
        UnionArtifactModule.handleUpdateRequest(a,packet(0,1,30));
        assertEquals("a quote below the price charges nothing",5000,snapshot(a).points());
        UnionArtifactModule.handleUpdateRequest(a,packet(0,0,770));
        assertEquals(4230,snapshot(a).points());assertEquals(NOW+30*day,snapshot(a).crystals().get(0).expiresAt());
        UnionArtifactModule.handleUpdateRequest(a,packet(1,50));
        assertEquals("Extend All charges the crystal extended half an hour ago too, as the client quotes",4180,snapshot(a).points());
        assertTrue(snapshot(a).crystals().values().stream().allMatch(c->c.expiresAt()==NOW+30*day));
    }
    /** 144EFF0D1: Extend All needs a crystal more than an hour short; the client refuses it otherwise, and so does the server. */
    @Test public void extendAllNeedsACrystalMoreThanAnHourShort()throws Exception {
        var a=player(91001);onLogin(a);long day=86_400_000L;
        db.sql("UPDATE heroic_artifact_state SET points=5000 WHERE account_id=91001",
                "UPDATE heroic_artifact_crystals SET expires_at="+(NOW+30*day-1_800_000)+" WHERE account_id=91001");
        UnionArtifactModule.handleUpdateRequest(a,packet(1,30));
        assertEquals(5000,snapshot(a).points());
    }
    /** Native 1450260B0: after Extend All the client shows the new expiry from a type 3 message, as it does for one crystal. */
    @Test public void extendAllTellsTheClientTheNewExpiry()throws Exception {
        var a=player(91001);onLogin(a);long day=86_400_000L;
        db.sql("UPDATE heroic_artifact_state SET points=5000 WHERE account_id=91001",
                "UPDATE heroic_artifact_crystals SET expires_at="+(NOW+7*day)+" WHERE account_id=91001");
        var channel=connectGatedClient(a);byte[] seed=new byte[4];
        UnionArtifactModule.handleUpdateRequest(a,packet(1,10));
        assertEquals("a refused Extend All sends no date",List.of(),extendAllDates(channel,seed));
        UnionArtifactModule.handleUpdateRequest(a,packet(1,2310));
        assertEquals(List.of(FileTime.fromEpochMillis(NOW+30*day).toClientFileTime()),extendAllDates(channel,seed));
    }
    private EmbeddedChannel connectGatedClient(Char chr){
        var channel=new EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,new byte[4],new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());chr.setClient(client);client.setFieldTestGate(true);return channel;
    }
    /** The dates of the Extend All messages the client got since the last call (high half first, as it reads them). */
    private List<Long> extendAllDates(EmbeddedChannel channel,byte[] seed){
        var dates=new ArrayList<Long>();
        for(ByteBuf frame=channel.readOutbound();frame!=null;frame=channel.readOutbound()){
            try{
                frame.skipBytes(4);byte[] body=new byte[frame.readableBytes()];frame.readBytes(body);
                MapleCrypto.encInit(seed[0],body,true);
                MapleCrypto.getNewIv(seed);
                var packet=new InPacket(body);
                if(packet.decodeShort()==OutHeader.UNION_ARTIFACT_QUEST_MSG.getValue() && packet.decodeInt()==3)dates.add(((long)packet.decodeInt()<<Integer.SIZE)|(packet.decodeInt()&0xFFFFFFFFL));
            }finally{frame.release();}
        }
        return dates;
    }
    @Test public void actualModuleLoginAndEncoderIgnoreStaleCharacterAndAccountCrystals()throws Exception {
        var a=player(91001);var b=player(91002);UnionArtifactModule.onLogin(a);UnionArtifactModule.onLogin(b);
        assertEquals(100,snapshot(b).points());assertEquals(1,snapshot(b).attendance());
        mutate(a,mutation(Kind.LEVEL_UP,0));b.getAccount().getUnionArtifacts().get(0).setLevel(5);
        var data=new InPacket(UnionArtifactPacket.result(b).getData());data.decodeShort();assertEquals(3,data.decodeInt());assertEquals(0,data.decodeInt());assertEquals(0,data.decodeInt());assertEquals(2,data.decodeInt());
    }
    @Test public void levelGainUnlocksCrystalAndApFromSameRevision()throws Exception {
        var a=player(91001);onLogin(a);db.sql("UPDATE heroic_artifact_state SET level=9,exp=2899 WHERE account_id=91001");
        assertEquals(APPLIED,recordProgress(a,"mobKill","level-up",2000));var state=snapshot(a);
        assertEquals(10,state.level());assertEquals(49,state.exp());assertEquals(12,state.freeAp());assertEquals(4,state.crystals().size());
        assertEquals(NOW+30L*86400000,state.crystals().get(3).expiresAt());
    }
    @Test public void successfulMobHookCountsSharedHuntingAndNativeMissionRecords()throws Exception {
        var a=player(91001);onLogin(a);db.sql("UPDATE heroic_artifact_state SET mob_count=1999 WHERE account_id=91001");
        var info=new MobInfo(100100);
        var mob=new Mob(100100){@Override public net.swordie.ms.loaders.containerclasses.MobInfo getMobInfo(){return info;} @Override public int getLevel(){return 200;}};mob.getDamageDone().put(a,1L);
        UnionArtifactModule.onMobKilled(mob);assertEquals(2000,snapshot(a).mobCount());assertEquals(150,snapshot(a).points());
        assertTrue(a.getQuestManager().getQuestById(503144).getProperty("missionState").startsWith("2"));
        recordBossClear(a,8850111);assertTrue(a.getQuestManager().getQuestById(503153).getProperty("missionState").startsWith("2"));
    }
    @Test public void expireRemovesActualSkillAndRenewalRestoresIt()throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        var a=player(91001);var old=SkillData.getSkillInfos().get(80003516);
        var info=new SkillInfo();info.setSkillId(80003516);info.setRootId(8000);info.setMaxLevel(10);
        SkillData.getSkillInfos().put(80003516,info);
        try {
            onLogin(a);assertEquals(3,a.getSkill(80003516).getCurrentLevel());
            ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(NOW+30L*86400000),ZoneOffset.UTC));
            a.checkAndRemoveExpiredItems();assertNull(a.getSkill(80003516));
            db.sql("UPDATE heroic_artifact_state SET points=3000 WHERE account_id=91001");assertEquals(APPLIED,mutate(a,mutation(Kind.EXTEND_ALL,0)));assertEquals(3,a.getSkill(80003516).getCurrentLevel());
        }finally {if(old==null)SkillData.getSkillInfos().remove(80003516);else SkillData.getSkillInfos().put(80003516,old);}
    }
    @Test public void actualClearHookCreditsWorldOnceAndRetainsDisconnectedParticipation()throws Exception {
        GameDataAssume.wz();
        db.migrate("V256_Character_Boss_Clears.sql","V262_Heroic_Reward_Points.sql");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());
        var a=player(91001);onLogin(a);var b=db.player(91002,91002,90011,WorldType.Reboot);b.getAccount().setCompletedAccountQuests(new HashSet<>());b.getQuestManager().getQuests().put(16013,new Quest(16013,QuestStatus.Completed));onLogin(b);
        for(var chr:List.of(a,b)){int id=chr.getId();db.sql("REPLACE INTO questmanagers(id) VALUES("+id+")","UPDATE characters SET questmanager="+id+" WHERE id="+id);chr.getQuestManager().setId(id);}
        var instance=new Instance(a);instance.getCharIds().add(b.getId());
        var field=new Field(100000000);field.setInstance(instance);
        var info=new MobInfo(8850111);
        var mob=new Mob(8850111){@Override public net.swordie.ms.loaders.containerclasses.MobInfo getMobInfo(){return info;}};mob.getDamageDone().put(a,1L);
        field.recordHeroicBossClear(mob);assertEquals(200,snapshot(a).points());assertEquals(200,snapshot(b).points());
        field.recordHeroicBossClear(mob);assertEquals(200,snapshot(b).points());
        a.setBossPractice(true);b.setBossPractice(true);var practice=new Instance(b);practice.getCharIds().add(a.getId());b.setInstance(practice);b.setInstance(null);field.setInstance(practice);
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.parse("2026-11-12T08:00:00Z"),ZoneOffset.UTC));field.recordHeroicBossClear(mob);assertEquals(200,snapshot(b).points());
    }
    @Test public void awardRequiresCallerTransactionAndRollsBackWithItsReceipt()throws Exception {
        var a=player(91001);onLogin(a);var before=snapshot(a);
        try(var c=db.open()){
            assertTrue(c.getAutoCommit());
            try{award(c,a,"test:auto",1000,500);fail("Autocommit cannot split the receipt and reward");}catch(SQLException expected){}
            c.setAutoCommit(false);assertTrue(award(c,a,"test:rollback",1000,500));c.rollback();
        }
        assertEquals(before,snapshot(a));assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_artifact_receipts WHERE receipt_key LIKE 'test:%'"));
    }
}
