package net.swordie.ms.client.character.achievement;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The achievement ranking: places by score, and a read that readers never wait on. */
public class MapleRanksTest {

    private static final int UNRANKED = -1;

    private Supplier<MapleAchievements.Ranks> reader;

    @Before
    public void keepReader() {
        reader = MapleAchievements.rankReader;
        MapleAchievements.resetRanks();
    }

    @After
    public void restoreReader() {
        MapleAchievements.rankReader = reader;
        MapleAchievements.resetRanks();
    }

    @Test
    public void placesFollowTheScoreThenTheAccount() {
        Map<Integer, Integer> scores = Map.of(10, 100, 11, 50, 12, 0);
        MapleAchievements.Ranks r = MapleAchievements.ranksOf(List.of(
                new int[]{1, 10}, new int[]{2, 10}, new int[]{2, 11}, new int[]{3, 11}, new int[]{4, 12},
                new int[]{5, 99}, new int[]{6, 11}, new int[]{6, 11}), scores);
        assertEquals(Integer.valueOf(1), r.byAccount().get(2));
        assertEquals(Integer.valueOf(2), r.byAccount().get(1));
        assertEquals(Integer.valueOf(3), r.byAccount().get(6));
        assertEquals(Integer.valueOf(4), r.byAccount().get(3));
        assertEquals(4, r.byAccount().size());
        assertEquals(Map.of(10, 2, 11, 4, 12, 1), r.completions());
    }

    @Test
    public void readersAnswerWhileTheReadRunsAndSeeTheNewRanksAfter() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger reads = new AtomicInteger();
        MapleAchievements.rankReader = () -> {
            reads.incrementAndGet();
            started.countDown();
            try {
                release.await(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return MapleAchievements.ranksOf(List.of(new int[]{7, 10}, new int[]{8, 11}),
                    Map.of(10, 40, 11, 20));
        };
        try {
            long t = System.nanoTime();
            assertEquals(UNRANKED, MapleAchievements.rankOf(7));
            assertTrue(started.await(10, TimeUnit.SECONDS));
            assertEquals(UNRANKED, MapleAchievements.rankOf(7));
            assertEquals(Map.of(), MapleAchievements.currentRanks().completions());
            Thread other = new Thread(() -> {
                synchronized (MapleAchievements.class) {
                    MapleAchievements.rankOf(8);
                }
            });
            other.start();
            other.join(2000);
            assertTrue("the read holds the class lock", !other.isAlive());
            assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t) < 5000);
        } finally {
            release.countDown();
        }
        long until = System.currentTimeMillis() + 10_000;
        while (MapleAchievements.rankOf(7) == UNRANKED && System.currentTimeMillis() < until) {
            Thread.sleep(10);
        }
        assertEquals(1, MapleAchievements.rankOf(7));
        assertEquals(2, MapleAchievements.rankOf(8));
        assertEquals(Map.of(10, 1, 11, 1), MapleAchievements.currentRanks().completions());
        assertEquals(1, reads.get());
    }

    @Test
    public void aFailedReadKeepsTheLastRanks() {
        MapleAchievements.rankReader = () -> MapleAchievements.ranksOf(List.<int[]>of(new int[]{7, 10}), Map.of(10, 40));
        MapleAchievements.refreshRanks();
        assertEquals(Integer.valueOf(1), MapleAchievements.ranks.byAccount().get(7));
        MapleAchievements.rankReader = () -> null;
        MapleAchievements.refreshRanks();
        assertEquals(Integer.valueOf(1), MapleAchievements.ranks.byAccount().get(7));
        MapleAchievements.rankReader = () -> {
            throw new IllegalStateException("database down");
        };
        MapleAchievements.refreshRanks();
        assertEquals(Integer.valueOf(1), MapleAchievements.ranks.byAccount().get(7));
    }
}
