package net.swordie.ms.client.character;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class HyperBlinkWaveKillTest {

    private static final int THREADS = 8;
    private static final int KILLS = 4 * HyperBlinkMissions.KILLS_FOR_ELITE;

    @Test
    public void theEliteIsCalledOnceHoweverManyDieTogether() throws Exception {
        var waves = new HyperBlinkMissions.Waves(HyperBlinkMissions.ELITE_MONSTER_QUEST);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < KILLS; i++) {
                results.add(pool.submit(() -> HyperBlinkMissions.countKill(waves)));
            }
            int calls = 0;
            for (Future<Boolean> f : results) {
                calls += f.get(10, TimeUnit.SECONDS) ? 1 : 0;
            }
            assertEquals(1, calls);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void levelHuntWavesNeverCallAnElite() {
        var waves = new HyperBlinkMissions.Waves(HyperBlinkMissions.LEVEL_HUNT_QUEST);
        for (int i = 0; i < KILLS; i++) {
            assertFalse(HyperBlinkMissions.countKill(waves));
        }
    }
}
