package net.swordie.ms.life.drop;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class GlobalSpellTraceRowMigrationTest {
    private static final Path MIGRATION = Path.of("sql/migration/V251_Global_Spell_Trace_Row_GMS.sql");

    @Test
    public void onlyTheTwoGlobalRowsAtTheirOldChancesAreRemoved() throws IOException {
        List<String> statements = Files.readAllLines(MIGRATION).stream()
                .filter(l -> !l.isBlank() && !l.startsWith("--")).map(String::trim).toList();
        assertEquals(List.of("DELETE FROM mob_drops WHERE mobid = -1 AND itemid = 4001832 AND chance = 500;",
                "DELETE FROM mob_drops WHERE mobid = -1 AND itemid = 2430692 AND chance = 50;"), statements);
    }
}
