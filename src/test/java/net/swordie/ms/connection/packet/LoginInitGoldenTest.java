package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The dragon ball and scroll fever packets GMS sends on every login. */
public class LoginInitGoldenTest {

    @Test
    public void dragonBallUpdateMatchesGms() {
        assertBytes("DC020000000000000000000000", WvsContext.dragonBallUpdate());
    }

    @Test
    public void scrollUpgradeFeverTimeMatchesGms() {
        assertBytes("C501" + "05000000", WvsContext.scrollUpgradeFeverTime(5));
    }
}
