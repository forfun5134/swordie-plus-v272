package net.swordie.ms.scripts;

import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The fight clock a party takes out of a waiting room: GMS v272 Practice Mode runs got 1200 s at the fight
 * (272 End Bosses 18:36:10 First Adversary Easy, 18:38:50 Kaling Easy, 18:40:11 Malefic Star Normal,
 * 18:43:52 Limbo Normal, 18:48:05 Baldrix Normal); a normal run of these weekly bosses runs the same 20 minutes.
 */
public class BossPracticeClockTest {

    private static final int PRACTICE_CLOCK = 1200;
    /** waiting room, normal fight clock */
    private static final int[][] LOGGED = {
            {410031500, 1200},
            {410030700, 1200},
            {410031900, 1200},
            {410031100, 1200},
            {410031300, 1200},
    };

    @Test
    public void practiceRunsGetTheGmsClock() {
        for (int[] room : LOGGED) {
            assertEquals("room " + room[0], PRACTICE_CLOCK, ScriptManagerImpl.waitingRoomFightClock(room[0], true));
        }
    }

    @Test
    public void normalRunsKeepTheirClock() {
        for (int[] room : LOGGED) {
            assertEquals("room " + room[0], room[1], ScriptManagerImpl.waitingRoomFightClock(room[0], false));
        }
    }

    @Test
    public void roomsWithoutAPracticeLogKeepOneClock() {
        Set<Integer> logged = Set.of(410031500, 410030700, 410031900, 410031100, 410031300);
        int checked = 0;
        for (var r : DataTable.read("boss-waiting-rooms").rows()) {
            int room = r.i("room");
            if (logged.contains(room)) {
                continue;
            }
            assertEquals("room " + room, r.i("clock"), ScriptManagerImpl.waitingRoomFightClock(room, true));
            assertEquals("room " + room, r.i("clock"), ScriptManagerImpl.waitingRoomFightClock(room, false));
            checked++;
        }
        assertTrue(checked > 0);
    }

    @Test
    public void unknownRoomHasNoClock() {
        assertEquals(0, ScriptManagerImpl.waitingRoomFightClock(100000000, true));
    }
}
