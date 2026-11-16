package net.swordie.ms.connection.packet;

import net.swordie.ms.util.container.Tuple;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * The aggro rank values GMS sends right before the aggro rank names in a boss fight: Quanah World Bosses.txt 22:25:07.174
 * (50 50 100) and Erel Light.txt 18:58:56.783 (100 0 100). The character name is replaced by a stand-in of the same form.
 */
public class AggroRankInfoGoldenTest {

    private static final int OPCODE_BYTES = 2;

    private static String built(String name, int... values) {
        byte[] data = UserLocal.aggroRankInfo(List.of(new Tuple<>(name, values))).getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void halfAndHalf() {
        assertEquals("010000000500" + "4c65746865" + "32000000" + "32000000" + "64000000", built("Lethe", 50, 50, 100));
    }

    @Test
    public void allOnOne() {
        assertEquals("010000000500" + "4c65746865" + "64000000" + "00000000" + "64000000", built("Lethe", 100, 0, 100));
    }
}
