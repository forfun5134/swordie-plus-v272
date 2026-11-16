package net.swordie.ms.handlers;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.InPacket;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

/**
 * Packets from a connection that hasn't logged in (audit F-33, Review Focus 1): handlers reachable before login must
 * ignore them instead of throwing. An exception here doesn't disconnect, but every packet printed a stack trace.
 */
public class PreLoginPacketTest {

    private static Client clientWithNoUser() {
        return new Client(new EmbeddedChannel(), new byte[4], new byte[4]);
    }

    /** a short-prefixed string, as the client encodes it */
    private static byte[] packet(String... strings) {
        var out = new java.io.ByteArrayOutputStream();
        for (String s : strings) {
            byte[] b = s.getBytes(StandardCharsets.US_ASCII);
            out.write(b.length & 0xFF);
            out.write((b.length >> 8) & 0xFF);
            out.writeBytes(b);
        }
        out.writeBytes(new byte[16]);
        return out.toByteArray();
    }

    @Test
    public void charSelectFromAConnectionWithNoLoginIsIgnored() {
        LoginHandler.handleCharSelect(clientWithNoUser(), new InPacket(packet("123456")));
    }

    @Test
    public void picChangeFromAConnectionWithNoLoginIsIgnored() {
        LoginHandler.handleChangeSpwRequest(clientWithNoUser(), new InPacket(packet("111111", "222222")));
    }

    /** CHECK_SPW_REQUEST (op 121) is reachable before login too, and it authorizes character select. */
    @Test
    public void picCheckFromAConnectionWithNoLoginIsRefused() {
        Client c = clientWithNoUser();

        Assert.assertFalse(LoginHandler.handleCheckSpwRequest(c, new InPacket(new byte[16])));
        Assert.assertFalse(c.isAuthorized());
    }

    @Test
    public void charSelectWithoutPicFromAConnectionWithNoLoginIsIgnored() {
        LoginHandler.handleCharSelectNoPic(clientWithNoUser(), new InPacket(new byte[16]));
    }

    /** WORLD_INFO_REQUEST clears the account until a world is chosen again. */
    @Test
    public void charSelectAfterTheWorldListClearedTheAccountIsIgnored() {
        Client c = clientWithNoUser();
        c.setUser(new User("tester"));
        c.setAuthorized(true);

        LoginHandler.handleCharSelect(c, new InPacket(packet("123456")));
    }
}
