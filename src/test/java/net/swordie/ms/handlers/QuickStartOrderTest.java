package net.swordie.ms.handlers;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.QuickStart;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Util;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class QuickStartOrderTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int CHALLENGER_WORLD = 0x34;
    private static final int LAST_CHAR_ID = 0xD3D53B;

    private static byte[] body(OutPacket packet) {
        return Arrays.copyOfRange(packet.getData(), Short.BYTES, packet.getData().length);
    }

    @Test
    public void theLatestWorldIsTheLastPlayedWorld() {
        var records = new QuickStart.Records(new QuickStart.Entry(CHALLENGER_WORLD, 0, LAST_CHAR_ID),
                QuickStart.Entry.NONE);
        OutPacket packet = Login.latestConnectedWorld(records);
        assertEquals(OutHeader.LATEST_CONNECTED_WORLD.getValue(), packet.getHeader());
        assertArrayEquals(Util.getByteArrayByString("34 00 00 00"), body(packet));
    }

    @Test
    public void aLoginThatNeverPlayedSelectsNoWorld() {
        assertArrayEquals(Util.getByteArrayByString("FE 00 00 00"), body(Login.latestConnectedWorld(null)));
        assertArrayEquals(Util.getByteArrayByString("FE 00 00 00"),
                body(Login.latestConnectedWorld(QuickStart.Records.NONE)));
    }

    private static Client client(List<OutPacket> sent) {
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        return new Client(channel, new byte[4], new byte[4]);
    }

    @Test
    public void theQuickLoginCharacterFollowsTheListEnd() {
        List<OutPacket> sent = new ArrayList<>();
        LoginHandler.handleWorldListRequest(client(sent), new InPacket(new byte[0]));

        assertTrue(sent.size() >= 3);
        OutPacket end = sent.get(sent.size() - 3);
        assertEquals(OutHeader.WORLD_INFORMATION.getValue(), end.getHeader());
        assertEquals((byte) 0xFF, body(end)[0]);
        assertEquals(OutHeader.LATEST_CONNECTED_WORLD.getValue(), sent.get(sent.size() - 2).getHeader());
        assertEquals(OutHeader.QUICK_LOGIN.getValue(), sent.get(sent.size() - 1).getHeader());
        assertEquals(1, sent.stream().filter(p -> p.getHeader() == OutHeader.QUICK_LOGIN.getValue()).count());
    }

    /** lethe-skip-arcane 2055 Login 20:55:24.782: the menu's Log Out, back on the title after its relogin. */
    private static final String LOG_OUT_WORLD_LIST_REQUEST =
            "34 00 00 00 00 00 00 00 89 BB C7 00 01 34 00 00 00 00 00 00 00 89 BB C7 00 FF FF FF FF";
    private static final String WORLD_INFO_REQUEST = "01";
    private static final byte LIST_END_WORLD = (byte) 0xFF;

    @Test
    public void aLogOutGetsOneWorldListThatEndsWithTheQuickLoginCharacter() {
        List<OutPacket> sent = new ArrayList<>();
        Client client = client(sent);
        User user = new User();
        user.setId(1);
        client.setUser(user);

        LoginHandler.handleWorldListRefresh(client,
                new InPacket(Util.getByteArrayByString(LOG_OUT_WORLD_LIST_REQUEST)));
        assertEquals(0, sent.size());
        LoginHandler.handleWorldListRequest(client, new InPacket(Util.getByteArrayByString(WORLD_INFO_REQUEST)));

        assertEquals(1, sent.stream().filter(p -> p.getHeader() == OutHeader.WORLD_INFORMATION.getValue()
                && body(p)[0] == LIST_END_WORLD).count());
        assertEquals(1, sent.stream().filter(p -> p.getHeader() == OutHeader.LATEST_CONNECTED_WORLD.getValue())
                .count());
        assertEquals(OutHeader.LATEST_CONNECTED_WORLD.getValue(), sent.get(sent.size() - 2).getHeader());
        assertEquals(OutHeader.QUICK_LOGIN.getValue(), sent.get(sent.size() - 1).getHeader());
    }

    @Test
    public void theTitleRequestAloneSendsNothing() {
        List<OutPacket> sent = new ArrayList<>();
        Client client = client(sent);
        User user = new User();
        user.setId(1);
        client.setUser(user);

        LoginHandler.handleQuickLoginRequest(client, new InPacket(new byte[0]));

        assertEquals(0, sent.size());
    }
}
