package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.handlers.ClientReportHandler;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Map;

import static org.junit.Assert.*;

/** In 1016 from the stack-over-time loop is handled with the field test gate on, and like GMS it gets no reply. */
public class StackOverTimeNoticeTransportTest {

    private static final String GRAZING_CUT_NOTICE = "29a07102ffffffff"; // Challenger World 4 Events.txt 18:19:32.732
    private static final String LIGHT_CUTTER_NOTICE = "60afd717ffffffff"; // 6-ch-full.txt 12:07:56.325

    @Test
    public void opcode1016IsTheStackOverTimeNoticeAndPassesTheFieldTestGate() throws Exception {
        assertEquals(InHeader.STACK_OVER_TIME_SKILL_NOTICE, InHeader.getInHeaderByOp((short) 1016));
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("STACK_OVER_TIME_SKILL_NOTICE"));
        Method method = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        assertTrue(Arrays.asList(method.getAnnotation(Handler.class).ops()).contains(InHeader.STACK_OVER_TIME_SKILL_NOTICE));
    }

    @Test
    public void gmsNoticesAreHandledWithoutAReply() throws Exception {
        byte[] seed = {(byte) 0xbc, 0x51, 0x42, (byte) 0xf2};
        var handler = new ChannelHandler(false);
        var channel = new EmbeddedChannel(new PacketEncoder(), handler);
        var client = new Client(channel, seed.clone(), new byte[4]);
        var chr = new Char() { @Override public String getName() { return "StackNotice"; } };
        chr.setClient(client);
        client.setChr(chr);
        client.setFieldTestGate(true);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        var field = ChannelHandler.class.getDeclaredField("handlers");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var handlers = (Map<InHeader, Method>) field.get(null);
        var header = InHeader.STACK_OVER_TIME_SKILL_NOTICE;
        var method = ClientReportHandler.class.getMethod("handleIgnoredClientPacket", Client.class, InPacket.class);
        var previousHandler = handlers.put(header, method);
        try {
            for (String body : new String[]{GRAZING_CUT_NOTICE, LIGHT_CUTTER_NOTICE}) {
                handler.channelRead0(channel.pipeline().context(handler), new InPacket(hex("f803" + body)));
                assertNull("GMS sends nothing back for " + body, channel.readOutbound());
            }
            assertEquals("{}", client.fieldTestUnhandledSummary());
        } finally {
            if (previousHandler == null) handlers.remove(header); else handlers.put(header, previousHandler);
            channel.pipeline().remove(handler);
            channel.finishAndReleaseAll();
        }
    }

    private static byte[] hex(String value) { return HexFormat.of().parseHex(value); }
}
