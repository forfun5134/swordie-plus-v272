package net.swordie.ms.handlers.user;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** friend v272 logs b, lethe 2 19:50:31.979: the client's empty clock request is answered with the server's time. */
public class ServerTimeRequestTest {

    @Test
    public void theClockRequestIsAnsweredWithTheServerTime() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        List<OutPacket> sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);

        UserHandler.handleGetServerTime(chr, new InPacket(new byte[0]));

        assertEquals(1, sent.size());
        assertEquals(OutHeader.GET_SERVER_TIME.getValue(), sent.get(0).getHeader());
    }
}
