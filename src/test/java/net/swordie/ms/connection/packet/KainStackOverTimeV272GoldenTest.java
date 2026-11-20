package net.swordie.ms.connection.packet;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Kain's stack result as the v272 client reads it: 0x145a451e0 reads the skill, 0x14072f500 an int it subtracts from
 * the clock, then 0x14072e800 (unchanged from 271.5) stack, max, interval and a byte. The 271.5 form without the
 * second int left the client one byte short (Error 38, DataLen 19, Remain 1) on the first Scattering Shot.
 */
public class KainStackOverTimeV272GoldenTest {
    private static final int SCATTERING_SHOT = 63101004;
    private static final int STACK = 1;
    private static final int MAX_STACK = 3;
    private static final int INTERVAL = 6000;
    private static final int PACKET_BYTES = 2 + 4 * 5 + 1;

    @Test
    public void timerElapsedFollowsTheSkill() {
        PacketBytes.assertBytes("EF05 4CD8C203 00000000 01000000 03000000 70170000 00",
                UserLocal.kainStackOverTimeSkillIncreaseResult(SCATTERING_SHOT, 0, STACK, MAX_STACK, INTERVAL));
    }

    @Test
    public void sizeIsWhatThe272ReaderTakes() {
        assertEquals(PACKET_BYTES, UserLocal.kainStackOverTimeSkillIncreaseResult(SCATTERING_SHOT, 0, STACK, MAX_STACK,
                INTERVAL).getData().length);
    }
}
