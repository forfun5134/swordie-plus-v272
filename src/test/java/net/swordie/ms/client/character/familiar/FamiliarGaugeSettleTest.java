package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Map;

import static org.junit.Assert.*;

/** GMS v272 Summon Gauge: 14 a minute for three familiars of 20-21 PDD, settled per interval and rounded down. */
public class FamiliarGaugeSettleTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void bera() { FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of()); }
    @After public void restore() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static final long NOW = Instant.parse("2026-11-18T08:00:00Z").toEpochMilli();

    private static void time(long now) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.ofEpochMilli(now), ZoneOffset.UTC));
    }

    /** One familiar of PDD 0: 15 a minute. */
    private static FamiliarCodexManager summoner(WorldType type) {
        time(NOW);
        Char chr = WorldTestUtil.player(type);
        FamiliarCodexManager fcm = chr.getFamiliarCodexManager();
        fcm.setFamiliars(new HashSet<>());
        Familiar f = new Familiar(100100, "", chr, 0);
        f.setId(920021);
        chr.addFamiliar(f);
        fcm.setActiveFamiliars(new int[]{920021, 0, 0});
        chr.getQuestManager().setHiddenRecord(FamiliarCodexManager.GAUGE_DAY_QR, ResetClock.today().toString());
        fcm.setSummonGauge(2000);
        return fcm;
    }

    /** 272 End Bosses: three familiars of PDD 4, 8, 8 (combined 23 with the base 1 each). */
    private static final int END_BOSSES_RATE = FamiliarGauge.rate(23);
    /** Erel Light: three familiars of PDD 6, 8, 7. */
    private static final int EREL_LIGHT_RATE = FamiliarGauge.rate(24);

    @Test public void bothGmsSamplesDrainFourteenAMinute() {
        assertEquals(14, END_BOSSES_RATE);
        assertEquals(14, EREL_LIGHT_RATE);
    }

    /** Summon 18:37:56.43, leave 18:38:54.378 (1987), periodic 18:39:59.221 (1973), leave 18:40:11.434 (1971), recall 18:40:22.425 (1970). */
    @Test public void eachSettlementDropsTheUnusedFractionAsGms() {
        int gauge = 2000;
        gauge = FamiliarGauge.remaining(gauge, 0, 57_952, END_BOSSES_RATE);
        assertEquals(1987, gauge);
        gauge = FamiliarGauge.remaining(gauge, 0, 60_957, END_BOSSES_RATE);
        assertEquals(1973, gauge);
        gauge = FamiliarGauge.remaining(gauge, 0, 12_213, END_BOSSES_RATE);
        assertEquals(1971, gauge);
        gauge = FamiliarGauge.remaining(gauge, 0, 7_442, END_BOSSES_RATE);
        assertEquals(1970, gauge);
        assertEquals("one carried anchor would have shown 1968", 1968,
                FamiliarGauge.remaining(2000, 0, 57_952 + 60_957 + 12_213 + 7_442, END_BOSSES_RATE));
    }

    /** Erel Light 18:58:16.982 enter, 18:59:20.221 (1938), 19:00:20.821 (1924), 19:00:42.089 leave (1920). */
    @Test public void minuteSettlementsMatchErelLight() {
        int gauge = FamiliarGauge.remaining(1952, 0, 63_239, EREL_LIGHT_RATE);
        assertEquals(1938, gauge);
        gauge = FamiliarGauge.remaining(gauge, 0, 60_600, EREL_LIGHT_RATE);
        assertEquals(1924, gauge);
        assertEquals(1920, FamiliarGauge.remaining(gauge, 0, 21_268, EREL_LIGHT_RATE));
        assertEquals(60_000, FamiliarGauge.SETTLE_MS);
    }

    @Test public void theGaugeNeverGoesBelowZero() {
        assertEquals(0, FamiliarGauge.remaining(5, 0, 3_600_000, 15));
        assertEquals(1, FamiliarGauge.remaining(5, 4 * 60_000L, 59_999, 1));
    }

    @Test public void drainIsTheDefaultAndTheSettingKeepsItFull() {
        var chr = WorldTestUtil.player(WorldType.Normal);
        assertTrue(FamiliarPolicy.gaugeDrains(chr));
        assertFalse(FamiliarPolicy.officialLike(chr));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.FAMILIAR_SUMMON_GAUGE, false));
        assertFalse(FamiliarPolicy.gaugeDrains(chr));
        assertFalse(FamiliarPolicy.gaugeDrains(null));
        assertEquals(true, ServerFeatures.Feature.FAMILIAR_SUMMON_GAUGE.getDefaultValue());
    }

    @Test public void normalWorldsKeepTheGaugeInMemoryAndSettleEachMinute() {
        FamiliarCodexManager fcm = summoner(WorldType.Normal);
        assertTrue(FamiliarPolicy.localGauge(fcm.getChr()));
        assertTrue(fcm.startLocalGauge());
        time(NOW + 59_000);
        assertTrue(fcm.tickLocalGauge());
        assertEquals(2000, fcm.getSummonGauge());
        time(NOW + 61_000);
        assertTrue(fcm.tickLocalGauge());
        assertEquals(1985, fcm.getSummonGauge());
        time(NOW + 121_000);
        assertTrue(fcm.tickLocalGauge());
        assertEquals(1970, fcm.getSummonGauge());
        assertFalse(fcm.hasGaugeSession());
    }

    @Test public void aRecallKeepsTheUnusedFractionForTheNextSummon() {
        FamiliarCodexManager fcm = summoner(WorldType.Normal);
        assertTrue(fcm.startLocalGauge());
        time(NOW + 2_000);
        fcm.settleLocalGauge(true);
        assertEquals(2000, fcm.getSummonGauge());
        assertTrue(fcm.startLocalGauge());
        time(NOW + 4_000);
        fcm.settleLocalGauge(true);
        assertEquals(1999, fcm.getSummonGauge());
    }

    @Test public void anEmptyGaugeSendsTheFamiliarsBackAndBlocksSummons() {
        FamiliarCodexManager fcm = summoner(WorldType.Normal);
        fcm.setSummonGauge(10);
        assertTrue(fcm.startLocalGauge());
        time(NOW + 39_999);
        assertTrue(fcm.tickLocalGauge());
        assertEquals(10, fcm.getSummonGauge());
        time(NOW + 40_000);
        assertFalse(fcm.tickLocalGauge());
        assertEquals(0, fcm.getSummonGauge());
        assertFalse(fcm.startLocalGauge());
    }

    @Test public void theDailyResetRefillsOnceADay() {
        FamiliarCodexManager fcm = summoner(WorldType.Normal);
        fcm.setSummonGauge(300);
        fcm.onNewDay();
        assertEquals(300, fcm.getSummonGauge());
        time(NOW + 86_400_000L);
        fcm.onNewDay();
        assertEquals(2000, fcm.getSummonGauge());
        fcm.setSummonGauge(300);
        fcm.onNewDay();
        assertEquals(300, fcm.getSummonGauge());
    }

    @Test public void essenceRestoresHalfUnlessFull() {
        FamiliarCodexManager fcm = summoner(WorldType.Normal);
        assertFalse(fcm.restoreGauge(1000));
        fcm.setSummonGauge(700);
        assertTrue(fcm.restoreGauge(1000));
        assertEquals(1700, fcm.getSummonGauge());
        assertTrue(fcm.restoreGauge(1000));
        assertEquals(2000, fcm.getSummonGauge());
    }

    @Test public void officialLikeWorldsUseTheirOwnGaugeAndHideTheSetting() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE, true));
        FamiliarCodexManager fcm = summoner(WorldType.Reboot);
        assertTrue(FamiliarPolicy.officialLike(fcm.getChr()));
        assertFalse(FamiliarPolicy.localGauge(fcm.getChr()));
        var gauge = ServerFeatures.Feature.FAMILIAR_SUMMON_GAUGE;
        assertFalse(gauge.isApplicableTo(WorldType.Reboot, ServerFeatures.forCharacter(fcm.getChr())));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        assertTrue(gauge.isApplicableTo(WorldType.Reboot, ServerFeatures.forCharacter(fcm.getChr())));
        assertEquals(ServerFeatures.Category.ACCOUNTS, gauge.getCategory());
    }
}
