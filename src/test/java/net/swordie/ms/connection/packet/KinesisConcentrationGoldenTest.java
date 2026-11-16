package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Concentration's MP absorb effect as GMS sends it (Kinesis Skills.txt 12:30:00.864, level 200, skill level 20). */
public class KinesisConcentrationGoldenTest {

    private static final int CONCENTRATION = 142120008;

    @Test
    public void effectMatchesGms() {
        assertBytes("EE04 01 48 94 78 08 C8 00 00 00 01 00 00 00 FF FF FF FF",
                UserPacket.effect(Effect.skillUse(CONCENTRATION, 200, 1, 0)));
    }
}
