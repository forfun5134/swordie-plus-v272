package net.swordie.ms.life.mob.skill;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.mob.boss.lucid.LucidDreamBubble.Bubble;
import net.swordie.ms.life.mob.boss.lucid.LucidDreamBubble.Strip;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Lucid's bomb since KMS 1.2.348 / GMS v227: each bomb hurts only its own carrier, 180% of max HP divided by the
 * players sharing the blast (a Dream Bubble alone: 90%). It used to hit every nearby player with each carrier's share,
 * so two grouped carriers took 90% twice.
 */
public class LucidBombDamageTest {

    private static final int MAX_HP = 100_000;
    private static final List<Bubble> NO_BUBBLES = List.of();

    private static Char player(int x, int y) {
        Char chr = mock(Char.class);
        when(chr.getPosition()).thenReturn(new Position(x, y));
        when(chr.getMaxHP()).thenReturn(MAX_HP);
        when(chr.getHP()).thenReturn(MAX_HP);
        return chr;
    }

    @Test
    public void aCarrierAloneTakesTheWholeBlast() {
        Char carrier = player(0, 0);
        assertEquals(180_000, MobSkillModule.lucidBombDamage(carrier, List.of(carrier), NO_BUBBLES));
    }

    @Test
    public void twoGroupedCarriersTakeNinetyPercentEachOnce() {
        Char a = player(0, 0), b = player(40, 0);
        List<Char> field = List.of(a, b);
        assertEquals(90_000, MobSkillModule.lucidBombDamage(a, field, NO_BUBBLES));
        assertEquals(90_000, MobSkillModule.lucidBombDamage(b, field, NO_BUBBLES));
    }

    @Test
    public void aCarrierWithOneNonCarrierNearbyTakesNinetyPercent() {
        Char carrier = player(0, 0), friend = player(-60, 10);
        assertEquals(90_000, MobSkillModule.lucidBombDamage(carrier, List.of(carrier, friend), NO_BUBBLES));
    }

    @Test
    public void threeNearbyShareSixtyPercentAndFarOrDeadPlayersDoNotCount() {
        Char carrier = player(0, 0), n1 = player(50, 0), n2 = player(-50, 0), far = player(2000, 0), dead = player(10, 0);
        when(dead.getHP()).thenReturn(0);
        assertEquals(60_000, MobSkillModule.lucidBombDamage(carrier, List.of(carrier, n1, n2, far, dead), NO_BUBBLES));
    }

    @Test
    public void aCarrierAloneInADreamBubbleTakesNinetyPercent() {
        Char carrier = player(100, 40);
        List<Bubble> bubbles = List.of(new Bubble(new Strip(0, 40, 300, 41), 100));
        assertEquals(90_000, MobSkillModule.lucidBombDamage(carrier, List.of(carrier), bubbles));
    }
}
