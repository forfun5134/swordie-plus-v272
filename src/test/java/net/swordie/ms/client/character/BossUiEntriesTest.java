package net.swordie.ms.client.character;

import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.loaders.DataTable;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class BossUiEntriesTest {

    @Test
    public void everyRowIsUsable() {
        Set<String> seen = new HashSet<>();
        for (var r : DataTable.read("boss-ui-entries").rows()) {
            Assert.assertTrue("duplicate row at line " + r.line(), seen.add(r.i("boss") + "/" + r.i("difficulty")));
            if (!r.str("cooldown").trim().isEmpty()) {
                BossCooldown.valueOf(r.str("cooldown").trim());
            }
            Assert.assertTrue(r.i("field") > 0);
            Assert.assertTrue(r.i("clock") > 0);
            Assert.assertTrue(r.i("deaths", 0) >= 0);
            Assert.assertTrue(r.i("item", 0) == 0 || r.i("npc") > 0);
            Assert.assertEquals("record and record_value go together at line " + r.line(),
                    r.i("record", 0) > 0, !r.str("record_value").trim().isEmpty());
        }
        Assert.assertFalse(seen.isEmpty());
    }

    @Test
    public void instancePropertyRowsEnterAWaitingRoom() {
        Set<Integer> rooms = new HashSet<>();
        for (var w : DataTable.read("boss-waiting-rooms").rows()) {
            rooms.add(w.i("room"));
        }
        int checked = 0;
        for (var r : DataTable.read("boss-ui-entries").rows()) {
            if (!r.str("property").trim().isEmpty()) {
                checked++;
                Assert.assertTrue("line " + r.line() + " sets an instance property but is no waiting room",
                        rooms.contains(r.i("field")));
                Assert.assertTrue("line " + r.line() + " has no party size", r.i("max_party", 0) > 0);
            }
        }
        Assert.assertTrue(checked > 0);
    }

    @Test
    public void theLoaderReadsEveryRow() {
        for (var r : DataTable.read("boss-ui-entries").rows()) {
            Assert.assertTrue("row at line " + r.line() + " is dropped by the loader",
                    BossUiEntry.hasRow(r.i("boss"), r.i("difficulty")));
        }
    }
}
