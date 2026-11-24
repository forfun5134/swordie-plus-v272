package net.swordie.ms.connection.packet;

import net.swordie.ms.eventlist.RewardDisplay.DisplayList;
import net.swordie.ms.eventlist.RewardDisplay.Entry;
import net.swordie.ms.eventlist.RewardDisplay.EntryKind;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertTrue;

/** The display packet (Out 3046): format 1, revision, count, then path, kind byte and a long or a string. */
public class RewardDisplayPacketGoldenTest {
    private static final String GOLDEN_ONE_NUMBER_ONE_TEXT =
            "E60B" + "01000000" + "04030201" + "0200"
                    + "0200" + "6162" + "00" + "2A00000000000000"
                    + "0100" + "63" + "01" + "0200" + "7879";
    private static final String GOLDEN_EMPTY = "E60B" + "01000000" + "78563412" + "0000";

    @Test
    public void numberAndTextEntries() {
        DisplayList list = new DisplayList(0x01020304, List.of(
                new Entry("ab", EntryKind.NUMBER, 42, ""),
                new Entry("c", EntryKind.TEXT, 0, "xy")));
        assertBytes(GOLDEN_ONE_NUMBER_ONE_TEXT, RewardDisplayPacket.of(list));
    }

    @Test
    public void emptyListEncodesCountZero() {
        assertBytes(GOLDEN_EMPTY, RewardDisplayPacket.of(new DisplayList(0x12345678, List.of())));
    }

    @Test
    public void packetIsOnTheCashAllowList() throws Exception {
        List<String> lines = Files.readAllLines(Path.of("resources/server.defaults.properties"));
        String allow = lines.stream().filter(l -> l.startsWith("test.fieldAllowCash=")).findFirst().orElseThrow();
        List<String> names = List.of(allow.substring(allow.indexOf('=') + 1).trim().split(","));
        assertTrue("REWARD_DISPLAY is dropped by the packet filter", names.contains("REWARD_DISPLAY"));
    }
}
