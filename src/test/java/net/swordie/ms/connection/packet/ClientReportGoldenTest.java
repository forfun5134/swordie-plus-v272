package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The answers to the client's self-info and status check requests. */
public class ClientReportGoldenTest {

    @Test
    public void answers() {
        assertBytes("D100 00 00000000 00000000 01", WvsContext.characterInfoLocal());
        assertBytes("B10B 2A000000 01", WvsContext.requestStatusCheck(42, true));
    }
}
