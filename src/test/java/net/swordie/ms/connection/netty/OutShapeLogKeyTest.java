package net.swordie.ms.connection.netty;

import org.junit.Test;

import java.util.List;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/** Packets of headers with no v272 opcode share 65535 on the wire; the shape log keeps them apart by name. */
public class OutShapeLogKeyTest {

    // The key is a Kotlin data class inside a Kotlin object now: Java reaches it through the instance.
    private static OutShapeLog.Key key(int op, String name) {
        return OutShapeLog.INSTANCE.new Key(op, name);
    }

    @Test
    public void unmappedHeadersStayApartByName() {
        assertNotEquals(key(65535, "A_HEADER"), key(65535, "B_HEADER"));
        assertEquals(key(1741, null), key(1741, null));
    }

    @Test
    public void sortedByOpcodeThenName() {
        var keys = new TreeSet<>(List.of(key(65535, "B"), key(65535, "A"), key(40, null), key(65535, null)));
        assertEquals(List.of(key(40, null), key(65535, "A"), key(65535, "B"), key(65535, null)), List.copyOf(keys));
    }
}
