package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.Mockito;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Magnus's Soul (8880001) is every Magnus's Mob.wz revive, so the kill leaves one soul as on GMS and the fight's helper
 * spawns nothing more.
 */
public class MagnusDeathTest {

    @Test
    public void theKillSpawnsNoExtraSoul() {
        int[] magnuses = {BossConstants.EASY_MAGNUS_TEMPLATE, BossConstants.NORMAL_MAGNUS_TEMPLATE,
                BossConstants.HARD_MAGNUS_TEMPLATE};
        for (int template : magnuses) {
            Field field = Mockito.mock(Field.class);
            Mob magnus = new Mob(template);
            magnus.setField(field);
            new MagnusInstanceHelper().onMobDeath(field, magnus);
            verify(field, never()).spawnMobRevivedFrom(anyInt(), any(), anyLong());
        }
    }
}
