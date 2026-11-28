package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;

/**
 * Verus Hilla's MOB_ATTACK_BLOCK as GMS sends it: attacks 0, 1, 4, 5, 6 and 7 blocked from her entry while her HP is
 * at 75% or more, attacks 3 and 8 from the first hit that takes her below 75% to her death.
 */
public class VerusHillaAttackBlockTest {

    private static final int VERUS_HILLA_OBJECT_ID = 0x13330ED6;
    private static final long MAX_HP = 10_000;

    private static String payload(List<Integer> blocked) {
        Mob mob = new Mob(BossConstants.VERUS_HILLA_HARD);
        mob.setObjectId(VERUS_HILLA_OBJECT_ID);
        return hex(MobPool.mobAttackBlock(mob, blocked)).replace(" ", "").substring(4);
    }

    @Test
    public void fullHpBlocksTheBoneWavesAsGms() {
        assertEquals(VerusHillaInstanceHelper.FULL_HP_BLOCKED_ATTACKS, VerusHillaInstanceHelper.blockedAttacks(MAX_HP, MAX_HP));
        assertEquals(VerusHillaInstanceHelper.FULL_HP_BLOCKED_ATTACKS, VerusHillaInstanceHelper.blockedAttacks(7503, MAX_HP));
        assertEquals(VerusHillaInstanceHelper.FULL_HP_BLOCKED_ATTACKS, VerusHillaInstanceHelper.blockedAttacks(7500, MAX_HP));
        assertEquals("D60E3313" + "06000000" + "00000000" + "01000000" + "04000000" + "05000000" + "06000000" + "07000000",
                payload(VerusHillaInstanceHelper.FULL_HP_BLOCKED_ATTACKS));
    }

    @Test
    public void belowThreeQuartersAllowsTheBoneWavesAsGms() {
        assertEquals(VerusHillaInstanceHelper.LOW_HP_BLOCKED_ATTACKS, VerusHillaInstanceHelper.blockedAttacks(7498, MAX_HP));
        assertEquals(VerusHillaInstanceHelper.LOW_HP_BLOCKED_ATTACKS, VerusHillaInstanceHelper.blockedAttacks(1, MAX_HP));
        assertEquals("D60E3313020000000300000008000000", payload(VerusHillaInstanceHelper.LOW_HP_BLOCKED_ATTACKS));
    }
}
