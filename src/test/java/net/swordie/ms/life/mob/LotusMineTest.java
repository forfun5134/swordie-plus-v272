package net.swordie.ms.life.mob;

import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.handlers.MobPatternHandler;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Lotus's mines (Mob.wz 8881107 / 8881157 / 8881207: selfDestruction removeAfter 5) blow up on their own: GMS
 * removes each about 5.3 s after it came with leave type 2 (Quanah World Bosses 22:32:08.007 -> 22:32:13.327).
 */
public class LotusMineTest {

    private static final int MINE = 8881207;
    private static final int MOB_WZ_REMOVE_AFTER = 5;

    private static long fuseOf(boolean selfDestruction, int removeAfter) {
        MobInfo before = MobData.getMobs().get(MINE);
        MobInfo info = new MobInfo(MINE);
        info.setSelfDestruction(selfDestruction);
        info.setSelfDestructionAfter(removeAfter);
        MobData.addMob(info);
        try {
            return new Mob(MINE).selfDestructionDelayMs();
        } finally {
            if (before == null) {
                MobData.getMobs().remove(MINE);
            } else {
                MobData.addMob(before);
            }
        }
    }

    @Test
    public void aMineBlowsUpAfterItsMobWzRemoveAfter() {
        assertEquals(5000, fuseOf(true, MOB_WZ_REMOVE_AFTER));
    }

    @Test
    public void aMobWithoutSelfDestructionHasNoFuse() {
        assertEquals(0, fuseOf(false, MOB_WZ_REMOVE_AFTER));
    }

    @Test
    public void onlyLotusMinesGetTheFuse() {
        for (int mine : new int[]{8881107, 8881157, 8881207}) {
            assertTrue(MobPatternHandler.isLotusMine(mine));
        }
        for (int other : new int[]{8881100, 8881108, 8881209, 8880800}) {
            assertFalse(MobPatternHandler.isLotusMine(other));
        }
    }

    @Test
    public void theMinesLeaveLikeGms() {
        assertEquals("C506" + "BFC41000" + "0200",
                HexFormat.of().withUpperCase().formatHex(MobPool.leaveField(0x0010C4BF, DeathType.EXPLODE).getData()));
    }
}
