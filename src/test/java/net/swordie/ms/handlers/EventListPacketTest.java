package net.swordie.ms.handlers;

import net.swordie.ms.client.character.challenger.ChallengerSeason;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.EventListPacket;
import net.swordie.ms.loaders.EventListData.EventListDataRecord;
import net.swordie.ms.world.eventlist.EventList;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.*;

/**
 * NEW_EVENT_LIST as GMS v272 sent it (gms-1111-v272-1111-night 2356 Channel 1 00:07:32.862, 93,070 bytes after the
 * opcode; the same bytes in all ten v272 logs from 11-11 22:31 to 11-12 21:40): resources/data/event-list-*-272.tsv
 * must give it back byte for byte, then the server's own events follow GMS's groups; the Heroic Gift Box is
 * GMS's own entry (2/36, quest 501044, Heroic worlds 45, 46 and 70).
 */
public class EventListPacketTest {

    private static final short NEW_EVENT_LIST = 383;
    private static final int GMS_GROUPS = 21;

    private static byte[] gms() throws Exception {
        var file = Paths.get(EventListPacketTest.class.getResource("/eventlist/new-event-list-272.hex").toURI());
        return HexFormat.of().parseHex(Files.readString(file, StandardCharsets.US_ASCII).trim());
    }

    private static byte[] body(OutPacket packet) {
        byte[] data = packet.getData();
        assertEquals(NEW_EVENT_LIST, ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getShort());
        return Arrays.copyOfRange(data, 2, data.length);
    }

    private static byte[] resetBytes() {
        var out = new OutPacket();
        EventList.reset().encode(out);
        return out.getData();
    }

    /** An entry's start, end and shown-from strings as the packet carries them. */
    private static String dates(String start, String end) {
        String length = new String(new byte[]{(byte) start.length(), 0}, StandardCharsets.ISO_8859_1);
        return length + start + length + end + length + start;
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) {
            n++;
        }
        return n;
    }

    @Test
    public void theListIsGmsV272sByteForByte() throws Exception {
        assertEquals(HexFormat.of().formatHex(gms()),
                HexFormat.of().formatHex(body(EventListPacket.list(null, List.of()))));
    }

    @Test
    public void theChallengerSeasonDatesTheChallengerWorldEntries() throws Exception {
        var gmsSeason = new ChallengerSeason(4, LocalDateTime.of(2026, 11, 11, 14, 0),
                LocalDateTime.of(2027, 2, 9, 23, 59), LocalDateTime.of(2026, 11, 11, 0, 0),
                LocalDateTime.of(2027, 2, 9, 23, 59), 5, 48);
        assertArrayEquals(gms(), body(EventListPacket.list(gmsSeason, List.of())));

        var next = new ChallengerSeason(5, LocalDateTime.of(2027, 3, 1, 14, 0), LocalDateTime.of(2027, 6, 1, 23, 59),
                gmsSeason.leapStart(), gmsSeason.leapEnd(), 5, 48);
        String moved = new String(body(EventListPacket.list(next, List.of())), StandardCharsets.ISO_8859_1);
        String original = new String(gms(), StandardCharsets.ISO_8859_1);
        String gmsDates = dates("202611111400", "202702092359");
        assertEquals(original.length(), moved.length());
        assertEquals(count(original, gmsDates) - 5, count(moved, gmsDates));
        assertEquals(5, count(moved, dates("202703011400", "202706012359")));
    }

    @Test
    public void everyEntryHasItsGroupAndAClickRouteWhereGmsShowedOne() {
        int entries = 0;
        for (var group : EventList.groups()) {
            entries += EventList.entries(group.category()).size();
        }
        assertEquals(GMS_GROUPS, EventList.groups().size());
        assertEquals(121, entries);
        var burning = EventList.find(2, 8);
        assertEquals("Hyper Burning MAX", burning.title());
        assertEquals(140145, burning.ui());
        assertEquals(EventList.ClickKind.BURNING, burning.click().kind());
        assertEquals(new EventList.Click(EventList.ClickKind.SCRIPT, 0), EventList.find(1, 1064).click());
        assertEquals(new EventList.Click(EventList.ClickKind.NPC, 9063173), EventList.find(2, 2).click());
        // the Challenger World entry: GMS v272 answers a click with only the window
        // (2026-11-18 1857 Channel 1 18:57:17.591 click, 18:57:18.257 OPEN_UI 1799)
        assertEquals(new EventList.Click(EventList.ClickKind.UI, 1799), EventList.find(1, 0).click());
        assertNull(EventList.find(2, 99));
        assertEquals(new EventList.Action(EventList.ActionKind.QUEST, "501044"), EventList.find(2, 36).action());
    }

    @Test
    public void serverEventsFollowGmsGroups() throws Exception {
        byte[] gms = gms();
        byte[] reset = resetBytes();
        int groupsEnd = gms.length - reset.length;
        var event = new EventListDataRecord(7, "Example", "Details", 90000, 235959, 20260101, 20261231,
                List.of(2434258, 2000019));
        byte[] body = body(EventListPacket.list(null, List.of(event)));
        var b = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(GMS_GROUPS + 1, b.getInt());
        assertArrayEquals(Arrays.copyOfRange(gms, 4, groupsEnd), Arrays.copyOfRange(body, 4, groupsEnd));
        assertArrayEquals(reset, Arrays.copyOfRange(body, body.length - reset.length, body.length));
        b.position(groupsEnd);
        for (int i = 0; i < 3; i++) assertEquals("", string(b));
        assertEquals(0, b.get()); assertEquals(7, b.getInt()); assertEquals(0, b.getInt()); assertEquals(1, b.getInt());
        assertEquals("Example", string(b)); assertEquals("Details", string(b));
        assertEquals("", string(b)); assertEquals("", string(b));
        assertEquals("202601010900", string(b)); assertEquals("202612312359", string(b));
        assertEquals("202601010900", string(b));
    }

    private static String string(ByteBuffer b) {
        byte[] value = new byte[Short.toUnsignedInt(b.getShort())];
        b.get(value);
        return new String(value, StandardCharsets.ISO_8859_1);
    }
}
