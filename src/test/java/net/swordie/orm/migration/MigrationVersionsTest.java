package net.swordie.orm.migration;

import org.junit.Test;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Which migration versions start-up runs after a database's latest one (MigrationManager.versionsBetween). */
public class MigrationVersionsTest {
    private static final int SIDE_LINE_START = 1000;

    @Test
    public void aGapOfAnySizeIsSkipped() {
        List<String> files = List.of("V352_Remove_Lotus_Gold_Potential_Stamp.sql", "V362_Sengoku_Oda_Warrior_Drops.sql",
                "V376_Home.sql", "V376_Home_Second.sql", "V1001_Side_Line.sql", "README.md", "V9_x.txt");
        assertEquals(List.of(362, 376), MigrationManager.versionsBetween(files, 352, SIDE_LINE_START));
    }

    @Test
    public void theSideLineCountsOnItsOwn() {
        List<String> files = List.of("V376_Home.sql", "V1001_Side_Line.sql", "V1020_Later.sql");
        assertEquals(List.of(1020), MigrationManager.versionsBetween(files, 1001, Integer.MAX_VALUE));
    }

    @Test
    public void theHomeTablesRunOnADatabaseAtV352() {
        String[] names = new File("sql/migration").list((dir, name) -> name.endsWith(".sql"));
        assertNotNull("sql/migration", names);
        List<Integer> pending = MigrationManager.versionsBetween(Arrays.asList(names), 352, SIDE_LINE_START);
        assertTrue("the Home tables (V376_Home.sql) run on a database at V352", pending.contains(376));
    }
}
