package net.swordie.ms.client.character;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The job medals a story skip gives, as GMS's skips give them (Hero 2, Night Lord 2, Dual Blader 2, Pathfinder 2). */
public class JobMedalsTest {

    private static final int BEGINNER_ADVENTURER = 1142107;
    private static final int JUNIOR_ADVENTURER = 1142108;
    private static final int HERO = 112;
    private static final int NIGHT_LORD = 412;
    private static final int BLADE_MASTER = 434;
    private static final int PATHFINDER = 332;
    private static final int LETHE = 19212;

    private static int medal(int finalJob, int job) {
        List<Integer> path = JobPathModule.getJobPath(finalJob);
        return JobMedals.getMedal(path, path.indexOf(job));
    }

    @Test
    public void explorersGetTheAdventurerMedals() {
        assertEquals(BEGINNER_ADVENTURER, medal(HERO, 100));
        assertEquals(JUNIOR_ADVENTURER, medal(HERO, 110));
        assertEquals(JUNIOR_ADVENTURER, medal(NIGHT_LORD, 410));
        assertEquals(BEGINNER_ADVENTURER, medal(BLADE_MASTER, 400));
        assertEquals(JUNIOR_ADVENTURER, medal(BLADE_MASTER, 431));
    }

    @Test
    public void pathfinderHasItsOwn() {
        assertEquals(1143161, medal(PATHFINDER, 301));
        assertEquals(1143162, medal(PATHFINDER, 330));
    }

    @Test
    public void classesOutsideTheTableGetNone() {
        assertEquals(0, medal(LETHE, 19210));
    }

    @Test
    public void everyTableEntryIsAMedal() {
        for (DataTable.Row r : DataTable.read("job-medals").rows()) {
            for (int id : r.ints("medals")) {
                assertTrue(r.i("job") + ": " + id, ItemConstants.isMedal(id));
            }
        }
    }
}
