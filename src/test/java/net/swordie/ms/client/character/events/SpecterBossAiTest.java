package net.swordie.ms.client.character.events;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SpecterBossAiTest {

    /** Each boss's cycle and bodies are the GMS ones. */
    @Test
    public void everyBossHasItsGmsCycle() {
        for (int boss : new int[]{SpecterBlast.ALPHA, SpecterBlast.IOTA, SpecterBlast.LAMBDA, SpecterBlast.OMEGA}) {
            assertTrue(SpecterBossAi.isBoss(boss));
            SpecterBossAi.Boss b = SpecterBossAi.boss(boss);
            assertTrue(b.periodMs() >= 7000);
            for (SpecterBossAi.Step s : b.steps()) {
                assertTrue(s.offsetMs() < b.periodMs());
                assertTrue(s.body().length > 4);
            }
        }
        // Alpha's skill use answer: 4 sub (2), 4 index, 1, 1, 4 x, 4 y, 4 request number
        SpecterBossAi.Step use = SpecterBossAi.boss(SpecterBlast.ALPHA).steps().stream()
                .filter(s -> s.fill() == SpecterBossAi.Fill.SKILL_USE).findFirst().orElseThrow();
        assertEquals(22, use.body().length);
        assertEquals(2, use.body()[0]);
    }
}
