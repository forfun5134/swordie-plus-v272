package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** MATRIX_UPDATE as GMS v272 sends it: the notice flag is set on every packet (90 of 90 in the v272 logs). */
public class V271MatrixUpdateV272GoldenTest {
    private static final FileTime FOREVER = FileTime.fromType(FileTime.Type.MAX_TIME);

    /** gms-1111-v272-1111-night 2234 Channel 1 22:39:32.332, a job advancement */
    @Test
    public void noCoresAndTheNoticeFlag() {
        assertBytes("F801" + "00000000" + "00" + "01" + "00000000", V271Matrix.update(List.of()));
    }

    /** gms-1111-v272-1111-night 2356 Channel 1 24:35:15.867, the answer to MATRIX_UPDATE_REQUEST type 2 (node 3242862) */
    @Test
    public void coreRequestAnswerCarriesTheNoticeFlag() {
        assertBytes("F801 05000000"
                + " DEE49800 DEE49800 01000000 00 008005BB46E61702"
                + " DFE49800 DFE49800 01000000 00 008005BB46E61702"
                + " E0E49800 E0E49800 01000000 00 008005BB46E61702"
                + " E1E49800 E1E49800 01000000 00 008005BB46E61702"
                + " 6E7B3101 6E7B3101 01000000 00 008005BB46E61702"
                + " 00 01 00000000", V271Matrix.update(List.of(
                new V271Matrix.CoreEntry(10020062, 1, false, FOREVER),
                new V271Matrix.CoreEntry(10020063, 1, false, FOREVER),
                new V271Matrix.CoreEntry(10020064, 1, false, FOREVER),
                new V271Matrix.CoreEntry(10020065, 1, false, FOREVER),
                new V271Matrix.CoreEntry(20020078, 1, false, FOREVER))));
    }
}
