package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.handlers.MobPatternHandler;
import net.swordie.ms.handlers.MobPatternHandler.RunObjects;
import net.swordie.ms.handlers.MobPatternHandler.RunTarget;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertSame;

/**
 * A pattern boss attacks only after the run start reply (Out 1860, 272 0x744) reaches its controller: GMS sends it for
 * every Lotus pattern (Quanah World Bosses 22:31:49.777, 225 bytes for 100000005), and with the field gate holding it
 * Lotus asked for its patterns and never attacked.
 */
public class MobPatternStartTransportTest {

    @Test
    public void lotusRunStartReachesTheClientThroughTheFieldGate() {
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        try {
            Mob lotus = new Mob(8881100);
            lotus.setObjectId(0x0010C2E8);
            lotus.setPosition(new Position(0, -16));
            byte[] where = HexFormat.of().parseHex("00000000F0FFFFFF0173000000F0FFFFFF");
            var packet = MobPatternHandler.startPattern(lotus, 1000, 0, 100000005, 0, where, 0, 0, List.of(),
                    List.of(), List.of(), RunObjects.NONE, RunTarget.NONE, false, List.of());
            client.write(packet);
            assertSame(packet, channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
