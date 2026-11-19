package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.time.*;
import java.util.*;
import static org.junit.Assert.*;

public class FamiliarGaugeIntegrationTest {
    @Rule public HeroicTestDatabase db=new HeroicTestDatabase();
    private static final long NOW=Instant.parse("2026-11-05T20:00:00Z").toEpochMilli();
    @Before public void setup()throws Exception {
        db.migrate("V254_Heroic_Economic_Transactions.sql","V267_Heroic_Familiar_Progression.sql");
        db.sql("DELETE FROM heroic_familiar_progression WHERE character_id=92002","DELETE FROM heroic_economic_receipts WHERE scope_key='familiar:92002'","DELETE FROM heroic_economic_locks WHERE scope_key='familiar:92002'");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE,true));time(NOW);
    }
    @After public void restore(){FeatureOverrides.clear();ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.systemUTC());}
    private void time(long now){ResetClock.useForTest(ResetClock.DEFAULT_ZONE,Clock.fixed(Instant.ofEpochMilli(now),ZoneOffset.UTC));}
    private Char player()throws Exception {
        var chr=db.player(92002,92002,92002,WorldType.Reboot);chr.getQuestManager().setId(92002);
        db.sql("DELETE FROM quests WHERE questmanager_id=92002","REPLACE INTO questmanagers(id) VALUES(92002)","UPDATE characters SET questmanager=92002 WHERE id=92002");
        chr.getFamiliarCodexManager().setFamiliars(new HashSet<>());var f=new Familiar(100100,"",chr,0);f.setId(920021);chr.addFamiliar(f);
        chr.getFamiliarCodexManager().setActiveFamiliars(new int[]{920021,0,0});return chr;
    }
    @Test public void heartbeatRoundingDoesNotChargeTwiceAndEndingRoundsDown()throws Exception {
        var chr=player();assertTrue(FamiliarGauge.start(chr));
        time(NOW+30000);assertTrue(FamiliarGauge.pulse(chr));assertEquals(1993,chr.getFamiliarCodexManager().getSummonGauge());
        time(NOW+60000);assertTrue(FamiliarGauge.pulse(chr));assertEquals(1985,chr.getFamiliarCodexManager().getSummonGauge());
        time(NOW+90000);assertTrue(FamiliarGauge.end(chr));assertEquals(1978,chr.getFamiliarCodexManager().getSummonGauge());
        chr.getFamiliarCodexManager().setSummonGauge(2000);FamiliarGauge.onLogin(chr);assertEquals(1978,chr.getFamiliarCodexManager().getSummonGauge());
    }
    @Test public void combinedDefenseUsesVerifiedTiersAndHighLegacyStatsStayBounded()throws Exception {
        assertEquals(15,FamiliarGauge.rate(0));assertEquals(15,FamiliarGauge.rate(19));assertEquals(14,FamiliarGauge.rate(20));
        assertEquals(13,FamiliarGauge.rate(40));assertEquals(12,FamiliarGauge.rate(60));assertEquals(11,FamiliarGauge.rate(80));assertEquals(10,FamiliarGauge.rate(100));
        assertEquals(10,FamiliarGauge.rate(9999));
        var chr=player();chr.getFamiliarByID(920021).setDefense(40);assertTrue(FamiliarGauge.start(chr));time(NOW+60000);FamiliarGauge.end(chr);assertEquals(1987,chr.getFamiliarCodexManager().getSummonGauge());
    }
    @Test public void nativeBaseDefenseCountsTowardTheDrainThreshold()throws Exception {
        var chr=player();chr.getFamiliarByID(920021).setDefense(19);
        FamiliarGauge.start(chr);time(NOW+60000);FamiliarGauge.end(chr);assertEquals(1986,chr.getFamiliarCodexManager().getSummonGauge());
    }
    @Test public void essenceConsumesTheOwnedStackOnceAndRestoresDurableGauge()throws Exception {
        var chr=player();FamiliarGauge.onLogin(chr);
        db.sql("UPDATE heroic_familiar_progression SET summon_gauge=500 WHERE character_id=92002",
                "DELETE FROM items WHERE inventoryid=920022","REPLACE INTO inventories(id,type,slots) VALUES(920022,2,24)","UPDATE characters SET consumeinventory=920022 WHERE id=92002");
        chr.getConsumeInventory().setId(920022);chr.getConsumeInventory().setSlots(24);
        var item=new Item(ItemConstants.FAMILIAR_ESSENCE,1,0,FileTime.MAX_TIME(),InvType.CONSUME,false,Item.Type.ITEM);
        item.setId(92002999);item.setQuantity(3);item.setInventory(chr.getConsumeInventory());item.setInit(true);chr.getConsumeInventory().getItems().add(item);
        var q=new net.swordie.orm.dao.ItemDao().snapshotForTransaction(item);try(var c=db.open()){EconomicTransaction.update(c,q.getQuery(),q.getArgs());}item.setInit(false);item.setLastSavedHash();
        assertFalse(FamiliarGauge.useEssence(chr,2,10));nativeEssence(chr,10);
        assertEquals(1500,chr.getFamiliarCodexManager().getSummonGauge());assertEquals(2,item.getQuantity());
        nativeEssence(chr,10);assertEquals(2,item.getQuantity());
        assertTrue(FamiliarGauge.useEssence(chr,1,11));assertEquals(2000,chr.getFamiliarCodexManager().getSummonGauge());
        assertFalse(FamiliarGauge.useEssence(chr,1,12));assertEquals(1,item.getQuantity());
        FamiliarGauge.onLogin(chr);assertEquals(2000,chr.getFamiliarCodexManager().getSummonGauge());
        assertEquals(1,db.scalar("SELECT quantity FROM items WHERE id=92002999"));
    }
    private void nativeEssence(Char chr,int tick) {
        chr.getAvatarData().getCharacterStat().setHp(50);
        chr.setField(new Field(100000000){@Override public net.swordie.ms.loaders.containerclasses.FieldInfo getInfo(){return new FieldInfo(100000000);}});
        chr.getField().setChannelInstance(new Channel(WorldId.Bera,1));
        var client=new Client(null,new byte[4],new byte[4]);client.setChr(chr);client.setWorldId((byte)chr.getAccount().getWorldId());
        var packet=new OutPacket();packet.encodeInt(tick);packet.encodeShort(1);packet.encodeInt(ItemConstants.FAMILIAR_ESSENCE);packet.encodeInt(1);
        ItemHandler.handleUserStatChangeItemUseRequest(client,new InPacket(packet.getData()));
    }
    @Test public void exhaustionBlocksSummoningAndResetRefillsOnceAcrossDst()throws Exception {
        var chr=player();FamiliarGauge.onLogin(chr);
        db.sql("UPDATE heroic_familiar_progression SET summon_gauge=0,gauge_day='2026-11-01' WHERE character_id=92002");
        time(Instant.parse("2026-11-01T08:30:00Z").toEpochMilli());assertFalse(FamiliarGauge.start(chr));
        time(Instant.parse("2026-11-01T09:30:00Z").toEpochMilli());assertFalse(FamiliarGauge.start(chr));
        time(Instant.parse("2026-11-02T08:00:00Z").toEpochMilli());assertTrue(FamiliarGauge.start(chr));
        time(Instant.parse("2026-11-02T08:01:00Z").toEpochMilli());FamiliarGauge.end(chr);assertEquals(1985,chr.getFamiliarCodexManager().getSummonGauge());
        FamiliarGauge.onLogin(chr);assertEquals(1985,chr.getFamiliarCodexManager().getSummonGauge());
    }
    @Test public void recoveryChargesOnlyPersistedActiveTimeAndContinuousResetChargesNewDay()throws Exception {
        var chr=player();FamiliarGauge.start(chr);time(NOW+30000);FamiliarGauge.pulse(chr);
        time(NOW+3600000);FamiliarGauge.onLogin(chr);assertEquals(1993,chr.getFamiliarCodexManager().getSummonGauge());
        time(Instant.parse("2026-11-06T07:59:00Z").toEpochMilli());FamiliarGauge.start(chr);
        time(Instant.parse("2026-11-06T08:01:00Z").toEpochMilli());FamiliarGauge.pulse(chr);assertEquals(1985,chr.getFamiliarCodexManager().getSummonGauge());
    }
    private net.swordie.ms.client.character.EconomicTransaction fault(boolean lostAck,boolean unavailable) {
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        return new EconomicTransaction(()->{
            if(unavailable && calls.incrementAndGet()>1)throw new java.sql.SQLException("Recovery offline");
            var real=db.open();return (java.sql.Connection)java.lang.reflect.Proxy.newProxyInstance(java.sql.Connection.class.getClassLoader(),new Class[]{java.sql.Connection.class},(p,m,a)->{
                if(!lostAck && m.getName().equals("prepareStatement") && ((String)a[0]).startsWith("INSERT INTO heroic_economic_receipts"))throw new java.sql.SQLException("Before receipt");
                try{Object value=m.invoke(real,a);if(lostAck && m.getName().equals("commit"))throw new java.sql.SQLException("Lost acknowledgement");return value;}
                catch(java.lang.reflect.InvocationTargetException e){throw e.getCause();}
            });
        });
    }
    @Test public void confirmedLostAcknowledgementSettlesExactlyOnce()throws Exception {
        var chr=player();FamiliarGauge.start(chr);time(NOW+30000);
        assertTrue(FamiliarGauge.apply(chr,FamiliarGauge.Action.END,fault(true,false)));assertEquals(1993,chr.getFamiliarCodexManager().getSummonGauge());
        assertTrue(FamiliarGauge.end(chr));assertEquals(1993,chr.getFamiliarCodexManager().getSummonGauge());
        FamiliarGauge.start(chr);time(NOW+60000);FamiliarGauge.end(chr);assertEquals(1985,chr.getFamiliarCodexManager().getSummonGauge());
    }
    @Test public void unknownCommitAllowsLogoutAndRecoversTheCommittedActiveTime()throws Exception {
        var chr=player();FamiliarGauge.start(chr);time(NOW+30000);
        assertFalse(FamiliarGauge.apply(chr,FamiliarGauge.Action.PULSE,fault(true,true)));
        assertTrue(CharacterMutation.isQuarantined(chr));
        chr.getFamiliarCodexManager().suspendGauge();assertFalse(chr.getFamiliarCodexManager().hasGaugeSession());
        time(NOW+3600000);var reconnected=player();FamiliarGauge.onLogin(reconnected);assertEquals(1993,reconnected.getFamiliarCodexManager().getSummonGauge());
    }
    @Test public void failedGaugeCommitDoesNotPublishOrPreventLogout()throws Exception {
        var chr=player();FamiliarGauge.start(chr);time(NOW+30000);
        assertFalse(FamiliarGauge.apply(chr,FamiliarGauge.Action.END,fault(false,false)));
        assertEquals(2000,chr.getFamiliarCodexManager().getSummonGauge());
        chr.getFamiliarCodexManager().suspendGauge();assertFalse(chr.getFamiliarCodexManager().hasGaugeSession());
        assertEquals(2000,db.scalar("SELECT summon_gauge FROM heroic_familiar_progression WHERE character_id=92002"));
    }
    @Test public void defenseChangesKeepFractionalConsumptionUntilRecall()throws Exception {
        var chr=player();var familiar=chr.getFamiliarByID(920021);familiar.setDefense(18);FamiliarGauge.start(chr);
        time(NOW+30000);familiar.setDefense(19);FamiliarGauge.pulse(chr);
        time(NOW+60000);FamiliarGauge.pulse(chr);assertEquals(1986,chr.getFamiliarCodexManager().getSummonGauge());
        FamiliarGauge.end(chr);assertEquals(1986,chr.getFamiliarCodexManager().getSummonGauge());
        FamiliarGauge.start(chr);time(NOW+90000);familiar.setDefense(0);FamiliarGauge.pulse(chr);
        time(NOW+120000);FamiliarGauge.end(chr);assertEquals(1971,chr.getFamiliarCodexManager().getSummonGauge());
    }
    @Test public void minuteSettlementsDropTheUnusedFraction()throws Exception {
        var chr=player();assertTrue(FamiliarGauge.start(chr));
        time(NOW+50000);assertTrue(FamiliarGauge.settle(chr));assertEquals(1988,chr.getFamiliarCodexManager().getSummonGauge());
        time(NOW+110000);assertTrue(FamiliarGauge.settle(chr));assertEquals(1973,chr.getFamiliarCodexManager().getSummonGauge());
        time(NOW+112000);assertTrue(FamiliarGauge.end(chr));assertEquals(1973,chr.getFamiliarCodexManager().getSummonGauge());
        assertTrue(FamiliarGauge.start(chr));time(NOW+114000);assertTrue(FamiliarGauge.end(chr));assertEquals(1972,chr.getFamiliarCodexManager().getSummonGauge());
    }
}
