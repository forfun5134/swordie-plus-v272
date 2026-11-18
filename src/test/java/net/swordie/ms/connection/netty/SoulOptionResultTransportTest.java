package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.connection.packet.UserPacket;
import org.junit.Test;

import static org.junit.Assert.assertSame;

/**
 * 272 0x14258d920: the Soul Weapon tab of the Enhance window locks itself after a soul request (0x145d7dbb0(1)) and
 * unlocks only on its event from SOUL_ENCHANTER_RESULT or SOUL_OPTION_RESULT (listener 0x14258e070). With the field
 * gate holding SOUL_OPTION_RESULT the soul was applied but the window stayed frozen.
 */
public class SoulOptionResultTransportTest {

    @Test
    public void soulResultsReachTheClientThroughTheFieldGate() {
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        try {
            var option = UserPacket.soulOptionResult(true, false, 1250996, 2483392);
            client.write(option);
            assertSame(option, channel.readOutbound());
            var socket = UserPacket.soulEnchanterResult(true);
            client.write(socket);
            assertSame(socket, channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
