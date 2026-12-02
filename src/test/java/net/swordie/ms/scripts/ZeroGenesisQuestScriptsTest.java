package net.swordie.ms.scripts;

import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A Zero has no sealed weapon: the Genesis Weapon quests 35652 and 35667 clear on the Lapis/Lazuli pair from the growth window. */
public class ZeroGenesisQuestScriptsTest {

    private static final String STAND_IN = "src/test/resources/flows/script_stand_in.py";
    private static final int ZERO_JOB = 10112;
    private static final int WARRIOR_JOB = 100;
    private static final String RUN = String.join("\n",
            "class Slot(object):",
            "    def __init__(self, worn):",
            "        self.worn = worn",
            "    def getItemByItemID(self, item):",
            "        return item if item in self.worn else None",
            "class Player(object):",
            "    def __init__(self, job, worn):",
            "        self.job = job",
            "        self.slot = Slot(worn)",
            "    def getJob(self):",
            "        return self.job",
            "    def getEquippedInventory(self):",
            "        return self.slot",
            "    def getEquipInventory(self):",
            "        return Slot([])",
            "class Run(StandIn):",
            "    def questStartDialogue(self, quest):",
            "        self.quests[quest] = STARTED",
            "        return True",
            "def run(out, name, job, worn, started):",
            "    player = Player(job, worn)",
            "    sm = Run(out, player, {}, {}, set())",
            "    for q in started:",
            "        sm.quests[q] = STARTED",
            "    try:",
            "        execfile('scripts/quest/%s.py' % name, {'sm': sm, 'chr': player, 'parentID': int(name[1:-1])})",
            "    except StopScript:",
            "        pass",
            "    sm.line('state', sm.quests.get(int(name[1:-1])))");

    private static List<String> run(String script, int job, String worn, int... started) {
        List<String> sent = new ArrayList<>();
        List<Integer> open = new ArrayList<>();
        for (int q : started) {
            open.add(q);
        }
        try (var py = new PythonInterpreter()) {
            py.execfile(STAND_IN);
            py.exec(RUN);
            py.set("out", sent);
            py.set("name", script);
            py.set("job", job);
            py.set("worn", py.eval(worn));
            py.set("started", open);
            py.exec("run(out, name, job, worn, started)");
        }
        return sent;
    }

    @Test
    public void zeroWithGenesisPairClearsStageTwo() {
        List<String> sent = run("q35667s", ZERO_JOB, "[1572010, 1562010]", 35667);
        assertTrue(sent.toString(), sent.toString().contains("quest\t35667\tcomplete"));
    }

    @Test
    public void zeroWithoutGenesisPairIsToldToGrowIt() {
        List<String> sent = run("q35667s", ZERO_JOB, "[1572009, 1562009]", 35667);
        assertTrue(sent.toString(), sent.stream().noneMatch(s -> s.contains("complete")));
        assertTrue(sent.toString(), sent.stream().anyMatch(s -> s.contains("growth window")));
    }

    @Test
    public void zeroStartsWhatTheBlackMageLeftWithoutAWeapon() {
        List<String> sent = run("q35652s", ZERO_JOB, "[]");
        assertEquals("1", String.valueOf(sent.stream().filter(s -> s.equals("state\t1")).count()));
    }

    @Test
    public void otherClassesStillNeedTheSealedWeapon() {
        List<String> sent = run("q35667s", WARRIOR_JOB, "[]", 35667);
        assertTrue(sent.toString(), sent.stream().anyMatch(s -> s.contains("Sealed Genesis Weapon")));
    }
}
