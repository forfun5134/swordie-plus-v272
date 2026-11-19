package net.swordie.ms.client.character;

import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.instance.instancehelper.events.UrsusInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.pq.PartyQuestRecords;
import org.junit.*;
import java.time.*;
import static org.junit.Assert.*;

public class UrsusRewardsTest {
    @Rule public net.swordie.ms.mockutil.StandInDatabase db=new StandInDatabase();
    @After public void restore(){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    @Test public void goldenTimeIsAlwaysOnAndPaysTripleWithoutStacking(){
        var zone=ZoneId.of("America/Los_Angeles");ResetClock.useForTest(zone,Clock.systemUTC());
        for(int hour:new int[]{0,1,5,12,18,22,23}){
            long instant=LocalDate.of(2026,11,5).atTime(hour,0).atZone(zone).toInstant().toEpochMilli();
            assertTrue(UrsusRewards.isGoldenTime(instant));assertTrue(UrsusRewards.captureClear(0,instant).golden());
        }
        assertEquals(3,UrsusRewards.MESO_MULTIPLIER);
        assertEquals(3*UrsusRewards.quote(200,0,false,1),UrsusRewards.quote(200,0,true,1));
        assertEquals(63_180_000L,UrsusRewards.quote(200,0,true,1));
    }
    @Test public void ownerSuppliedBaselineScalesExactlyOnce()throws Exception{
        var ranks=java.util.List.of("SSS","SS","S","A","B","C","D","E");
        for(String row:java.nio.file.Files.readAllLines(java.nio.file.Path.of("src/test/resources/heroic-v271/ursus-payouts.tsv"))){
            if(row.startsWith("#") || row.startsWith("level"))continue;var cells=row.split("\t");int level=Integer.parseInt(cells[0]),rank=ranks.indexOf(cells[1]);
            long normal=Long.parseLong(cells[2]);assertEquals(row,normal,UrsusRewards.quote(level,rank,false,1));assertEquals(row,2*normal,UrsusRewards.quote(level,rank,false,2));assertEquals(row,3*normal,UrsusRewards.quote(level,rank,true,1));
        }
    }
    @Test public void tableCoversEverySupportedLevelAndGradeWithOneHeroicFactor(){
        var rows=DataTable.read("heroic-ursus-payouts").rows();assertEquals(201*8,rows.size());
        var keys=new java.util.HashSet<String>();for(var row:rows){assertTrue(keys.add(row.i("level")+":"+row.str("rank")));assertEquals("strategywiki-fixed-v1",row.str("source_key"));}
        for(int level=100;level<=300;level++)for(int rank=0;rank<8;rank++){
            long normal=UrsusRewards.quote(level,rank,false,1),golden=UrsusRewards.quote(level,rank,true,1);
            assertEquals(normal*3,UrsusRewards.quote(level,rank,false,3));assertEquals(normal*3,golden);
        }
    }
    @Test public void savedRateContractRejectsFractionalAndInvalidValues(){
        assertFalse(ServerRates.Rate.MESO.isDecimal());
        for(double rate:new double[]{0,-1,0.5,1.5,Double.NaN,Double.POSITIVE_INFINITY,10001,Double.MAX_VALUE}){
            try{UrsusRewards.quote(200,0,false,rate);fail("Invalid saved-rate contract accepted: "+rate);}catch(IllegalArgumentException expected){}
        }
    }
    @Test public void interactiveAmountsAndFailedRunEntryConsumptionAreUnchanged(){
        GameDataAssume.wz();
        double previous=ServerRates.get(ServerRates.Rate.MESO);ServerRates.putActive(ServerRates.Rate.MESO,2);
        try{
            ResetClock.useForTest(ZoneOffset.UTC,Clock.fixed(Instant.parse("2026-11-05T12:00:00Z"),ZoneOffset.UTC));
            assertEquals(60_000_000,UrsusInstanceHelper.getMesoReward(200,0));
            var player=WorldTestUtil.player(WorldType.Normal);player.getAvatarData().getCharacterStat().setLevel((short)200);
            assertFalse(UrsusRewards.handles(player));assertEquals(UrsusRewards.Result.NOTHING_PENDING,UrsusRewards.claimPending(player));
            // one fight a day since f2f0cc7af, read from Etc.wz BossParty.img
            int daily=1;assertEquals(daily,UrsusInstanceHelper.dailyEntries());
            for(int entry=0;entry<daily;entry++){assertNull(UrsusInstanceHelper.getEntryBlocker(player));UrsusInstanceHelper.recordEntries(player);assertEquals(daily-1-entry,UrsusInstanceHelper.getRemainingEntries(player));}
            assertNotNull(UrsusInstanceHelper.getEntryBlocker(player));
            assertEquals(0,PartyQuestRecords.getClears(player,"ursus"));
            ResetClock.useForTest(ZoneOffset.UTC,Clock.fixed(Instant.parse("2026-11-06T00:00:00Z"),ZoneOffset.UTC));assertEquals(daily,UrsusInstanceHelper.getRemainingEntries(player));
        }finally{ServerRates.putActive(ServerRates.Rate.MESO,previous);}
    }
    @Test public void elapsedRanksAndFightConfigurationStayUnchanged(){
        int[] boundaries={5,8,12,17,23,30,40};
        for(int i=0;i<boundaries.length;i++){
            assertEquals(i,UrsusInstanceHelper.rankForElapsedMillis(boundaries[i]*60000L-1));
            assertEquals(i+1,UrsusInstanceHelper.rankForElapsedMillis(boundaries[i]*60000L));
        }
        assertEquals(100,UrsusInstanceHelper.MIN_LEVEL);assertEquals(6,UrsusInstanceHelper.MAX_PARTY);assertEquals(3,UrsusInstanceHelper.DAILY_ENTRIES);
        assertEquals(80,UrsusInstanceHelper.LIVES);assertEquals(3600,UrsusInstanceHelper.TIME_LIMIT_SECONDS);
        assertEquals(970072200,UrsusInstanceHelper.ENTRY_MAP);assertEquals(970072000,UrsusInstanceHelper.BATTLE_MAP);assertEquals(970072100,UrsusInstanceHelper.EXIT_MAP);
    }
}
