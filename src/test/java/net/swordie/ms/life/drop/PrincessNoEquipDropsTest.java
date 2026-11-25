package net.swordie.ms.life.drop;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertTrue;

/** Princess No drops her three Treasures. */
public class PrincessNoEquipDropsTest {
    private static final int PRINCESS_NO = 9450022;
    private static final List<Integer> TREASURES = List.of(1113155, 1132275, 1152171);

    @Test
    public void migrationInsertsTheThreeTreasuresForPrincessNo() throws IOException {
        String sql = Files.readString(Path.of("sql/migration/V336_Princess_No_Equip_Drops.sql"));
        for (int item : TREASURES) {
            assertTrue("missing " + item, sql.contains("SELECT " + PRINCESS_NO + ", " + item + ", 200, 1, 1 FROM DUAL"));
            assertTrue(sql.contains("mobid = " + PRINCESS_NO + " AND itemid = " + item + ")"));
        }
    }

    @Test
    public void treasuresMatchTheContentsGuideRowAndNoLaterMigrationRemovesThem() throws IOException {
        String guide = Files.readAllLines(Path.of("resources/data/contents-guide-rewards.tsv")).stream()
                .filter(l -> l.startsWith("1004	")).findFirst().orElseThrow();
        for (int item : TREASURES) {
            assertTrue(guide.contains(String.valueOf(item)));
        }
        try (var files = Files.list(Path.of("sql/migration"))) {
            for (Path p : (Iterable<Path>) files::iterator) {
                if (p.getFileName().toString().startsWith("V336_")) continue;
                for (String line : Files.readAllLines(p)) {
                    if (line.startsWith("DELETE") && line.contains("mob_drops") && line.contains("9450022")) {
                        for (int item : TREASURES) {
                            assertTrue(p + " deletes " + item, !line.contains(String.valueOf(item)));
                        }
                    }
                }
            }
        }
    }
}
