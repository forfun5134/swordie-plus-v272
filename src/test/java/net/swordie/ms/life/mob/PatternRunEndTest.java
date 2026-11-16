package net.swordie.ms.life.mob;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PatternRunEndTest {

    private static final int NEXT_RUN = 5;

    private static Mob withRuns(int nextRun) {
        Mob mob = mock(Mob.class);
        MobPatternDriver.State st = new MobPatternDriver.State();
        st.runSeq = nextRun;
        when(mob.getPatternState()).thenReturn(st);
        return mob;
    }

    @Test
    public void aStartedRunsEndIsAnsweredOnce() {
        Mob mob = withRuns(NEXT_RUN);
        assertTrue(MobPatternDriver.acceptRunEnd(mob, NEXT_RUN - 1));
        assertFalse(MobPatternDriver.acceptRunEnd(mob, NEXT_RUN - 1));
    }

    @Test
    public void aRunNeverStartedIsNotAnswered() {
        Mob mob = withRuns(NEXT_RUN);
        assertFalse(MobPatternDriver.acceptRunEnd(mob, NEXT_RUN));
        assertFalse(MobPatternDriver.acceptRunEnd(mob, -1));
        assertFalse(MobPatternDriver.acceptRunEnd(mock(Mob.class), 0));
    }
}
