package net.swordie.ms.life.drop;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;

public class LotusStampDropMigrationTest {
    @Test
    public void lotusNoLongerDropsGoldPotentialStamp() throws Exception {
        String sql = Files.readString(Path.of("sql/migration/V352_Remove_Lotus_Gold_Potential_Stamp.sql"));
        assertTrue(sql.contains("DELETE FROM mob_drops WHERE itemid = 2049517"));
        for (String mob : new String[]{"8950102", "8881153", "8881203"}) {
            assertTrue("mob " + mob, sql.contains(mob));
        }
    }
}
