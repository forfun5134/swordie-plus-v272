package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.familiar.FamiliarModifiedType;
import net.swordie.ms.connection.packet.UserLocal;
import org.junit.Test;

import static org.junit.Assert.assertSame;

/** The familiar window waits for FAMILIAR_MODIFY_RESULT after an extract, fuse or rank-up; the field gate must pass it. */
public class FamiliarResultTransportTest {

    @Test
    public void extractResultReachesTheClientThroughTheFieldGate() {
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        try {
            var packet = UserLocal.familiarModifyResult(FamiliarModifiedType.Extract, 1485);
            client.write(packet);
            assertSame(packet, channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
