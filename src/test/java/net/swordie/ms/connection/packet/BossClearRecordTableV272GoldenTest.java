package net.swordie.ms.connection.packet;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The boss window's record table as GMS v272 sends it: the same 16-byte entries as 271.5 (341 of them on GMS). */
public class BossClearRecordTableV272GoldenTest {

    @Test
    public void firstEntriesMatchGms() {
        Map<Integer, Integer> records = new LinkedHashMap<>();
        records.put(8500002, 3655);
        records.put(8500012, 3656);
        assertBytes("4D02 02000000 22B38100 470E0000 00000000 00000000 2CB38100 480E0000 00000000 00000000",
                UserLocal.bossClearRecordTable(records));
    }
}
