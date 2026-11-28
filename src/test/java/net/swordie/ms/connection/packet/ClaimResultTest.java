package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** CLAIM_RESULT in the read order of the client's handler (272 0x146029260); a report is not known on GMS. */
public class ClaimResultTest {

    @Test
    public void registeredCarriesPerDayAndUsed() {
        assertBytes("BF0002000F00000001000000", ClaimResult.packet(ClaimResult.registered(15, 1)));
    }

    @Test
    public void refusalsAreTheResultCodeAlone() {
        assertBytes("BF0042", ClaimResult.packet(ClaimResult.of(ClaimResult.Type.CHECK_NAME)));
        assertBytes("BF0049", ClaimResult.packet(ClaimResult.of(ClaimResult.Type.CANNOT_REPORT_SELF)));
        assertBytes("BF0047", ClaimResult.packet(ClaimResult.of(ClaimResult.Type.OTHER_CHANNEL)));
        assertBytes("BF0044", ClaimResult.packet(ClaimResult.of(ClaimResult.Type.LIMIT_EXCEEDED)));
    }
}
