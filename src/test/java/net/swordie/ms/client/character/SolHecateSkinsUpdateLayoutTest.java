package net.swordie.ms.client.character;

import net.swordie.ms.client.character.SolHecateSkins.Entry;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/**
 * Out 495 (272.1 0x145f6b890) as the client reads it: CharacterData (0x140829e90) with F80 alone. Besides the mask
 * only the prefix, the two access flags and the (int, Str) list are read, then the skin rows, and nothing is left over.
 */
public class SolHecateSkinsUpdateLayoutTest {

    private static final Set<String> READ = Set.of("mask", "pre", "isn_access", "nx_access", "text_equip", "f80");

    @Test
    public void theClientReadsOnlyTheSkinRows() throws IOException {
        List<Entry> rows = List.of(new Entry(9, 1), new Entry(8, 0));
        OutPacket out = WvsContext.solHecateSkinsUpdate(new Char(), rows);
        byte[] data = out.getData();
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(495, OutHeader.CHARACTER_DATA_UPDATE.getValue());
        assertEquals(OutHeader.CHARACTER_DATA_UPDATE.getValue(), buf.getShort(0));

        CharDataGrammar.Walk walk = CharDataGrammar.load().walk(Arrays.copyOfRange(data, 2, data.length));
        walk.characterData();
        walk.end();
        for (CharDataGrammar.Span s : walk.trace) {
            assertEquals(s.name, READ.contains(s.name), s.read);
        }
        assertEquals(1, walk.mask[CharacterDataDefaults.SOL_HECATE_SKINS.flag()]);
        assertEquals(1, count(walk.mask));
        assertEquals(1, walk.b[walk.span("isn_access").start]);
        assertEquals(1, walk.b[walk.span("nx_access").start]);

        int at = 2 + walk.span("f80").start;
        assertEquals(rows.size(), buf.getInt(at));
        for (int i = 0; i < rows.size(); i++) {
            int row = at + 4 + i * 20;
            assertEquals(rows.get(i).skin(), buf.getInt(row));
            assertEquals(rows.get(i).state(), buf.getInt(row + 16));
        }
    }

    private static int count(byte[] mask) {
        int n = 0;
        for (byte b : mask) {
            n += b;
        }
        return n;
    }
}
