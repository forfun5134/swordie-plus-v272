package net.swordie.ms.client.character;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.time.*;
import java.util.*;
import static org.junit.Assert.*;

public class CharacterBossClearsTest {
    @Rule public StandInDatabase db=new StandInDatabase();
    // the world's setting
    @Before public void settings(){
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.BOSS_COOLDOWNS,true));}
    @After public void restore(){FeatureOverrides.clear();ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    @Test public void resetBoundaryAcrossDst(){
        var zone=ZoneId.of("America/Los_Angeles");var now=ZonedDateTime.of(2026,10,29,0,0,0,0,zone);
        ResetClock.useForTest(zone,Clock.fixed(now.toInstant(),zone));
        assertEquals(169L*3600_000,CharacterBossClears.nextReset(BossCooldown.Lotus)-now.toInstant().toEpochMilli());
        ResetClock.useForTest(zone,Clock.fixed(Instant.ofEpochMilli(CharacterBossClears.nextReset(BossCooldown.Lotus)),zone));
        assertEquals("2026-11-12",ResetClock.wallTime(CharacterBossClears.nextReset(BossCooldown.Lotus)).toLocalDate().toString());
    }
    @Test public void practiceDoesNotCreateEntryOrClear(){
        var chr=WorldTestUtil.player(WorldType.Reboot);chr.setBossPractice(true);
        assertFalse(CharacterBossClears.recordClear(chr,BossCooldown.Lotus));CharacterBossClears.recordEntry(chr,BossCooldown.Lotus);
        assertTrue(db.saved.isEmpty());
    }
    @Test public void interactiveStillUsesAccountState(){
        var chr=WorldTestUtil.player(WorldType.Normal);chr.getAccount().setBossCooldowns(new HashSet<>());
        assertTrue(CharacterBossClears.isAvailable(chr,BossCooldown.Lotus));CharacterBossClears.recordClear(chr,BossCooldown.Lotus);
        assertFalse(CharacterBossClears.isAvailable(chr,BossCooldown.LotusHard));assertEquals(1,chr.getAccount().getBossCooldowns().size());
    }
    @Test public void durableClearPrecedesDeathAndRewards(){
        var field=new Field(100000000){
            @Override public void recordHeroicBossClear(net.swordie.ms.life.mob.Mob mob){throw new IllegalStateException("Injected unavailable clear persistence");}
        };
        var mob=new Mob(8950002){
            @Override public net.swordie.ms.loaders.containerclasses.MobInfo getMobInfo(){return new MobInfo(8950002);}
            @Override public void dropDrops(){fail("No rewards before clear persistence");}
        };
        mob.setField(field);mob.setHp(0);
        try{mob.die(true);fail("Expected persistence failure");}catch(IllegalStateException expected){}
        assertFalse(mob.isDead());assertEquals(1,mob.getHp());
    }
}
