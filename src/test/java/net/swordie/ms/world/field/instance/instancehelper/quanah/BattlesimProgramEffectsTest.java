package net.swordie.ms.world.field.instance.instancehelper.quanah;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** With no Programs owned nothing changes: Bytes, the offer and the stats stay as the run's own. */
public class BattlesimProgramEffectsTest {

    private static final BattlesimProgramEffects.RunState STATE = new BattlesimProgramEffects.RunState(140, 1, 0, 0,
            BattlesimProgramEffects.Injection.NONE);

    @Test
    public void noProgramsChangeNothing() {
        assertEquals(25, BattlesimProgramEffects.bytesGained(25, Map.of()));
        assertEquals(3, BattlesimProgramEffects.offered(3, Map.of()));
        assertEquals(0, BattlesimProgramEffects.potionBonus(Map.of()));
        assertTrue(BattlesimProgramEffects.stats(Map.of(), STATE).isEmpty());
    }

    @Test
    public void rubberDuckDoesNothing() {
        assertTrue(BattlesimProgramEffects.stats(Map.of(80013289, 1), STATE).isEmpty());
    }
}
