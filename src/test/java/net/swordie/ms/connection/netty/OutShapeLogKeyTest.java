package net.swordie.ms.connection.netty;

import org.junit.Test;

import java.util.List;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/** Packets of headers with no v272 opcode share 65535 on the wire; the shape log keeps them apart by name. */
public class OutShapeLogKeyTest {

    @Test
    public void unmappedHeadersStayApartByName() {
        assertNotEquals(new OutShapeLog.Key(65535, "A_HEADER"), new OutShapeLog.Key(65535, "B_HEADER"));
        assertEquals(new OutShapeLog.Key(1741, null), new OutShapeLog.Key(1741, null));
    }

    @Test
    public void sortedByOpcodeThenName() {
        var keys = new TreeSet<>(List.of(new OutShapeLog.Key(65535, "B"), new OutShapeLog.Key(65535, "A"),
                new OutShapeLog.Key(40, null), new OutShapeLog.Key(65535, null)));
        assertEquals(List.of(new OutShapeLog.Key(40, null), new OutShapeLog.Key(65535, "A"),
                new OutShapeLog.Key(65535, "B"), new OutShapeLog.Key(65535, null)), List.copyOf(keys));
    }
}
