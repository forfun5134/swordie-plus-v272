package net.swordie.ms.client.jobs.jianghu;

import net.swordie.ms.client.jobs.ExtraSystemGauge.Message;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.client.jobs.ExtraSystemGauge.clearAll;
import static net.swordie.ms.client.jobs.jianghu.MoXuanGauge.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MoXuanGaugeTest {

    @Test
    public void tianShowsEitherStageInAnyOrder() {
        var gauge = new MoXuanGauge();
        assertEquals(new Message(ART_SLOT, TIAN_STAGE, DURATION_MS, true), gauge.tian(false));
        assertEquals(TIAN_STAGE, gauge.tian(false).value());
        assertEquals(TIAN_STAGE_CHARGED, gauge.tian(true).value());
        assertEquals(TIAN_STAGE_CHARGED, gauge.tian(true).value());
    }

    @Test
    public void diShowsEitherStageInAnyOrder() {
        var gauge = new MoXuanGauge();
        assertEquals(new Message(ART_SLOT, DI_STAGE, DURATION_MS, true), gauge.di(false));
        assertEquals(DI_STAGE, gauge.di(false).value());
        assertEquals(DI_STAGE, gauge.di(false).value());
        assertEquals(DI_STAGE_CHARGED, gauge.di(true).value());
        assertEquals(DI_STAGE_CHARGED, gauge.di(true).value());
        assertEquals(DI_STAGE, gauge.di(false).value());
    }

    @Test
    public void diAlternatesBetweenItsStages() {
        var gauge = new MoXuanGauge();
        assertEquals(DI_STAGE, gauge.di(false).value());
        assertEquals(DI_STAGE_CHARGED, gauge.di(true).value());
        assertEquals(DI_STAGE, gauge.di(false).value());
    }

    @Test
    public void switchingArtStartsAtItsFirstStage() {
        var gauge = new MoXuanGauge();
        assertEquals(DI_STAGE_CHARGED, gauge.di(true).value());
        assertEquals(TIAN_STAGE, gauge.tian(false).value());
        gauge.end(0);
        assertEquals(DI_STAGE, gauge.di(false).value());
    }

    @Test
    public void diRightAfterTianIsCharged() {
        var gauge = new MoXuanGauge();
        assertEquals(TIAN_STAGE, gauge.tian(false).value());
        assertEquals(DI_STAGE_CHARGED, gauge.di(false).value());
        assertEquals(DI_STAGE, gauge.di(false).value());
        assertEquals(TIAN_STAGE_CHARGED, gauge.tian(true).value());
        assertEquals(DI_STAGE_CHARGED, gauge.di(false).value());
        gauge.end(0);
        assertEquals(DI_STAGE, gauge.di(false).value());
    }

    @Test
    public void endAfterFirstStageClearsOnlyTheArtSlotWithTheOvershoot() {
        var gauge = new MoXuanGauge();
        gauge.tian(false);
        assertEquals(java.util.List.of(new Message(ART_SLOT, 0, -115, false)), gauge.end(115));
    }

    @Test
    public void endAfterChargedStageKeepsTheFullDuration() {
        var gauge = new MoXuanGauge();
        gauge.di(false);
        gauge.di(true);
        assertEquals(java.util.List.of(new Message(ART_SLOT, 1, DURATION_MS, false)), gauge.end(90));
    }

    @Test
    public void endTwiceSendsNothingTheSecondTime() {
        var gauge = new MoXuanGauge();
        gauge.tian(false);
        gauge.end(0);
        assertTrue(gauge.end(0).isEmpty());
        assertEquals(TIAN_STAGE, gauge.tian(false).value());
    }

    @Test
    public void leavingTheMapEndsTheStageWithTheTimeLeftAndClearsEverySlot() {
        var gauge = new MoXuanGauge();
        gauge.tian(true);
        assertEquals(List.of(new Message(ART_SLOT, TIAN_STAGE_CHARGED, 1262, false)), gauge.leave(1262));
        assertTrue(gauge.leave(1262).isEmpty());
        assertEquals(List.of(new Message(0, 0, -880191320, false), new Message(1, 0, -880191320, false),
                new Message(2, 0, -880191320, false)), clearAll(880194320));
    }

    @Test
    public void divinePowerIsClearedInItsOwnSlot() {
        var gauge = new MoXuanGauge();
        gauge.divine(1);
        assertEquals(java.util.List.of(new Message(DIVINE_SLOT, 0, -20, false)), gauge.end(20));
    }
}
