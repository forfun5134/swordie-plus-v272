package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import org.apache.logging.log4j.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** test.fieldGateMode: log sends an unlisted packet and warns once per opcode, hold drops it as before. */
public class FieldGateModeTest {

    private boolean before;

    @Before
    public void remember() {
        before = FieldGateMode.INSTANCE.isHold();
    }

    @After
    public void restore() {
        FieldGateMode.INSTANCE.setHold(before);
    }

    /** An Out header the gate has no entry for that still reaches the gate (not an unverified number). */
    private static OutHeader unlistedHeader() {
        for (OutHeader h : OutHeader.values()) {
            if (h.getValue() > 0 && !NettyClient.FIELD_TEST_OUT_ALLOW.contains(h.name())) {
                var channel = new EmbeddedChannel();
                var client = new Client(channel, new byte[4], new byte[4]);
                client.setFieldTestGate(true);
                FieldGateMode.INSTANCE.setHold(false);
                client.write(new OutPacket(h.getValue()));
                boolean sent = channel.readOutbound() != null;
                channel.finishAndReleaseAll();
                if (sent) {
                    return h;
                }
            }
        }
        throw new AssertionError("no unlisted Out header found");
    }

    @Test
    public void logModeSendsAnUnlistedPacketAndLogsItOnce() {
        OutHeader h = unlistedHeader();
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        FieldGateMode.INSTANCE.setHold(false);
        try (var logs = SettingsRouteFixture.Logs.of(NettyClient.class.getName())) {
            for (int i = 0; i < 3; i++) {
                OutPacket p = new OutPacket(h.getValue());
                client.write(p);
                assertSame(p, channel.readOutbound());
            }
            long lines = logs.messages(Level.WARN).stream()
                    .filter(m -> m.contains(h.name()) && m.contains("not on the allow list")).count();
            assertEquals(1, lines);
            assertFalse(logs.messages(Level.INFO).stream().anyMatch(m -> m.contains("held back")));
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    public void holdModeHoldsAnUnlistedPacket() {
        OutHeader h = unlistedHeader();
        var channel = new EmbeddedChannel();
        var client = new Client(channel, new byte[4], new byte[4]);
        client.setFieldTestGate(true);
        FieldGateMode.INSTANCE.setHold(true);
        try {
            client.write(new OutPacket(h.getValue()));
            assertNull(channel.readOutbound());
            assertTrue(client.fieldTestHeldSummary().contains(h.name()));
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    public void aListedPacketPassesInBothModes() {
        for (boolean hold : new boolean[] {false, true}) {
            var channel = new EmbeddedChannel();
            var client = new Client(channel, new byte[4], new byte[4]);
            client.setFieldTestGate(true);
            FieldGateMode.INSTANCE.setHold(hold);
            try {
                OutPacket p = new OutPacket(OutHeader.RUNE_STONE_USE_END);
                client.write(p);
                assertNotNull(channel.readOutbound());
            } finally {
                channel.finishAndReleaseAll();
            }
        }
    }

    @Test
    public void theSystemPropertyAndVariableWinOverTheFileValue() {
        assertFalse(FieldGateMode.INSTANCE.resolveHold(null, null, "log"));
        assertTrue(FieldGateMode.INSTANCE.resolveHold(null, null, "hold"));
        assertTrue(FieldGateMode.INSTANCE.resolveHold("hold", null, "log"));
        assertFalse(FieldGateMode.INSTANCE.resolveHold("log", null, "hold"));
        assertTrue(FieldGateMode.INSTANCE.resolveHold(null, "HOLD", "log"));
        assertTrue(FieldGateMode.INSTANCE.resolveHold("hold", "log", "log"));
        assertTrue(FieldGateMode.INSTANCE.resolveHold(" ", "", "hold"));
        assertFalse(FieldGateMode.INSTANCE.resolveHold(null, null, null));
    }

    @Test
    public void theDefaultsFileIsOnLog() throws Exception {
        var props = new Properties();
        try (var in = Files.newInputStream(Path.of("resources", "server.defaults.properties"))) {
            props.load(in);
        }
        assertEquals("log", props.getProperty("test.fieldGateMode"));
    }
}
