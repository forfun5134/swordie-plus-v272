package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** friend v272 logs b, lethe 1 19:05:54.336 and lethe 6: the state check goes out once the character is in, then every 1800 s. */
public class ClientStateCheckTest {

    @Test
    public void theCheckGoesOutOnEntryThenEveryHalfHour() {
        Field field = Mockito.mock(Field.class);
        Char chr = new Char() {
            @Override
            public Field getField() {
                return field;
            }
        };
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

        long login = 1_000_000;
        chr.checkClientState(login);
        chr.checkClientState(login + 1_799_000);
        chr.checkClientState(login + 1_800_000);

        assertEquals(2, sent.size());
        assertEquals(OutHeader.CLIENT_STATE_CHECK.getValue(), sent.get(0).getHeader());
    }
}
