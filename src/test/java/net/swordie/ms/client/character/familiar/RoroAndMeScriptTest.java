package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.Map;

import static org.junit.Assert.*;

/** Roro and Me (64997) unlocks Roro's Function Report (64999), which shows the Summon Familiars skill. */
public class RoroAndMeScriptTest {
    private static final int RORO_AND_ME = 64997;

    @Rule public StandInDatabase db = new StandInDatabase();

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private PythonInterpreter start(boolean officialLike) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),
                Map.of(ServerFeatures.Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE, officialLike));
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        var py = new PythonInterpreter();
        py.exec("class Recorder:\n"
                + "    def __init__(self):\n"
                + "        self.calls = []\n"
                + "        self.completed = 0\n"
                + "    def __getattr__(self, name):\n"
                + "        def call(*args):\n"
                + "            self.calls.append(name)\n"
                + "            return False\n"
                + "        return call\n"
                + "    def completeQuestNoRewards(self, quest): self.completed = quest\n"
                + "sm = Recorder()\n");
        py.set("chr", chr);
        py.set("parentID", RORO_AND_ME);
        py.execfile("scripts/quest/q64997s.py");
        return py;
    }

    @Test public void defaultProfileFinishesTheQuestAfterRorosIntroduction() {
        try (var py = start(false)) {
            assertEquals("the quest has no hand-in NPC, so its start script must finish it", RORO_AND_ME,
                    py.eval("sm.completed").asInt());
            assertTrue(py.eval("'sendSay' in sm.calls").__nonzero__());
        }
    }

    @Test public void heroicProfileLeavesCompletionToFamiliarProgression() {
        try (var py = start(true)) {
            assertEquals(0, py.eval("sm.completed").asInt());
            assertTrue(py.eval("'sendAskAccept' in sm.calls").__nonzero__());
        }
    }
}
