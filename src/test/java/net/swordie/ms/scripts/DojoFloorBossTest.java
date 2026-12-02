package net.swordie.ms.scripts;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.enums.customscripts.CustomMobDeathScript;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Every Mu Lung Dojo floor's boss must run die_dojang when it dies: that script sets the floor "cleared" that
 * dojang_up needs to open the way up. dojang_Eff spawns the boss, die_dojang keeps its own copy of the table.
 */
public class DojoFloorBossTest {

    private static final int FLOORS = 100;
    private static final Pattern FLOOR_MAP = Pattern.compile("MuLungDojoF(\\d+) = (\\d+)");
    private static final Pattern FLOOR_BOSS = Pattern.compile("MuLungDojoF(\\d+) : \\[\\[(\\d+),");

    private static Map<Integer, Integer> bosses(String script) throws IOException {
        String text = Files.readString(Path.of("scripts/field", script));
        Map<Integer, Integer> byFloor = new TreeMap<>();
        Matcher m = FLOOR_BOSS.matcher(text);
        while (m.find()) {
            byFloor.put(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
        }
        return byFloor;
    }

    private static Map<Integer, Integer> maps() throws IOException {
        String text = Files.readString(Path.of("scripts/field/dojang_Eff.py"));
        Map<Integer, Integer> byFloor = new TreeMap<>();
        Matcher m = FLOOR_MAP.matcher(text);
        while (m.find()) {
            byFloor.put(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
        }
        return byFloor;
    }

    @Test
    public void spawnAndClearTablesNameTheSameBoss() throws IOException {
        Map<Integer, Integer> spawned = bosses("dojang_Eff.py");
        Assert.assertEquals(FLOORS, spawned.size());
        Assert.assertEquals(spawned, bosses("die_dojang.py"));
    }

    @Test
    public void everyFloorBossRunsTheClearScript() throws IOException {
        for (var e : bosses("dojang_Eff.py").entrySet()) {
            Assert.assertEquals("floor " + e.getKey() + " boss " + e.getValue(),
                    "die_dojang", CustomMobDeathScript.getScriptNameByTemplateId(e.getValue()));
        }
        Assert.assertEquals(new TreeSet<>(bosses("dojang_Eff.py").values()),
                new TreeSet<>(CustomMobDeathScript.Dojo.getTemplateIds()));
    }

    @Test
    public void floorBossesExistAndLeaveNothingBehind() throws IOException {
        Path mobs = Path.of(ServerConstants.WZ_DIR, "Mob.wz");
        Assume.assumeTrue("no " + mobs, Files.isDirectory(mobs));
        Map<Integer, Integer> maps = maps();
        for (var e : bosses("dojang_Eff.py").entrySet()) {
            Path mob = mobs.resolve(e.getValue() + ".img.xml");
            Assert.assertTrue("floor " + e.getKey() + ": no " + mob, Files.isRegularFile(mob));
            String xml = Files.readString(mob);
            // a revive leaves a mob in the field, and dojang_up waits for an empty field
            Assert.assertFalse("floor " + e.getKey() + " boss " + e.getValue() + " revives",
                    xml.contains("name=\"revive\""));
            Path map = Path.of(ServerConstants.WZ_DIR, "Map.wz", "Map", "Map9", maps.get(e.getKey()) + ".img.xml");
            Assert.assertTrue("floor " + e.getKey() + ": no " + map, Files.isRegularFile(map));
        }
    }
}
