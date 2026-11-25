package net.swordie.ms.connection.packet;

import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** STAT_CHANGED: the bytes GMS sends (14 payload bytes). */
public class StatChangedGoldenTest {

    @Test
    public void statChangedMatchesGms() {
        assertBytes("A4000000020000000000000000017900",
                WvsContext.statChanged(Map.of(), false, (byte) 2, (byte) 0x79, (short) 0));
    }
}
