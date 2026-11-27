package net.swordie.ms.life.drop;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;

/** The Gollux shops (Randolf 9390122, Lucia 9390123, 9010037) and the drops use Gollux Coin 4310288 and Penny 4310289. */
public class GolluxCoinMigrationTest {
    @Test
    public void shopsAndDropsMoveToTheCoinAndPenny() throws Exception {
        String sql = Files.readString(Path.of("sql/migration/V347_Gollux_Coin_Penny_Items.sql"));
        for (String shop : new String[]{"9390122", "9390123", "9010037"}) {
            assertTrue("shop " + shop, sql.contains(shop));
        }
        assertTrue(sql.contains("UPDATE shopitems SET tokenitemid = 4310288 WHERE tokenitemid = 4310097"));
        assertTrue(sql.contains("UPDATE shopitems SET tokenitemid = 4310289 WHERE tokenitemid = 4310098"));
        assertTrue(sql.contains("UPDATE mob_drops SET itemid = 4310288 WHERE itemid = 4310097"));
        assertTrue(sql.contains("UPDATE mob_drops SET itemid = 4310289 WHERE itemid = 4310098"));
        assertTrue(sql.contains("UPDATE items SET itemid = 4310288 WHERE itemid = 4310097"));
        assertTrue(sql.contains("UPDATE items SET itemid = 4310289 WHERE itemid = 4310098"));
        assertTrue(Files.readString(Path.of("scripts/npc/9390126.py")).contains("sm.dropItem(4310288,"));
        // the drop tuning scales the new ids
        String tuning = Files.readString(Path.of("src/main/java/net/swordie/ms/life/drop/DropTuning.java"));
        assertTrue(tuning.contains("GOLLUX_PENNY = 4310289") && tuning.contains("GOLLUX_COIN = 4310288"));
    }
}
