package net.swordie.ms.client.character;

import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.RunOverrides;
import org.junit.Test;

import java.util.Map;
import java.util.NavigableMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The hat's waves under a run: how many stand at once and when the elite comes are the run's settings. */
public class HyperBlinkRunWaveTest {

    private static final int RUN_ELITE_AFTER = 3;
    private static final int RUN_DOOR_HITS = 40;
    /** Mob.wz 9834332 maxHP */
    private static final int V272_DOOR_HP = 70000000;

    private static BurningEventData view(Map<String, String> rules) {
        return BurningEventData.load().with(RunOverrides.of(rules, Map.of(), null));
    }

    @Test
    public void theRunsEliteComesAfterItsKills() {
        HyperBlinkMissions.WaveRules rules = HyperBlinkMissions.WaveRules.of(
                TeraBlinkSummons.of(view(Map.of("tera.wave.elite_after", Integer.toString(RUN_ELITE_AFTER)))));
        HyperBlinkMissions.Waves waves = new HyperBlinkMissions.Waves(HyperBlinkMissions.ELITE_MONSTER_QUEST, rules);
        int calls = 0;
        for (int i = 0; i < RUN_ELITE_AFTER * 2; i++) {
            calls += HyperBlinkMissions.countKill(waves) ? 1 : 0;
        }
        assertEquals(1, calls);
    }

    @Test
    public void theShippedWavesAreV272s() {
        assertEquals(HyperBlinkMissions.WaveRules.V272,
                HyperBlinkMissions.WaveRules.of(TeraBlinkSummons.of(BurningEventData.load())));
    }

    @Test
    public void theShippedSummonTableIsV272sWaveMonsters() {
        NavigableMap<Integer, TeraBlinkSummons.Stats> shipped = TeraBlinkSummons.shippedTable();
        assertFalse(shipped.isEmpty());
        shipped.forEach((level, stats) -> {
            HyperBlinkMissions.HatStats v272 = HyperBlinkMissions.statsFor(HyperBlinkMissions.ANY_WAVE_MONSTER, level);
            assertEquals("level " + level, level.intValue(), v272.level());
            assertEquals("level " + level, new TeraBlinkSummons.Stats(v272.exp(), v272.hp()), stats);
        });
    }

    @Test
    public void theRunsDoorTakesTheRunsHits() {
        Mob door = new Mob(HyperBlinkMissions.DOOR);
        assertTrue(TeraBlinkSummons.of(view(Map.of("tera.wave.door_hp", Integer.toString(RUN_DOOR_HITS)))).door(door));
        assertEquals(RUN_DOOR_HITS, door.getMaxHp());
        assertEquals(RUN_DOOR_HITS, door.getHp());
    }

    @Test
    public void theShippedDoorIsTheGameDatas() {
        assertEquals(V272_DOOR_HP, TeraBlinkSummons.of(BurningEventData.load()).doorHp());
    }

    @Test
    public void noRunKeepsV272Waves() {
        HyperBlinkMissions.Waves waves = new HyperBlinkMissions.Waves(HyperBlinkMissions.ELITE_MONSTER_QUEST);
        assertEquals(HyperBlinkMissions.WaveRules.V272, waves.rules);
        assertEquals(HyperBlinkMissions.WAVE_SIZE, waves.rules.size());
        assertEquals(HyperBlinkMissions.KILLS_FOR_ELITE, waves.rules.eliteAfter());
        assertEquals("no character: v272's", HyperBlinkMissions.WaveRules.V272, HyperBlinkMissions.waveRules(null));
    }
}
