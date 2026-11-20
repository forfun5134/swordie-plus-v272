package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.KalosFieldPacket;
import net.swordie.ms.connection.packet.field.kalos.KalosResult;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** KALOS_FIELD_RESULT type 2 sub 31 for the 272 reader: 0x140424100 six ints, 0x1431b2730 n and n spots. */
public class KalosFrenzyV272GoldenTest {

    @Test
    public void frenzyStart() {
        assertBytes("E208" + "02000000" + "1F000000"
                        + "A7828700" + "01000000" + "03000000" + "00000000" + "A00F0000" + "00000000"
                        + "03000000" + "FB01000044FCFFFF" + "B7FFFFFF27FFFFFF" + "DB02000053000000",
                KalosFieldPacket.result(KalosResult.frenzyStart(8880807, 1, 0, 4000, 0,
                        List.of(new int[]{507, -956}, new int[]{-73, -217}, new int[]{731, 83}))));
    }

    @Test
    public void frenzyEndHasNoBody() {
        assertBytes("E208" + "02000000" + "20000000", KalosFieldPacket.result(KalosResult.frenzyEnd(false)));
        assertBytes("E208" + "02000000" + "21000000", KalosFieldPacket.result(KalosResult.frenzyEnd(true)));
    }
}
