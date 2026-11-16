package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class KannaShikigamiTargetTest {

    private static final Position KANNA = new Position(100, 0);

    private static Mob mob(int x, int eliteType, boolean alive) {
        Mob mob = mock(Mob.class);
        when(mob.getPosition()).thenReturn(new Position(x, 0));
        when(mob.getEliteType()).thenReturn(eliteType);
        when(mob.isAlive()).thenReturn(alive);
        when(mob.isShownToField()).thenReturn(true);
        return mob;
    }

    @Test
    public void nearestLivingMobIsTheTarget() {
        Mob far = mob(400, 0, true);
        Mob near = mob(150, 0, true);
        Mob dead = mob(100, 0, false);
        Assert.assertSame(near, KannaShikigamiAi.nearestTarget(List.of(far, near, dead), KANNA, false));
    }

    @Test
    public void eliteNextToKannaIsPassedOver() {
        Mob elite = mob(100, 1, true);
        Mob normal = mob(500, 0, true);
        Assert.assertSame(normal, KannaShikigamiAi.nearestTarget(List.of(elite, normal), KANNA, false));
    }

    @Test
    public void eliteBossAloneGivesNoTarget() {
        Assert.assertNull(KannaShikigamiAi.nearestTarget(List.of(mob(120, 3, true)), KANNA, false));
    }

    @Test
    public void withEliteTargetsOnTheEliteNextToKannaIsTheTargetAsOnGms() {
        Mob elite = mob(100, 1, true);
        Mob normal = mob(500, 0, true);
        Assert.assertSame(elite, KannaShikigamiAi.nearestTarget(List.of(elite, normal), KANNA, true));
    }

    @Test
    public void aMobTheMapWasNotSentYetIsNeverTheTarget() {
        Mob entering = mob(100, 0, true);
        when(entering.isShownToField()).thenReturn(false);
        Mob eliteEntering = mob(110, 1, true);
        when(eliteEntering.isShownToField()).thenReturn(false);
        Mob known = mob(500, 0, true);
        Assert.assertSame(known, KannaShikigamiAi.nearestTarget(List.of(entering, eliteEntering, known), KANNA, true));
        Assert.assertNull(KannaShikigamiAi.nearestTarget(List.of(entering, eliteEntering), KANNA, true));
    }
}
