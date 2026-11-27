package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.core.PyList;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Tyrant's Castle floors 993167640/650/660 during [Heliseum] Counterattack (38856) as on GMS: each floor's twenty
 * Specters at their spots in spawn order, the kill count after each, then the clear effect and sound.
 */
public class TyrantCastleFloorsScriptTest {

    private static final int[] FLOORS = {993167640, 993167650, 993167660};
    /** Per floor: the Specter, then every spot (x,y) in the order GMS spawns them. */
    private static final String[] GMS_SPAWNS = {
            "2400127 -4459,153 -4359,153 -4259,153 -4159,153 -4059,153 -3959,153 -3859,153 -3759,153 -3659,153 -3559,153 -3459,153 -3359,153 -3259,153 -3159,153 -3059,153 -2959,153 -3786,-238 -3686,-238 -3586,-238 -3486,-238",
            "2400128 -4951,153 -4851,153 -4751,153 -4651,153 -4551,153 -4451,153 -4351,153 -4251,153 -4151,153 -4051,153 -3951,153 -3851,153 -3751,153 -3651,153 -4428,-416 -4226,-214 -5023,-214 -4923,-214 -4823,-214 -4723,-214",
            "2400129 -5501,152 -5401,152 -5301,152 -5201,152 -5101,152 -5001,152 -4901,152 -4801,152 -4701,152 -4601,152 -4501,152 -4401,152 -4301,152 -4201,152 -4101,152 -5450,152 -5150,152 -4750,152 -4550,152 -4350,152"
    };
    private static final String STAND_IN = String.join("\n",
            "class FloorStandIn(object):",
            "    def __init__(self, out):",
            "        self.out = out",
            "    def spawnMob(self, mob, x, y, respawns):",
            "        self.out.append('spawn %d %d,%d' % (mob, x, y))",
            "    def waitForMobDeath(self, *mobs):",
            "        return None",
            "    def chatScript(self, text):",
            "        self.out.append('progress ' + text)",
            "    def showFieldEffect(self, path, delay):",
            "        self.out.append('effect %s %d' % (path, delay))",
            "    def playSound(self, path, volume):",
            "        self.out.append('sound %s %d' % (path, volume))",
            "");

    private static List<String> run(int floor) {
        List<String> out = new ArrayList<>();
        try (var py = new PythonInterpreter()) {
            py.exec(STAND_IN);
            py.set("out", new PyList());
            py.exec("sm = FloorStandIn(out)");
            py.execfile("scripts/field/_tyrant_castle_floor.py");
            py.exec("runCounterattackFloor(" + floor + ")");
            for (Object line : (PyList) py.get("out")) {
                out.add(line.toString());
            }
        }
        return out;
    }

    private static List<String> gms(int index) {
        String[] parts = GMS_SPAWNS[index].split(" ");
        List<String> lines = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            lines.add("spawn " + parts[0] + " " + parts[i]);
        }
        int total = parts.length - 1;
        for (int killed = 1; killed <= total; killed++) {
            lines.add("progress Enemies Defeated: " + killed + "/" + total);
        }
        lines.add("effect monsterPark/clear 0");
        lines.add("sound Party1/Cleard 0");
        return lines;
    }

    @Test
    public void everyFloorSpawnsItsTwentySpectersCountsAndClearsAsGms() {
        for (int i = 0; i < FLOORS.length; i++) {
            assertEquals("floor " + FLOORS[i], gms(i), run(FLOORS[i]));
            assertEquals(20, gms(i).stream().filter(line -> line.startsWith("spawn")).count());
        }
    }
}
