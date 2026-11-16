package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.PapulatusFieldPacket;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusFieldObject;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusTweezerInfo;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * Papulatus' field objects as GMS v272 sends them (opcode 0x0397): a tweezer is 17 bytes, one byte more than on
 * 271.5 (client 272 0x143a82260: 4 4 4 after the index, then 1); the other kinds are as before.
 */
public class PapulatusFieldObjectV272GoldenTest {

    private static final int TWEEZERS = 6;
    private static final int RUNNING = 1, OVER = 0;

    @Test
    public void tweezersWhenTheFightStarts() {
        assertBytes("97030200000006000000"
                + "0000000001000000000000000000000000" + "0100000001000000000000000000000000"
                + "0200000001000000000000000000000000" + "0300000001000000000000000000000000"
                + "0400000001000000000000000000000000" + "0500000001000000000000000000000000",
            PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.tweezers(tweezers(RUNNING))));
    }

    @Test
    public void tweezersWhenTheFightIsOver() {
        assertBytes("97030200000006000000"
                + "0000000000000000000000000000000000" + "0100000000000000000000000000000000"
                + "0200000000000000000000000000000000" + "0300000000000000000000000000000000"
                + "0400000000000000000000000000000000" + "0500000000000000000000000000000000",
            PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.tweezers(tweezers(OVER))));
    }

    @Test
    public void theOtherKindsAreUnchanged() {
        assertBytes("970301000000D0070000",
            PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.laserEnd(2000)));
        assertBytes("97030000000000000000",
            PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.lasers(new ArrayList<>())));
        assertBytes("9703040000000100C0D40100",
            PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.alarmClockTimer(true, false, 120000)));
        assertBytes("97030500000035B3810000",
            PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.alarmState(8500021, false)));
    }

    private static List<PapulatusTweezerInfo> tweezers(int state) {
        List<PapulatusTweezerInfo> tweezers = new ArrayList<>();
        for (int i = 0; i < TWEEZERS; i++) {
            tweezers.add(new PapulatusTweezerInfo(i, state, 0, 0));
        }
        return tweezers;
    }
}
