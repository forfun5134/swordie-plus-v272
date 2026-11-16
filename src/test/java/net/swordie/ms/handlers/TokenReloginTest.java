package net.swordie.ms.handlers;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.Server;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * A relogin (the menu's exit, a World Leap) logs in at QUICK_LOGIN_REQUEST, gets its world list from
 * CHECK_LOGIN_AUTH_INFO and then sends SPECIAL_LOGIN_AUTH_REQUEST with the same token. GMS answers that one without a
 * login result (friend1112b Login Quanah World 21:44:20.551); it used to get CHECK_PASSWORD_RESULT 7 ("The ID you
 * entered is currently logged in"), whose OK closes the client.
 */
public class TokenReloginTest {

    private static final int USER_ID = 4343;

    @Test
    public void theTokenLoginOnItsOwnConnectionIsNotRefused() {
        int token = 900_000_000 + (int) Math.abs(System.nanoTime() % 1_000_000);
        List<OutPacket> sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        assertTrue(Server.getInstance().addLaunchToken(Integer.toUnsignedString(token), USER_ID, false,
                Server.LAUNCH_TOKEN_MINUTES));
        assertEquals(USER_ID, Server.getInstance().getUserIdFromAuthToken(Integer.toUnsignedString(token), true,
                client.getIP()));
        User user = new User();
        user.setId(USER_ID);
        client.setUser(user);

        byte[] body = ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN).put((byte) 0).putInt(token)
                .putInt(0).array();
        LoginHandler.handleSpecialLoginAuthRequest(client, new InPacket(body));

        assertEquals(0, sent.size());
        assertSame(user, client.getUser());
    }
}
