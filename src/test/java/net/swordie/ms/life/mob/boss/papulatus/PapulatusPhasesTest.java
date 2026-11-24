package net.swordie.ms.life.mob.boss.papulatus;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PapulatusPhasesTest {

    @Test
    public void normalGetsTheGmsPhasesAsItsMobsAppearAndDie() {
        assertEquals(11, PapulatusPhases.spawnPhase(8500011));
        assertEquals(14, PapulatusPhases.deathPhase(8500011));
        assertEquals(15, PapulatusPhases.spawnPhase(8500012));
        assertEquals(16, PapulatusPhases.deathPhase(8500012));
    }

    @Test
    public void normalSendsTheAppearingPhasesAMomentAfterTheMobEnters() {
        assertEquals(260, PapulatusPhases.spawnPhaseDelayMs(8500011));
        assertEquals(550, PapulatusPhases.spawnPhaseDelayMs(8500012));
        assertEquals(0, PapulatusPhases.spawnPhaseDelayMs(8500022));
    }

    @Test
    public void chaosKeepsItsPhases() {
        assertEquals(0, PapulatusPhases.spawnPhase(8500021));
        assertEquals(24, PapulatusPhases.deathPhase(8500021));
        assertEquals(25, PapulatusPhases.spawnPhase(8500022));
        assertEquals(26, PapulatusPhases.deathPhase(8500022));
    }

    @Test
    public void otherMobsGetNone() {
        assertEquals(0, PapulatusPhases.spawnPhase(8500010));
        assertEquals(0, PapulatusPhases.deathPhase(8500001));
    }
}
