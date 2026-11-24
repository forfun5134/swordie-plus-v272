package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The Out 383 list of a character whose world runs Hyper Burning MAX: v272's list with only the Hyper Burning MAX
 * rows' dates and period changed (category 2's entries 1 and 8 both belong to the track).
 */
public class EventListRunGoldenTest {

    // the run's dates as the client reads them: wall time in the reset zone (UTC-8 here), while the period text stays UTC
    private static final String CLIENT_START = "202611110600";
    private static final String CLIENT_END = "202701151559";

    @After
    public void restoreClock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static String lp(String s) {
        return new String(new byte[]{(byte) s.length(), 0}, StandardCharsets.ISO_8859_1) + s;
    }

    private static String script() {
        return new String(new byte[]{2, 0, 0, 0}, StandardCharsets.ISO_8859_1) + lp("q101423s");
    }

    private static String gms() throws Exception {
        var file = Paths.get(EventListRunGoldenTest.class.getResource("/eventlist/new-event-list-272.hex").toURI());
        return new String(HexFormat.of().parseHex(Files.readString(file, StandardCharsets.US_ASCII).trim()),
                StandardCharsets.ISO_8859_1);
    }

    private static String replace(String s, String from, String to) {
        int at = s.indexOf(from);
        assertTrue("the entry is in the list", at >= 0);
        assertEquals("one such entry", -1, s.indexOf(from, at + 1));
        return s.substring(0, at) + to + s.substring(at + from.length());
    }

    private static String dates(String period, String start, String end) {
        return lp(period) + lp(start) + lp(end) + lp(start) + script();
    }

    @Test
    public void listWithRunRow() throws Exception {
        ResetClock.useForTest(ZoneOffset.ofHours(-8), Clock.systemUTC());
        Instant start = Instant.parse("2026-11-11T14:00:00Z");
        Instant end = Instant.parse("2027-01-15T23:59:00Z");
        var draft = new RunDraft("Test", Set.of(1), Set.of(Track.HYPER_MAX), start, end, end.plusSeconds(86400),
                end.plusSeconds(86400), "p");
        var run = new BurningEventRun(1, draft, null, null, RunPhase.SCHEDULED, 1, "t", start);
        RunEntries.Runs runs = new RunEntries.Runs() {
            @Override
            public Optional<BurningEventRun> holding(int w, Track t, Instant at) {
                return t == Track.HYPER_MAX ? Optional.of(run) : Optional.empty();
            }

            @Override
            public boolean eightStages(BurningEventRun r) {
                return false;
            }
        };
        Char chr = mock(Char.class);
        Account account = mock(Account.class);
        when(chr.getAccount()).thenReturn(account);
        when(account.getWorldId()).thenReturn(1);
        Instant now = Instant.parse("2026-11-21T12:00:00Z");
        String body;
        try (var winter = mockStatic(WinterCountdown.class)) {
            winter.when(() -> WinterCountdown.listEntry(chr)).thenReturn(EventList.find(3, 7));
            byte[] data = EventListPacket.list(entry -> RunEntries.overlay(runs, chr, entry, now), null, List.of())
                    .getData();
            body = new String(Arrays.copyOfRange(data, 2, data.length), StandardCharsets.ISO_8859_1);
        }
        String runPeriod = "Until 01/15/2027 (Fri) 11:59 PM UTC";
        String expected = replace(replace(gms(),
                dates("Until 02/09/2027 (Tue) 11:59 PM UTC", "202611111400", "202702092359"),
                dates(runPeriod, CLIENT_START, CLIENT_END)),
                dates("Until 03/09/2027 (Tue) 11:59 PM UTC", "202611111400", "202703092359"),
                dates(runPeriod, CLIENT_START, CLIENT_END));
        assertEquals(HexFormat.of().formatHex(expected.getBytes(StandardCharsets.ISO_8859_1)),
                HexFormat.of().formatHex(body.getBytes(StandardCharsets.ISO_8859_1)));
    }
}
