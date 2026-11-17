package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** MATRIX_UPDATE with a registered and an unregistered special core. */
public class V271MatrixGoldenTest {

    /** A FILETIME that goes out as exactly this value (the converted form writes its halves swapped) */
    private static FileTime wire(long value) {
        FileTime ft = FileTime.fromLong(Long.rotateLeft(value, 32));
        ft.setConvertedForClient(true);
        return ft;
    }

    @Test
    public void updateWithSpecialCores() {
        FileTime forever = FileTime.fromType(FileTime.Type.MAX_TIME);
        FileTime expire = wire(0x01DD716BD29E1E00L);
        FileTime lapsed = wire(0x01DCFECE6970F200L);
        assertBytes("F801 03000000"
                + " 80969800 80969800 01000000 00 008005BB46E61702"
                + " 80C3C901 80C3C901 01000000 00 00F27069CEFEDC01"
                + " 96C3C901 96C3C901 01000000 01 001E9ED26B71DD01"
                + " 00 01 00000000", V271Matrix.update(List.of(
                new V271Matrix.CoreEntry(10000000, 1, false, forever),
                new V271Matrix.CoreEntry(30000000, 1, false, lapsed),
                new V271Matrix.CoreEntry(30000022, 1, true, expire))));
    }
}
