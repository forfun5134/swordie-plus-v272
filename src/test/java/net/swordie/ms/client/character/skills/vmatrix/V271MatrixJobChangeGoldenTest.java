package net.swordie.ms.client.character.skills.vmatrix;

import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** MATRIX_UPDATE at a job advancement (gms-1111-v272-1111-night 2234 Channel 1 22:39:32.332 to 23:15:46.812). */
public class V271MatrixJobChangeGoldenTest {
    @Test
    public void noCoresAndTheNoticeFlag() {
        assertBytes("F801" + "00000000" + "00" + "01" + "00000000", V271Matrix.jobChangeUpdate(List.of()));
    }

    @Test
    public void theSameCoresWithoutANoticeOutsideAnAdvancement() {
        assertBytes("F801" + "00000000" + "00" + "00", V271Matrix.update(List.of()));
    }
}
