package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.connection.packet.PacketBytes;
import org.junit.Test;

/** MATRIX_RESULT (0x01F9) as GMS v272 sends it for the gemstone and level-up requests. */
public class MatrixResultV272GoldenTest {

    @Test
    public void gemstoneResult() {
        PacketBytes.assertBytes("F901 01000000 00000000 872A2500 06000000 00 00000000",
                V271Matrix.result(V271Matrix.REQ_GEMSTONE, 0, 0x252A87, 6, 0, 0));
    }

    @Test
    public void gemstoneResultWithManyItems() {
        PacketBytes.assertBytes("F901 01000000 00000000 67272800 28000000 00 00000000",
                V271Matrix.result(V271Matrix.REQ_GEMSTONE, 0, 0x282767, 0x28, 0, 0));
    }

    @Test
    public void levelUpResult() {
        PacketBytes.assertBytes("F901 02000000 00000000 6E7B3101 00000000",
                V271Matrix.result(V271Matrix.REQ_LEVEL_UP, 0, 0x01317B6E, 0));
    }

    @Test
    public void levelUpResultWithALevel() {
        PacketBytes.assertBytes("F901 02000000 00000000 6F7B3101 01000000",
                V271Matrix.result(V271Matrix.REQ_LEVEL_UP, 0, 0x01317B6F, 1));
    }
}
