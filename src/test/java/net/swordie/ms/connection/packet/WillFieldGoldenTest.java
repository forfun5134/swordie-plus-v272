package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.WillFieldPacket;
import net.swordie.ms.life.mob.Mob;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Will's moonlight crossing and test packets, as GMS sends them (Full Clear Lucid and Will Easy Mode). */
public class WillFieldGoldenTest {

    @Test
    public void moonlightCrossingMatchesGms() {
        // 16:24:30.751 and 16:26:54.850
        assertBytes("A50801000000", WillFieldPacket.moonlightUseTransition(true));
        assertBytes("AF0506007074646F776E00", UserLocal.teleportToPortal("ptdown"));
        assertBytes("AF05040070747570 00", UserLocal.teleportToPortal("ptup"));
    }

    @Test
    public void moonlightEffectAndBeholderMatchGms() {
        // 16:27:18.314, 16:27:30.370, 16:26:54.379
        assertBytes("AA08", WillFieldPacket.moonlightShowEffect());
        assertBytes("AB08", WillFieldPacket.moonlightShowEffectEnd());
        assertBytes("AC08", WillFieldPacket.beholderClear());
    }

    @Test
    public void testStartAndBreakActionsMatchGms() {
        Mob will = mock(Mob.class);
        when(will.getObjectId()).thenReturn(0x01260C4A);
        // 16:30:45.720 and 16:31:04.692
        assertBytes("F806 4A0C2601 E2FFFFFF 01 00", MobPool.skillAction(will, -30, true, false));
        assertBytes("F606 4A0C2601 02000000 00", MobPool.mobAttackAction(will.getObjectId(), 2, false));
    }
}
