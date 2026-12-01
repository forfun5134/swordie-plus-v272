package net.swordie.ms.connection.packet;

import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Shine Pass config packet (Out 2886: 0x1405e9a50 -> 0x1405e9940) and init request opcode (In 1332: 0x534).
 */
public class ShinePassPacketGoldenTest {
    private static final int EXPECTED_OUT_OP = 2886;
    private static final int EXPECTED_IN_OP = 1332;
    private static final int DAILY_CAP_SEC = 18_000;
    private static final List<Long> THRESHOLDS_SEC = List.of(90_000L, 180_000L, 270_000L, 360_000L);
    private static final int BONUS_EXP_PCT = 50;
    private static final int BONUS_DROP_PCT = 10;
    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant END = Instant.parse("2027-01-01T00:00:00Z");

    private static final String GOLDEN_INACTIVE = "460B" + "03000000" + "00000000";
    private static final String GOLDEN_ACTIVE =
            "460B"
                    + "03000000"
                    + "01000000"
                    + "008079E82681DD01"
                    + "00C0470B8399DD01"
                    + "0F000000"
                    + "09000000"
                    + "0E000000"
                    + "04000000"
                    + "DD290900"
                    + "DE290900"
                    + "DF290900"
                    + "DF290900"
                    + "50460000"
                    + "04000000"
                    + "905F010000000000"
                    + "20BF020000000000"
                    + "B01E040000000000"
                    + "407E050000000000"
                    + "32000000"
                    + "0A000000";

    @Before
    public void pinClockUtc() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
    }

    @After
    public void restoreClock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    @Test
    public void inactiveEncodesTypeThreeAndFlagZero() {
        assertBytes(GOLDEN_INACTIVE, ShinePassPacket.inactive());
    }

    @Test
    public void activeConfigEncodesExactV272FieldsAndLengths() {
        ShinePassPacket.Config cfg = ShinePassPacket.Config.forShinePass(
                START, END, DAILY_CAP_SEC, THRESHOLDS_SEC, BONUS_EXP_PCT, BONUS_DROP_PCT);
        assertBytes(GOLDEN_ACTIVE, ShinePassPacket.config(cfg));
    }

    @Test
    public void headersAndFieldGateAllowListsAreConfigured() throws Exception {
        assertEquals(EXPECTED_OUT_OP, OutHeader.SHINE_PASS_CONFIG.getValue());
        assertEquals(EXPECTED_IN_OP, InHeader.SHINE_PASS_INIT_REQUEST.getValue());

        List<String> lines = Files.readAllLines(Path.of("resources/server.defaults.properties"));
        List<String> allowedOut = allowTokens(lines, "test.fieldAllow");
        List<String> allowedIn = allowTokens(lines, "test.fieldInAllow");
        assertTrue("SHINE_PASS_CONFIG missing from fieldAllow* lists",
                allowedOut.contains(OutHeader.SHINE_PASS_CONFIG.name()));
        assertTrue("SHINE_PASS_INIT_REQUEST missing from fieldInAllow* lists",
                allowedIn.contains(InHeader.SHINE_PASS_INIT_REQUEST.name()));
    }

    private static List<String> allowTokens(List<String> lines, String prefix) {
        return lines.stream()
                .filter(l -> l.startsWith(prefix))
                .flatMap(l -> Arrays.stream(l.substring(l.indexOf('=') + 1).split(",")))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
