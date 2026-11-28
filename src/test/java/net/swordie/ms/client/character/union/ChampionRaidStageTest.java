package net.swordie.ms.client.character.union;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Champion Raid stages as on GMS: five missions filled by points, hunts that keep their monsters coming back. */
public class ChampionRaidStageTest {

    private static final ChampionRaidStage.Kind HUNT = ChampionRaidStage.Kind.HUNT;
    private static final ChampionRaidStage.Kind BOSS = ChampionRaidStage.Kind.BOSS;

    @Test
    public void emeraldValleyIsFiveMissionsToTwoThousand() {
        ChampionRaidStage s = ChampionRaidStage.of(0);
        assertNotNull(s);
        assertEquals(5, s.missionCount());
        assertEquals(List.of(HUNT, BOSS, HUNT, BOSS, HUNT), List.of(s.kind(0), s.kind(1), s.kind(2), s.kind(3), s.kind(4)));
        assertEquals(List.of(400, 800, 1200, 1600, 2000),
                List.of(s.goal(0, 0), s.goal(0, 1), s.goal(0, 2), s.goal(0, 3), s.goal(0, 4)));
        assertEquals(2000, s.endScore(0));
    }

    @Test
    public void sapphireGorgeStartsWithABossAndRunsToEightThousand() {
        ChampionRaidStage s = ChampionRaidStage.of(1);
        assertEquals(BOSS, s.kind(0));
        assertEquals(HUNT, s.kind(1));
        assertEquals(List.of(3200, 4400, 5600, 6800, 8000),
                List.of(s.goal(2000, 0), s.goal(2000, 1), s.goal(2000, 2), s.goal(2000, 3), s.goal(2000, 4)));
        assertEquals(8000, s.endScore(2000));
    }

    @Test
    public void everyStageHasFiveMissions() {
        for (int stage = 0; stage < ChampionRaid.STAGES.length; stage++) {
            ChampionRaidStage s = ChampionRaidStage.of(stage);
            assertNotNull("stage " + (stage + 1), s);
            assertEquals(5, s.missionCount());
        }
    }

    /** A scout is 2 points and a brute 20 on Emerald Valley (6 and 60 on Sapphire Gorge), never past the goal. */
    @Test
    public void huntKillsFillTheMissionByPoints() {
        ChampionRaidStage s = ChampionRaidStage.of(0);
        assertEquals(2, s.huntScore(0, 400, false));
        assertEquals(20, s.huntScore(0, 400, true));
        assertEquals(400, s.huntScore(390, 400, true));
        ChampionRaidStage s2 = ChampionRaidStage.of(1);
        assertEquals(4406, s2.huntScore(4400, 5600, false));
        assertEquals(4460, s2.huntScore(4400, 5600, true));

        int score = 0;
        int kills = 0;
        while (score < 400) {
            score = s.huntScore(score, 400, kills % 10 == 9);
            kills++;
        }
        assertTrue("a hunt takes far more than one wave of kills: " + kills, kills > 55);
    }

    /** The boss's damage fills half its mission; its death the rest. */
    @Test
    public void aBossFillsHalfByDamage() {
        ChampionRaidStage s = ChampionRaidStage.of(0);
        long hp = 2_100_000_000L;
        assertEquals(400, s.bossScore(400, 0, hp));
        assertEquals(500, s.bossScore(400, hp / 2, hp));
        assertEquals(600, s.bossScore(400, hp, hp));
        assertEquals("overkill stays at half", 600, s.bossScore(400, hp * 2, hp));
        assertEquals("the next stage's bosses are worth more", 2600, ChampionRaidStage.of(1).bossScore(2000, hp, hp));
    }

    @Test
    public void bossMissionsTakeTheStagesBossesInTurn() {
        ChampionRaidStage s = ChampionRaidStage.of(0);
        assertEquals(0, s.bossIndex(1));
        assertEquals(1, s.bossIndex(3));
    }

    /** 55 monsters: 50 scouts dealt over the shuffled points in turn, then 5 brutes at the first five points. */
    @Test
    public void aHuntWaveFillsEverySpawnPoint() {
        ChampionRaidStage s = ChampionRaidStage.of(0);
        assertEquals(22, s.huntSpawns().size());
        assertEquals(2, s.bossSpawns().size());
        List<ChampionRaidStage.Spawn> order = s.huntSpawns();
        List<ChampionRaidStage.WaveMob> wave = s.wave(order);
        assertEquals(55, wave.size());
        assertEquals(55, s.huntSize());
        Map<ChampionRaidStage.Spawn, Integer> perPoint = new HashMap<>();
        for (ChampionRaidStage.WaveMob w : wave) {
            perPoint.merge(w.spawn(), 1, Integer::sum);
        }
        assertEquals("every point gets monsters", 22, perPoint.size());
        assertEquals(5, wave.stream().filter(ChampionRaidStage.WaveMob::brute).count());
        for (int i = 0; i < 5; i++) {
            assertEquals(order.get(i), wave.get(50 + i).spawn());
        }
        assertEquals(order.get(0), wave.get(22).spawn());
        assertEquals(24, ChampionRaidStage.of(1).huntSpawns().size());
    }

    /** A killed hunt monster comes back at its own point 2 s later. */
    @Test
    public void killedMonstersComeBackAtTheirPoint() {
        ChampionRaidStage.Respawns r = new ChampionRaidStage.Respawns();
        ChampionRaidStage.Spawn at = new ChampionRaidStage.Spawn("M1_0", -1363, -1415);
        r.add(at, 9834538, 10_000);
        assertTrue("not yet at 1 s", r.due(11_000).isEmpty());
        List<ChampionRaidStage.Respawns.Death> due = r.due(12_000);
        assertEquals(1, due.size());
        assertEquals(at, due.get(0).spawn());
        assertEquals(9834538, due.get(0).templateId());
        assertTrue("taken once", r.due(20_000).isEmpty());
    }
}
