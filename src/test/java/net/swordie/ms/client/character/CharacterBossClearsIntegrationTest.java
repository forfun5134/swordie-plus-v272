package net.swordie.ms.client.character;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class CharacterBossClearsIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    @Before public void setup()throws Exception{
        db.migrate("V156_Server_Features.sql","V254_Heroic_Economic_Transactions.sql","V256_Character_Boss_Clears.sql");
        db.sql("DELETE FROM heroic_boss_clears","DELETE FROM heroic_boss_entries","DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'boss:%'","DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'boss:%'");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.BOSS_COOLDOWNS,true));
    }
    @After public void restore()throws Exception{FeatureOverrides.clear();ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private Char player(int id)throws Exception{return db.player(id,90301,90003,WorldType.Reboot);}
    @Test public void alternateCharacterSharedDifficultyAndRelog()throws Exception{
        var alice=player(90301);var bob=player(90302);
        assertTrue(CharacterBossClears.recordClear(alice,BossCooldown.Lotus));assertFalse(CharacterBossClears.isAvailable(alice,BossCooldown.LotusHard));
        assertTrue(CharacterBossClears.isAvailable(bob,BossCooldown.Lotus));assertFalse(CharacterBossClears.recordClear(alice,BossCooldown.LotusHard));
        assertFalse(CharacterBossClears.isAvailable(player(90301),BossCooldown.LotusExtreme));
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
    }
    @Test public void unfinishedEntryNeverRecordsAClearAndReentersAtOnce()throws Exception{
        var alice=player(90301);
        CharacterBossClears.recordEntry(alice,BossCooldown.Lotus);
        assertTrue(CharacterBossClears.isAvailable(alice,BossCooldown.LotusHard));assertTrue(CharacterBossClears.isAvailable(alice,BossCooldown.Lotus));
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
    }
    @Test public void concurrentClearCallbacksRecordOnceAndOtherCharacterCanClear()throws Exception{
        var alice=player(90301);var bob=player(90302);var pool=Executors.newFixedThreadPool(3);var start=new CountDownLatch(1);
        try{
            var a=pool.submit(()->{start.await();return CharacterBossClears.recordClear(alice,BossCooldown.Lotus);});
            var b=pool.submit(()->{start.await();return CharacterBossClears.recordClear(alice,BossCooldown.LotusHard);});
            var c=pool.submit(()->{start.await();return CharacterBossClears.recordClear(bob,BossCooldown.Lotus);});start.countDown();
            assertNotEquals(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));assertTrue(c.get(10,TimeUnit.SECONDS));
            assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
        }finally{pool.shutdownNow();}
    }
    @Test public void resetAndAdminClearPermitAnotherClear()throws Exception{
        var alice=player(90301);assertTrue(CharacterBossClears.recordClear(alice,BossCooldown.Lotus));
        long next=CharacterBossClears.nextReset(BossCooldown.Lotus);ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(next),ZoneOffset.UTC));
        assertTrue(CharacterBossClears.isAvailable(alice,BossCooldown.Lotus));assertTrue(CharacterBossClears.recordClear(alice,BossCooldown.Lotus));
        CharacterBossClears.resetAll(alice);assertTrue(CharacterBossClears.isAvailable(alice,BossCooldown.Lotus));assertTrue(CharacterBossClears.recordClear(alice,BossCooldown.Lotus));
    }
    @Test public void clearRejectsIncorrectOwner()throws Exception{
        var alice=player(90301);alice.setUserId(77);
        try{CharacterBossClears.recordClear(alice,BossCooldown.Lotus);fail("Owner mismatch must fail");}catch(IllegalStateException expected){}
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
    }
    @Test public void scriptEntryAndCooldownDisplayUseCharacterState()throws Exception{
        var alice=player(90301);var bob=player(90302);
        var sm=new ScriptManagerImpl(alice);
        // an unfinished entry locks nothing since c03388482 (GMS), so only the clear shows a cooldown
        sm.setBossCooldown(BossCooldown.Lotus);
        assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_boss_entries"));assertFalse(sm.isOnBossCooldown(BossCooldown.LotusHard));
        assertTrue(CharacterBossClears.recordClear(alice,BossCooldown.Lotus));assertTrue(sm.isOnBossCooldown(BossCooldown.LotusHard));
        assertTrue(sm.getRemainingBossCooldownMinutes(BossCooldown.Lotus)>0);
        assertFalse(new ScriptManagerImpl(bob).isOnBossCooldown(BossCooldown.Lotus));
        assertTrue(alice.getAccount().getBossCooldowns().isEmpty());
    }
    private void clearCallback(Char chr,int mobId)throws Exception{
        clearCallback(chr,mobId,null);
    }
    private void clearCallback(Char chr,int mobId,net.swordie.ms.world.field.instance.Instance instance)throws Exception{
        var info=new MobInfo(mobId);
        var mob=new Mob(mobId){@Override public net.swordie.ms.loaders.containerclasses.MobInfo getMobInfo(){return info;}};
        mob.getDamageDone().put(chr,1L);
        var field=new Field(100000000);
        field.setInstance(instance);if(instance==null)field.setChannelInstance(new Channel(WorldId.Bera,1));
        field.recordHeroicBossClear(mob);
    }
    @Test public void actualClearCallbackRecordsOnlyHeroicCharacterAndSkipsPractice()throws Exception{
        var alice=player(90301);clearCallback(alice,8950002);clearCallback(alice,8950002);
        assertFalse(CharacterBossClears.isAvailable(alice,BossCooldown.LotusHard));assertTrue(alice.getAccount().getBossCooldowns().isEmpty());
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
        var bob=player(90302);bob.setBossPractice(true);clearCallback(bob,8950002);
        assertEquals(1,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
    }
    @Test public void blackMageChestRecordsMonthlyClear()throws Exception{
        var alice=player(90301);clearCallback(alice,BossConstants.BLACK_MAGE_GENESIS_CRUX);
        assertFalse(CharacterBossClears.isAvailable(alice,BossCooldown.BlackMage));
        assertEquals(CharacterBossClears.nextReset(BossCooldown.BlackMage),db.scalar("SELECT reset_at FROM heroic_boss_clears WHERE character_id=90301"));
    }
    @Test public void leftParticipantIsRecordedButPracticeAdmissionNeverIs()throws Exception{
        var alice=player(90301);var bob=player(90302);
        var instance=new Instance(alice);instance.getCharIds().add(bob.getId());
        clearCallback(alice,8950002,instance);assertEquals(2,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
        CharacterBossClears.resetAll(alice);CharacterBossClears.resetAll(bob);
        alice.setBossPractice(true);var practice=new Instance(alice);
        alice.setInstance(practice);alice.setInstance(null);assertFalse(alice.isBossPractice());
        clearCallback(alice,8950002,practice);assertEquals(0,db.scalar("SELECT COUNT(*) FROM heroic_boss_clears"));
    }
}
