package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.DemianFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.mob.RelMobZoneType;
import net.swordie.ms.world.field.ClockPacket;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The end of Damien's phase 1 (the Crystal window closes, his leaving action, his sword goes); his Shadow Zone; the fight clock. */
public class DemianPhaseGoldenTest {

    private static final int MOB_ID = 0x0086285F;

    @Test
    public void crystalWindowCloses() {
        assertBytes("4608 01 00000000", DemianFieldPacket.corruptionChange(true, 0));
    }

    @Test
    public void leavingAction() {
        assertBytes("FB06 5F288600 4F000000", MobPool.mobForcedSkillAction(MOB_ID, BossConstants.DEMIAN_PHASE1_END_ACTION));
    }

    @Test
    public void swordRemoved() {
        assertBytes("3E08 00 01000000", DemianFieldPacket.flyingSwordRemove(1));
    }

    @Test
    public void shadowZoneRegistered() {
        assertBytes("1D07 36488600 05000000 37488600",
                MobPool.registerRelMobZone(0x00864836, RelMobZoneType.SHADOW_ZONE, 0x00864837));
    }

    @Test
    public void fightClock() {
        assertBytes("3D03 11 00000000 08000000 FC786708 BCA07008",
                FieldPacket.clock(ClockPacket.elapsedTimer(8, 0x086778FC, 0x0870A0BC)));
    }
}
