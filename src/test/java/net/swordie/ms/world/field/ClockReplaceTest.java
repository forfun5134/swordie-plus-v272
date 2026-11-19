package net.swordie.ms.world.field;

import net.swordie.ms.enums.ClockType;
import org.junit.Test;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/** Two enter scripts starting a field clock at once (a party entering an Athenaeum stage together). */
public class ClockReplaceTest {

    private static final int STAGE = 302030200;
    private static final int SECONDS = 1200;

    /** A clock already on the field whose removal timer isn't set yet: the other script is still building it. */
    private static final class ClockWithoutTimer extends Clock {
        ClockWithoutTimer(Field field) {
            super(ClockType.SecondsClock, field, SECONDS);
        }

        @Override
        public void createClock() {
            getField().setClock(this);
        }
    }

    @Test
    public void newClockReplacesOneStillBeingBuilt() {
        var field = new Field(STAGE);
        new ClockWithoutTimer(field);
        var clock = new Clock(ClockType.SecondsClock, field, SECONDS);
        assertSame(clock, field.getClock());
        clock.removeClock();
        assertNull(field.getClock());
    }

    @Test
    public void replacedClockLeavesItsReplacementUp() {
        var field = new Field(STAGE);
        var first = new Clock(ClockType.SecondsClock, field, SECONDS);
        var second = new Clock(ClockType.SecondsClock, field, SECONDS);
        first.removeClock();
        assertSame(second, field.getClock());
        second.removeClock();
    }
}
