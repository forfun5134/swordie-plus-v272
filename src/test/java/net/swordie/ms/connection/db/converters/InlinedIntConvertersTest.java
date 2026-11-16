package net.swordie.ms.connection.db.converters;

import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** The list and set columns write ints the same way, and a data cell "x,y" reads as a position. */
public class InlinedIntConvertersTest {

    @Test
    public void listsAndSetsJoinTheSame() {
        assertEquals("1,22,333", InlinedIntArrayConverter.toDbColumn(List.of(1, 22, 333)));
        assertEquals("1,22,333", InlinedIntSetConverter.toDbColumn(new LinkedHashSet<>(List.of(1, 22, 333))));
        assertEquals("", new InlinedIntArrayConverter().convertToDatabaseColumn(List.of()));
        assertEquals("", new InlinedIntSetConverter().convertToDatabaseColumn(new LinkedHashSet<>()));
        assertNull(new InlinedIntArrayConverter().convertToDatabaseColumn(null));
        assertNull(InlinedIntSetConverter.toDbColumn(null));
    }

    @Test
    public void dataCellPositions() {
        Position p = Position.parse(" -120, 35 ");
        assertEquals(-120, p.getX());
        assertEquals(35, p.getY());
        assertNull(Position.parse("  "));
    }
}
