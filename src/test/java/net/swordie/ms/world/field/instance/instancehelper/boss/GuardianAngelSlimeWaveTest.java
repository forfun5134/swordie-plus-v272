package net.swordie.ms.world.field.instance.instancehelper.boss;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Guardian Angel Slime's Guardian Wave gates, golden waves, regeneration and wave layouts, as on GMS. */
public class GuardianAngelSlimeWaveTest {

    @Test
    public void regularWaveNeedsABlockedGateWithinThreeTries() {
        // {try, Magma Slime hits on the reported gate, outcome}: GMS fights, gate by gate
        int[][] cases = {
                {1, 1, 0}, {2, 2, 1},             // a half-blocked gate, then the blocked one
                {1, 0, 0}, {2, 1, 0}, {3, 2, 1},  // two misses, the third try reaches the blocked gate
                {1, 0, 0}, {2, 0, 0}, {3, 0, -1}, // three misses lose the wave
                {1, 2, 1},                        // first try into a blocked gate
        };
        for (int[] c : cases) {
            assertEquals(Arrays.toString(c), c[2], GuardianAngelSlimeInstanceHelper.waveOutcome(false, c[0], c[1]));
        }
    }

    @Test
    public void goldenWaveNeedsAnOpenGateAtItsOnlyTry() {
        assertEquals(-1, GuardianAngelSlimeInstanceHelper.waveOutcome(true, 1, 2)); // GMS: into a blocked gate, lost
        assertEquals(1, GuardianAngelSlimeInstanceHelper.waveOutcome(true, 1, 1));
        assertEquals(1, GuardianAngelSlimeInstanceHelper.waveOutcome(true, 1, 0));
        assertEquals(2, GuardianAngelSlimeInstanceHelper.GATE_BLOCKED);
        assertEquals(3, GuardianAngelSlimeInstanceHelper.WAVE_TRIES);
        assertEquals("Hmm, you could only block 2 Holy Gates this time...", GuardianAngelSlimeInstanceHelper.GOLDEN_NOTICE);
    }

    @Test
    public void regenerationIsOnePercentUpToTheStunDamage() {
        long max = 2_100_000_000L;
        assertEquals(60_000, GuardianAngelSlimeInstanceHelper.REGEN_NORMAL_MS);
        assertEquals(30_000, GuardianAngelSlimeInstanceHelper.REGEN_CHAOS_MS);
        assertEquals(1_454_773_120L, GuardianAngelSlimeInstanceHelper.regenHp(1_433_773_120L, max, 0));
        // never past max HP minus the damage dealt while stunned, never lowers HP, never revives
        assertEquals(max - 657_443_787L, GuardianAngelSlimeInstanceHelper.regenHp(max - 657_443_787L - 5, max, 657_443_787L));
        assertEquals(max - 100, GuardianAngelSlimeInstanceHelper.regenHp(max - 100, max, 1_000));
        assertEquals(max, GuardianAngelSlimeInstanceHelper.regenHp(max, max, 0));
        assertEquals(0, GuardianAngelSlimeInstanceHelper.regenHp(0, max, 0));
    }

    @Test
    public void chaosSetsUpWithTwo() {
        assertEquals(1, GuardianAngelSlimeInstanceHelper.setupValue(false));
        assertEquals(2, GuardianAngelSlimeInstanceHelper.setupValue(true));
    }

    @Test
    public void fiveWaveLayoutsCoverTheResetLists() {
        String[][] sets = GuardianAngelSlimeData.OBJ_SET;
        int[][] fhs = GuardianAngelSlimeData.FH_SET;
        assertEquals(5, sets.length);
        assertEquals(5, fhs.length);
        Set<String> all = new HashSet<>(Arrays.asList(GuardianAngelSlimeData.OBJ_ALL));
        for (int i = 0; i < sets.length; i++) {
            String prefix = (char) ('a' + i) + "set";
            Set<String> layout = new HashSet<>(Arrays.asList(sets[i]));
            assertEquals("layout " + prefix + " has no repeats", sets[i].length, layout.size());
            Set<String> inReset = all.stream().filter(t -> t.startsWith(prefix)).collect(Collectors.toSet());
            assertEquals("layout " + prefix, inReset, layout);
        }
        Set<Integer> union = new HashSet<>();
        for (int[] fh : fhs) {
            for (int id : fh) {
                assertTrue("foothold " + id + " in one layout only", union.add(id));
            }
        }
        for (int[] part : new int[][]{GuardianAngelSlimeData.FH_TOP, GuardianAngelSlimeData.FH_BOTTOM, GuardianAngelSlimeData.FH_HOLES}) {
            Arrays.stream(part).forEach(union::add);
        }
        assertEquals(Arrays.stream(GuardianAngelSlimeData.FH_ALL).boxed().collect(Collectors.toSet()), union);
        assertEquals(44, sets[4].length);
        assertEquals(44, fhs[4].length);
    }
}
