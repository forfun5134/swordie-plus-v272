package net.swordie.ms.connection.netty;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.LoginHandler;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.Test;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class SendTrailTest {

    private static final int USER_ID = 910002;
    private static final String ELOG = "ELog|10|VERSION|27203|FID|450001010|State|3|NAME|Tester|0|1394|AccountId|910002|";

    @Test
    public void onlyTheLastFortyComeBackInOrder() {
        SendTrail trail = new SendTrail();
        int last = OutHeader.SET_FIELD.getValue();
        for (int i = 0; i < SendTrail.CAPACITY + 5; i++) {
            trail.record(i == SendTrail.CAPACITY + 4 ? last : 100 + i, 10 + i, 5000 + i, 1000L + i);
        }
        String[] parts = trail.drain(2000L).substring(1).split("\n");
        assertEquals(SendTrail.CAPACITY, parts.length);
        assertEquals(line(1005L, 995, 105, 15, 5005), parts[0]);
        int newest = SendTrail.CAPACITY + 4;
        assertEquals(line(1000L + newest, 1000 - newest, last, 10 + newest, 5000 + newest), parts[SendTrail.CAPACITY - 1]);
        assertEquals("", trail.drain(2000L));
    }

    @Test
    public void exceptionLogPrintsTheTrailOnce() {
        User user = new User("sendtrail");
        user.setId(USER_ID);
        Client old = connect(user);
        old.write(withBody(OutHeader.WEATHER_EFFECT_NOTICE, 7));
        old.write(withBody(OutHeader.ADD_POPUP_SAY, 3));
        Client next = connect(user);
        next.write(withBody(OutHeader.CHECK_PASSWORD_RESULT, 1));

        List<String> errors = collectErrors(() -> {
            LoginHandler.handleExceptionLog(next, elog());
            LoginHandler.handleExceptionLog(next, elog());
        });

        assertEquals(errors.toString(), 2, errors.size());
        String block = errors.get(0);
        assertTrue(block, block.contains(ELOG));
        assertTrue(block, block.contains("last sent to login " + USER_ID + ", oldest first:"));
        String[] lines = block.substring(block.indexOf("oldest first:")).split("\n");
        assertEquals(block, 6, lines.length);
        assertTrue(lines[1], lines[1].endsWith("-- new connection --"));
        assertTrue(lines[2], lines[2].contains(" WEATHER_EFFECT_NOTICE ") && lines[2].endsWith(" len 9 field 0"));
        assertTrue(lines[3], lines[3].contains(" ADD_POPUP_SAY ") && lines[3].endsWith(" len 5 field 0"));
        assertTrue(lines[4], lines[4].endsWith("-- new connection --"));
        assertTrue(lines[5], lines[5].contains(" CHECK_PASSWORD_RESULT "));
        assertTrue(errors.get(1), errors.get(1).endsWith("oldest first:"));
    }

    @Test
    public void aTrailIdleForHalfAnHourIsDropped() {
        SendTrails trails = new SendTrails();
        long t0 = 1_000_000_000L;
        SendTrail idle = trails.get(1, t0);
        idle.record(OutHeader.SET_FIELD.getValue(), 20, 100000000, t0);
        SendTrail busy = trails.get(2, t0);
        busy.record(OutHeader.SET_FIELD.getValue(), 20, 100000000, t0 + SendTrails.KEEP_MILLIS - 1);

        assertSame(idle, trails.get(1, t0 + 1));
        trails.get(2, t0 + SendTrails.KEEP_MILLIS);

        assertTrue(idle.isDropped());
        assertFalse(busy.isDropped());
        assertEquals(1, trails.size());
        assertNotSame(idle, trails.get(1, t0 + SendTrails.KEEP_MILLIS));
    }

    @Test
    public void recordingIsCheapAndAllocatesNothing() {
        var threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        SendTrail trail = new SendTrail();
        int header = OutHeader.SET_FIELD.getValue();
        for (int i = 0; i < 200_000; i++) {
            trail.record(header, i, 100000000, i);
        }
        int n = 2_000_000;
        long id = Thread.currentThread().getId();
        long bytes = threads.getThreadAllocatedBytes(id);
        long start = System.nanoTime();
        for (int i = 0; i < n; i++) {
            trail.record(header, i, 100000000, i);
        }
        long nanos = System.nanoTime() - start;
        bytes = threads.getThreadAllocatedBytes(id) - bytes;
        System.out.printf("SendTrail.record: %.1f ns each, %d bytes allocated over %d%n", (double) nanos / n, bytes, n);
        assertTrue("allocated " + bytes, bytes < 1024);
        assertTrue("ns each " + nanos / n, nanos / n < 500);
    }

    private static String line(long at, long ago, int op, int length, int field) {
        OutHeader header = OutHeader.getOutHeaderByOp(op);
        String clock = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(at));
        return String.format("  %s (-%d ms) %s %d/0x%X len %d field %d", clock, ago, header == null ? "?" : header.name(), op, op, length, field);
    }

    private static Client connect(User user) {
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setUser(user);
        return client;
    }

    private static OutPacket withBody(OutHeader header, int bytes) {
        OutPacket out = new OutPacket(header.getValue());
        out.encodeArr(new byte[bytes]);
        return out;
    }

    private static InPacket elog() {
        byte[] text = ELOG.getBytes(StandardCharsets.US_ASCII);
        byte[] data = Arrays.copyOf(new byte[4], 4 + text.length);
        System.arraycopy(text, 0, data, 4, text.length);
        return new InPacket(data);
    }

    private static List<String> collectErrors(Runnable action) {
        List<String> errors = new ArrayList<>();
        var appender = new AbstractAppender("send-trail-test", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (event.getLevel() == Level.ERROR) {
                    errors.add(event.getMessage().getFormattedMessage());
                }
            }
        };
        appender.start();
        var root = ((LoggerContext) LogManager.getContext(false)).getConfiguration().getRootLogger();
        root.addAppender(appender, null, null);
        try {
            action.run();
        } finally {
            root.removeAppender("send-trail-test");
        }
        return errors;
    }
}
