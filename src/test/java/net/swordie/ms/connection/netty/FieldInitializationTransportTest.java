package net.swordie.ms.connection.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;
import static org.junit.Assert.*;

public class FieldInitializationTransportTest {
    @Test public void rewardQuestWaitsForCharacterDataAndUsesTheChannelCipher() {
        // Captured v271 login seed and the quest that became opcode 159 in the crash.
        byte[] seed={(byte)0xBC,0x51,0x42,(byte)0xF2};
        var channel=new EmbeddedChannel(new PacketEncoder());
        var client=new Client(channel,seed.clone(),new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        try {
            client.beginFieldInitialization();
            var quest=new Quest(26438,QuestStatus.Started);quest.setQrValue("000");
            var update=WvsContext.message(MessagePacket.questRecordMessage(quest));
            byte[] expected=update.getData();
            client.write(update);
            assertNull("Quest projection must not be sent before SET_FIELD",channel.readOutbound());

            var chr=new Char();chr.setAvatarData(new AvatarData());
            chr.getAvatarData().setCharacterStat(new CharacterStat(true));
            chr.getAvatarData().getCharacterStat().setName("LoginQA");client.setChr(chr);
            var enter=new OutPacket(OutHeader.CHANNEL_ENTER_FLAG);enter.encodeByte(1);
            client.write(enter);
            assertArrayEquals(enter.getData(),readChannelFrame(channel,seed));
            assertNull(channel.readOutbound());
            var field=new OutPacket(OutHeader.SET_FIELD);field.encodeByte(0);
            client.write(field);
            assertArrayEquals(field.getData(),readChannelFrame(channel,seed));
            assertArrayEquals(expected,readChannelFrame(channel,seed));
            assertNull(channel.readOutbound());
            client.write(update);
            assertArrayEquals(expected,readChannelFrame(channel,seed));
        } finally {channel.finishAndReleaseAll();}
    }

    @Test public void abortedInitializationDoesNotReleaseQueuedUpdates() {
        var channel=new EmbeddedChannel();var client=new Client(channel,new byte[4],new byte[4]);
        try {
            client.beginFieldInitialization();
            var update=new OutPacket(OutHeader.MESSAGE);update.encodeByte(13);
            client.write(update);client.close();
            assertNull(channel.readOutbound());
            assertFalse(channel.isOpen());
        } finally {channel.finishAndReleaseAll();}
    }

    private static byte[] readChannelFrame(EmbeddedChannel channel,byte[] seed) {
        ByteBuf wire=channel.readOutbound();assertNotNull(wire);
        try {
            wire.skipBytes(4);byte[] plain=new byte[wire.readableBytes()];wire.readBytes(plain);
            MapleCrypto.encInit(seed[0],plain,true);MapleCrypto.getNewIv(seed);return plain;
        } finally {wire.release();}
    }
}
