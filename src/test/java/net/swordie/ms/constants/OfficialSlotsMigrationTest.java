package net.swordie.ms.constants;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class OfficialSlotsMigrationTest {
    private static final Path MIGRATION = Path.of("sql/migration/V346_Official_Slots_Every_World.sql");

    @Test
    public void everyWorldGoesBackToOfficialSlotsAndNothingElseIsTouched() throws IOException {
        List<String> statements = Files.readAllLines(MIGRATION).stream()
                .filter(l -> !l.isBlank() && !l.startsWith("--")).map(String::trim).toList();
        assertEquals(List.of("DELETE FROM world_feature_values WHERE name = 'max_slots';",
                "DELETE FROM server_features WHERE name = 'max_slots';"), statements);
    }
}
