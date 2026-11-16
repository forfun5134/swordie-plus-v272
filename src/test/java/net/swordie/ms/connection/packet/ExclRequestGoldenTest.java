package net.swordie.ms.connection.packet;

import org.junit.Test;

/** EXCL_REQUEST as GMS v272 sends it: one int, -1 (lethe-friend 2016 Channel 1 20:31:44.578, 4 of 4 packets). */
public class ExclRequestGoldenTest {

    @Test
    public void unlockCarriesMinusOneLikeGms() {
        PacketBytes.assertBytes("B100 FFFFFFFF", WvsContext.exclRequest());
    }
}
