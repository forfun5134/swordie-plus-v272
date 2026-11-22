package net.swordie.ms.client.jobs.common;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LinkSkillStackTest {

    // Skill.wz 80000514 Solus: x 5 stacks, q 1, y = level; 80011964 Qi Cultivation: x 6 stacks
    private static final int SOLUS_MAX_STACKS = 5;
    private static final int SOLUS_BASE_DAMAGE = 1;
    private static final int SOLUS_LEVEL_TWO_PER_STACK = 2;
    private static final int QI_MAX_STACKS = 6;
    // w 5 s less the 500 ms leeway the handler allows
    private static final long SOLUS_INTERVAL_MS = 4500;
    private static final long NO_STACK_HELD = Long.MAX_VALUE;
    // Skill.wz 80000003 Moonlit Blade Learnings: x 100, y 50
    private static final int MOONLIT_MIN_CRIT_RATE = 100;
    private static final int MOONLIT_MIN_CRIT_DAMAGE = 50;

    @Test
    public void solusTakesOneMoreStackOnceTheIntervalHasPassed() {
        assertTrue(LinkSkillHandler.isSolusStackAllowed(1, 0, SOLUS_MAX_STACKS, NO_STACK_HELD, SOLUS_INTERVAL_MS));
        assertTrue(LinkSkillHandler.isSolusStackAllowed(3, 2, SOLUS_MAX_STACKS, SOLUS_INTERVAL_MS, SOLUS_INTERVAL_MS));
    }

    @Test
    public void solusRefusesAnEarlyStack() {
        // a client sending 1, 2, 3... back to back must not reach the most at once
        assertFalse(LinkSkillHandler.isSolusStackAllowed(2, 1, SOLUS_MAX_STACKS, 0, SOLUS_INTERVAL_MS));
        assertFalse(LinkSkillHandler.isSolusStackAllowed(3, 2, SOLUS_MAX_STACKS, SOLUS_INTERVAL_MS - 1,
                SOLUS_INTERVAL_MS));
    }

    @Test
    public void solusKeepsOrLowersTheCountAtAnyTime() {
        assertTrue(LinkSkillHandler.isSolusStackAllowed(SOLUS_MAX_STACKS, SOLUS_MAX_STACKS, SOLUS_MAX_STACKS, 0,
                SOLUS_INTERVAL_MS));
        assertTrue(LinkSkillHandler.isSolusStackAllowed(2, 3, SOLUS_MAX_STACKS, 0, SOLUS_INTERVAL_MS));
    }

    @Test
    public void solusRefusesSkippedOrTooManyStacks() {
        assertFalse(LinkSkillHandler.isSolusStackAllowed(3, 1, SOLUS_MAX_STACKS, SOLUS_INTERVAL_MS, SOLUS_INTERVAL_MS));
        assertFalse(LinkSkillHandler.isSolusStackAllowed(SOLUS_MAX_STACKS + 1, SOLUS_MAX_STACKS, SOLUS_MAX_STACKS,
                SOLUS_INTERVAL_MS, SOLUS_INTERVAL_MS));
        assertFalse(LinkSkillHandler.isSolusStackAllowed(-1, 0, SOLUS_MAX_STACKS, NO_STACK_HELD, SOLUS_INTERVAL_MS));
    }

    @Test
    public void solusDamageMatchesGmsAtLevelTwo() {
        // GMS Bosses 20261023.txt 17:12:40-17:13:23: stacks 1..5 gave IndieDamR 3, 5, 7, 9, 11
        int[] gms = {3, 5, 7, 9, 11};
        for (int stacks = 1; stacks <= SOLUS_MAX_STACKS; stacks++) {
            assertEquals(gms[stacks - 1],
                    LinkSkillHandler.solusDamage(SOLUS_BASE_DAMAGE, SOLUS_LEVEL_TWO_PER_STACK, stacks));
        }
    }

    @Test
    public void qiCultivationStacksUpToItsMost() {
        // GMS Bosses 20261023.txt 17:12:58-17:13:09: MukhyunLinkSkill n 1..6, then stays 6
        assertEquals(1, LinkSkillHandler.nextStack(0, QI_MAX_STACKS));
        assertEquals(QI_MAX_STACKS, LinkSkillHandler.nextStack(QI_MAX_STACKS - 1, QI_MAX_STACKS));
        assertEquals(QI_MAX_STACKS, LinkSkillHandler.nextStack(QI_MAX_STACKS, QI_MAX_STACKS));
    }

    @Test
    public void moonlitBladeNeedsBothThresholds() {
        assertTrue(LinkSkillHandler.isMoonlitBladeActive(MOONLIT_MIN_CRIT_RATE, MOONLIT_MIN_CRIT_DAMAGE,
                MOONLIT_MIN_CRIT_RATE, MOONLIT_MIN_CRIT_DAMAGE));
        assertFalse(LinkSkillHandler.isMoonlitBladeActive(MOONLIT_MIN_CRIT_RATE - 1, MOONLIT_MIN_CRIT_DAMAGE,
                MOONLIT_MIN_CRIT_RATE, MOONLIT_MIN_CRIT_DAMAGE));
        assertFalse(LinkSkillHandler.isMoonlitBladeActive(MOONLIT_MIN_CRIT_RATE, MOONLIT_MIN_CRIT_DAMAGE - 1,
                MOONLIT_MIN_CRIT_RATE, MOONLIT_MIN_CRIT_DAMAGE));
    }
}
