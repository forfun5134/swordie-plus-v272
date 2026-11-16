package net.swordie.ms.life.drop;

import net.swordie.ms.util.Util;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LeftoverDropRowsMigrationTest {
    private static final Path MIGRATION = Path.of("sql/migration/V250_Leftover_Drop_Rows_GMS.sql");
    private static final Path BOSS_MIGRATION = Path.of("sql/migration/V146_Boss_Drop_Tables.sql");
    private static final Pattern GUARDED = Pattern.compile(
            "^(DELETE FROM mob_drops|UPDATE mob_drops SET chance = \\d+) WHERE mobid IN \\(([\\d, ]+)\\) AND itemid = (\\d+) AND chance = (\\d+);$");
    private static final long SEED = 271;
    private static final int KILLS = 2_000_000;
    private static final double TOLERANCE = 0.10;
    private static final int TWISTED_TIME = 4021031;
    private static final int MEASURED_KILLS = 467 + 517 + 5404 + 5360;
    private static final int MEASURED_DROPS = 9;

    private static List<String> statements() throws IOException {
        List<String> out = new ArrayList<>();
        for (String line : Files.readAllLines(MIGRATION)) {
            if (!line.isBlank() && !line.startsWith("--")) {
                out.add(line.trim());
            }
        }
        return out;
    }

    @Test
    public void everyStatementIsGuardedByMobsItemAndOldChance() throws IOException {
        List<String> statements = statements();
        assertFalse(statements.isEmpty());
        for (String s : statements) {
            assertTrue("unguarded: " + s, GUARDED.matcher(s).matches());
        }
    }

    @Test
    public void noBossFromTheBossMigrationIsTouched() throws IOException {
        String boss = Files.readString(BOSS_MIGRATION);
        Matcher bossIds = Pattern.compile("mobid IN \\(([\\d, ]+)\\)").matcher(boss);
        List<String> bosses = new ArrayList<>();
        while (bossIds.find()) {
            for (String id : bossIds.group(1).split(",")) {
                bosses.add(id.trim());
            }
        }
        assertFalse(bosses.isEmpty());
        for (String s : statements()) {
            Matcher m = GUARDED.matcher(s);
            assertTrue(m.matches());
            for (String id : m.group(2).split(",")) {
                assertFalse("boss " + id.trim(), bosses.contains(id.trim()));
            }
        }
    }

    @Test
    public void rewrittenChanceGivesTheMeasuredRatePerKill() throws IOException {
        int newChance = -1;
        for (String s : statements()) {
            Matcher m = Pattern.compile("UPDATE mob_drops SET chance = (\\d+) WHERE .* itemid = " + TWISTED_TIME + " .*").matcher(s);
            if (m.matches()) {
                newChance = Integer.parseInt(m.group(1));
            }
        }
        assertTrue(newChance > 0);
        Util.random.setSeed(SEED);
        DropInfo row = new DropInfo(TWISTED_TIME, newChance);
        int dropped = 0;
        for (int i = 0; i < KILLS; i++) {
            if (row.willDrop(KillRates.BASE)) {
                dropped++;
            }
        }
        double gms = (double) MEASURED_DROPS / MEASURED_KILLS;
        double ours = (double) dropped / KILLS;
        assertTrue("ours " + ours + " GMS " + gms, Math.abs(ours - gms) <= gms * TOLERANCE);
    }
}
