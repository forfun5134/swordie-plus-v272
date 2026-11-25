package net.swordie.ms.connection.packet;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobTemporaryStat;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MobStatSetEmptyMaskGoldenTest {

    @Test
    public void emptyMaskCarriesTheTrailingByte() {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(0x008C3E22);
        when(mob.getCalcDamageIndex()).thenReturn((byte) 3);
        when(mob.getMovementStatChanges()).thenReturn((byte) 2);
        assertBytes("DA06223E8C00" + "00".repeat(20) + "00000302", MobPool.statSet(mob, (short) 0));
    }

    /** GMS v272 Aran.txt 21:56:07.942: an empty mask still ends with the calc damage index and the movement byte. */
    @Test
    public void gmsEmptyMaskSetMatchesTheBytes() {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(0x007A1D94);
        when(mob.getCalcDamageIndex()).thenReturn((byte) 2);
        when(mob.getMovementStatChanges()).thenReturn((byte) 1);
        assertBytes("DA06941D7A00" + "00".repeat(20) + "00000201", MobPool.statSet(mob, (short) 0));
    }
}
