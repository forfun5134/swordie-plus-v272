package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** GMS v272's job-change packets (gms-1111-v272-1111-night 2234 Channel 1 22:39:32.332, Lethe's 1st job). */
public class JobChangeGoldenTest {
    @Test
    public void theTimerIsClosed() {
        assertBytes("0802" + "00000000", WvsContext.timer520(0));
    }

    @Test
    public void theOwnLinkCarriesItsLinkId() {
        assertBytes("3A02" + "04000000" + "6813C700" + "802B530B" + "00000000" + "40C4C404",
                WvsContext.linkedSkillOwnInfo(0xC71368, 190000000, 0, 80004160));
    }
}
