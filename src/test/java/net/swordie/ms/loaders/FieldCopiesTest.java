package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** The numbered copies GMS sends of a map (resources/data/field-copies.tsv) are read as the map itself. */
public class FieldCopiesTest {

    private static final int WORLD_INSIDE_THE_HAT = 993236800;
    private static final int HENESYS = 100000000;

    @Before
    public void gameData() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "fields.dat")));
        Assume.assumeTrue("the game data is older than the map", FieldData.getFieldInfoById(WORLD_INSIDE_THE_HAT) != null);
    }

    @Test
    public void aCopyIsItsBaseMap() {
        for (int copy : new int[]{2, 6, 8}) {
            assertEquals(WORLD_INSIDE_THE_HAT, FieldData.ownOrBaseId(WORLD_INSIDE_THE_HAT + copy));
            assertEquals(WORLD_INSIDE_THE_HAT, FieldData.getFieldInfoById(WORLD_INSIDE_THE_HAT + copy).getId());
        }
    }

    @Test
    public void otherIdsStayAsTheyAre() {
        assertEquals(WORLD_INSIDE_THE_HAT, FieldData.ownOrBaseId(WORLD_INSIDE_THE_HAT));
        assertEquals(WORLD_INSIDE_THE_HAT + 10, FieldData.ownOrBaseId(WORLD_INSIDE_THE_HAT + 10));
        assertNull(FieldData.getFieldInfoById(WORLD_INSIDE_THE_HAT + 10));
        assertNotNull(FieldData.getFieldInfoById(HENESYS));
        assertEquals(HENESYS + 1, FieldData.ownOrBaseId(HENESYS + 1));
    }
}
