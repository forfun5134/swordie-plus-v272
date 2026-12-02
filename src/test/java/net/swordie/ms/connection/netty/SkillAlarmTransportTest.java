package net.swordie.ms.connection.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SkillAlarms;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.GameSettingHandler;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HexFormat;
import java.util.Map;

import static org.junit.Assert.*;

/** The default production filter must admit the request AND the reply, not just the handler in isolation. */
public class SkillAlarmTransportTest {
    private boolean gateWasHold;
    @org.junit.Before public void gateOnHold(){gateWasHold=FieldGateMode.INSTANCE.isHold();FieldGateMode.INSTANCE.setHold(true);}
    @org.junit.After public void gateRestore(){FieldGateMode.INSTANCE.setHold(gateWasHold);}

    @Rule public StandInDatabase database = new StandInDatabase();

    @Test public void alarmChangesReachTheHandlerAndEncryptedWireWithTheDefaultFilterEnabled() throws Exception {
        byte[] seed = {(byte) 0xbc, 0x51, 0x42, (byte) 0xf2};
        var handler = new ChannelHandler(false);
        var channel = new EmbeddedChannel(new PacketEncoder(), handler);
        var client = new Client(channel, seed.clone(), new byte[4]);
        var chr = new Char() { @Override public String getName() { return "AlarmTransport"; } };
        chr.setQuestManager(new QuestManager(chr));
        chr.setClient(client);
        client.setChr(chr);
        client.setFieldTestGate(true);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        var qi = new QuestInfo();
        qi.setQuestID(SkillAlarms.RECORD);
        var previousInfo = QuestData.getBaseQuests().put(SkillAlarms.RECORD, qi);
        var field = ChannelHandler.class.getDeclaredField("handlers");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var handlers = (Map<InHeader, Method>) field.get(null);
        var header = InHeader.USER_SKILL_ALARM_REQUEST;
        var method = GameSettingHandler.class.getMethod("handleSkillAlarm", Char.class, InPacket.class);
        assertEquals(header, method.getAnnotation(Handler.class).op());
        var previousHandler = handlers.put(header, method);
        try {
            // Assign Dragon Flash, toggle it off, move it, then remove it. Real inbound dispatch and outbound encoder.
            String[] bodies = {
                    "00000000246351010000000001ffffffff",
                    "01000000246351010000000000ffffffff",
                    "03000000000000000000000000ffffffff246351010500000000ffffffff",
                    "0200000005000000"
            };
            for (String body : bodies) {
                handler.channelRead0(channel.pipeline().context(handler), new InPacket(hex("5204" + body)));
                ByteBuf wire = channel.readOutbound();
                assertNotNull("Alarm request/reply was blocked for body " + body, wire);
                try {
                    wire.skipBytes(4);
                    byte[] plain = new byte[wire.readableBytes()];
                    wire.readBytes(plain);
                    MapleCrypto.encInit(seed[0], plain, true);
                    MapleCrypto.getNewIv(seed);
                    assertArrayEquals(hex("5802" + body), plain);
                } finally {
                    wire.release();
                }
            }
            assertEquals(SkillAlarms.Store.empty(), SkillAlarms.load(chr));
            var unrelated = new OutPacket(OutHeader.MESSAGE);
            unrelated.encodeByte(127);
            client.write(unrelated);
            assertNull("Unverified packets must still be blocked", channel.readOutbound());
        } finally {
            if (previousHandler == null) handlers.remove(header); else handlers.put(header, previousHandler);
            if (previousInfo == null) QuestData.getBaseQuests().remove(SkillAlarms.RECORD);
            else QuestData.getBaseQuests().put(SkillAlarms.RECORD, previousInfo);
            channel.pipeline().remove(handler);
            channel.finishAndReleaseAll();
        }
    }

    private static byte[] hex(String value) { return HexFormat.of().parseHex(value); }
}
