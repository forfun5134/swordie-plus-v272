package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * Damage skin coupons whose Item.wz spec/script is another coupon's script (the pairs share it): each gives the skin
 * of the coupon used, not the one the script is named after.
 */
public class SharedSkinCouponScriptsTest {

    /** used coupon -> its Item.wz script */
    private static final Map<Integer, String> SCRIPT_OF = Map.ofEntries(
            Map.entry(2432637, "consume_2432637"), Map.entry(2432658, "consume_2432637"),
            Map.entry(2432638, "consume_2432638"), Map.entry(2432659, "consume_2432638"),
            Map.entry(2432639, "consume_2432639"), Map.entry(2432660, "consume_2432639"),
            Map.entry(2432640, "consume_2432640"), Map.entry(2432661, "consume_2432640"),
            Map.entry(2432748, "consume_2432748"), Map.entry(2434533, "consume_2432748"),
            Map.entry(2432749, "consume_2432749"), Map.entry(2434534, "consume_2432749"));

    private static int skinGiven(int coupon, String script) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Recorder:\n"
                    + "    def __init__(self):\n"
                    + "        self.given = 0\n"
                    + "    def __getattr__(self, name):\n"
                    + "        def call(*args):\n"
                    + "            return 0 if name.startswith('get') else name.startswith('sendAsk')\n"
                    + "        return call\n"
                    + "    def hasDamageSkin(self, item): return False\n"
                    + "    def addDamageSkin(self, item):\n"
                    + "        self.given = item\n"
                    + "        return True\n"
                    + "sm = Recorder()\n");
            py.set("parentID", coupon);
            py.execfile("scripts/item/" + script + ".py");
            return py.eval("sm.given").asInt();
        }
    }

    @Test
    public void eachCouponGivesItsOwnSkin() {
        for (var e : SCRIPT_OF.entrySet()) {
            assertEquals(e.getKey() + " through " + e.getValue(), (int) e.getKey(), skinGiven(e.getKey(), e.getValue()));
        }
    }
}
