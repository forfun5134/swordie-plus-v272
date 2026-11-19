package net.swordie.ms.enums;

import net.swordie.ms.client.character.BossReadinessModule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BossFightClockTest {

    private static int seconds(String name, String difficulty) {
        return BossReadinessModule.getBosses().stream()
                .filter(b -> b.name.equals(name) && b.difficulty.equals(difficulty))
                .findFirst().orElseThrow().getTimeLimitSeconds();
    }

    @Test
    public void dailyBossesKeepTheirClock() {
        assertEquals(1800, BossCooldown.Limit.DAILY.fightSeconds(1800));
        assertEquals(3600, BossCooldown.Limit.DAILY.fightSeconds(3600));
        assertEquals(1800, seconds("Cygnus", "Normal"));
        assertEquals(1800, seconds("Hilla", "Hard"));
        assertEquals(1800, seconds("Pink Bean", "Chaos"));
    }

    @Test
    public void weeklyAndMonthlyBossesRunTwentyMinutesAtMost() {
        assertEquals(1200, BossCooldown.Limit.WEEKLY.fightSeconds(1800));
        assertEquals(1200, BossCooldown.Limit.MONTHLY.fightSeconds(3600));
        assertEquals(600, BossCooldown.Limit.WEEKLY.fightSeconds(600));
        assertEquals(1200, seconds("Lotus", "Hard"));
        assertEquals(1200, seconds("Black Mage", "Extreme"));
        assertEquals(1200, seconds("Zakum", "Chaos"));
        assertEquals(1200, seconds("Akechi Mitsuhide", "Normal"));
        assertEquals(600, seconds("Von Bon", "Chaos"));
    }

    @Test
    public void grandisBossesRunTwentyMinutesInEveryDifficulty() {
        String[][] modes = {
                {"Kalos the Guardian", "Easy", "Normal", "Chaos", "Extreme"},
                {"Kaling", "Easy", "Normal", "Hard", "Extreme"},
                {"First Adversary", "Easy", "Normal", "Hard", "Extreme"},
                {"Chosen Seren", "Normal", "Hard", "Extreme"},
                {"Limbo", "Normal", "Hard"},
                {"Baldrix", "Normal", "Hard"},
                {"Malefic Star", "Normal", "Hard"},
                {"Jupiter", "Normal", "Hard"},
                {"Kai", "Normal", "Hard"},
        };
        for (String[] boss : modes) {
            for (int i = 1; i < boss.length; i++) {
                assertEquals(boss[0] + " " + boss[i], BossCooldown.Limit.WEEKLY_FIGHT_SECONDS, seconds(boss[0], boss[i]));
            }
        }
    }
}
