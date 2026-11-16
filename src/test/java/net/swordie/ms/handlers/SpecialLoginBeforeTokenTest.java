package net.swordie.ms.handlers;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.Util;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * On a fresh launch the v272.2 client can send SPECIAL_LOGIN_AUTH_REQUEST before the launcher's token is in place
 * (01 F3 F9 05 08 84 54 00 00, then QUICK_LOGIN_REQUEST 5F 3B F5 4F with the real token on the same connection). It
 * used to get the "This login has expired" pop-up and a refused CHECK_PASSWORD_RESULT although the login that
 * follows works.
 */
public class SpecialLoginBeforeTokenTest {

    @Test
    public void anUnknownSpecialLoginOnAFreshConnectionWaitsForTheQuickLogin() {
        List<OutPacket> sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);

        LoginHandler.handleSpecialLoginAuthRequest(client,
                new InPacket(Util.getByteArrayByString("01 F3 F9 05 08 84 54 00 00")));

        assertEquals(0, sent.size());
        assertNull(client.getUser());
    }
}
