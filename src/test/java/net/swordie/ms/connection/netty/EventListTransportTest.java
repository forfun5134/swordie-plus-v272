package net.swordie.ms.connection.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.packet.EventListPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class EventListTransportTest {
    private boolean gateWasHold;
    @org.junit.Before public void gateOnHold(){gateWasHold=FieldGateMode.INSTANCE.isHold();FieldGateMode.INSTANCE.setHold(true);}
    @org.junit.After public void gateRestore(){FieldGateMode.INSTANCE.setHold(gateWasHold);}

    @Test
    public void modernGiftListAndRefreshReachTheClientThroughTheQaFilterAndEncoder() {
        byte[] seed = {(byte) 0xBC, 0x51, 0x42, (byte) 0xF2};
        var channel = new EmbeddedChannel(new PacketEncoder());
        var client = new Client(channel, seed.clone(), new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        var chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setName("EventQA");
        client.setChr(chr);
        client.setFieldTestGate(true);
        try {
            assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("REQUEST_EVENT_LIST"));
            var packets = List.of(
                    EventListPacket.invalidate(),
                    EventListPacket.list(null, List.of()));
            for (var packet : packets) {
                byte[] expected = packet.getData().clone();
                client.write(packet);
                assertArrayEquals(expected, readChannelFrame(channel, seed, expected.length));
                assertNull(channel.readOutbound());
            }

            var unverified = new OutPacket(OutHeader.MESSAGE);
            unverified.encodeByte(127);
            client.write(unverified);
            assertNull("Unrelated, unverified messages must remain blocked", channel.readOutbound());
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    private static byte[] readChannelFrame(EmbeddedChannel channel, byte[] seed, int length) {
        ByteBuf wire = channel.readOutbound();
        assertNotNull("The event response must pass the QA filter and reach the encoder", wire);
        try {
            wire.skipBytes(wire.readableBytes() - length);
            byte[] plain = new byte[wire.readableBytes()];
            wire.readBytes(plain);
            MapleCrypto.encInit(seed[0], plain, true);
            MapleCrypto.getNewIv(seed);
            return plain;
        } finally {
            wire.release();
        }
    }
}
