package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.connection.packet.UserLocal;
import org.junit.Test;

import static org.junit.Assert.assertSame;

/**
 * Lucid's bomb blast (Out 1304, 272 0x1458f0c50) reaches the carrier through the field gate: with the gate holding it
 * the server took the HP but the client never showed the blast, its damage number or the knock-back.
 */
public class TimeBombAttackTransportTest {

    @Test
    public void lucidBlastReachesTheClientThroughTheFieldGate() {
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        try {
            var packet = UserLocal.timeBombAttack(0, -412, 33, 100, 37507);
            client.write(packet);
            assertSame(packet, channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
