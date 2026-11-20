package net.swordie.ms.world.eventlist;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** Event List clicks of the Challenger World list as GMS v272 answers them (1117-evening Challenger World 4 Events). */
public class EventListChallengerClickTest {

    @Test
    public void bothHyperBurningMaxEntriesOpenTheGiftWindow() {
        assertEquals(EventList.ClickKind.BURNING, EventList.find(2, 1).click().kind());
        assertEquals(EventList.ClickKind.BURNING, EventList.find(2, 8).click().kind());
    }

    /** 18:28:58.042 EVENT_LIST_ENTRY_REQUEST 3/8, 18:28:58.085 OPEN_UI 1803 and nothing else. */
    @Test
    public void newRecruitMissionsOpensItsWindow() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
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
        EventListClicks.onEntry(chr, 3, 8, false);
        assertEquals(1, sent.size());
        assertBytes("FE04" + "0B070000", sent.get(0));
    }
}
