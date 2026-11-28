package net.swordie.ms.scripts;

import org.junit.Assert;
import org.python.util.PythonInterpreter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plays a flow of src/test/resources/flows through script_stand_in.py and fails at the first line that differs from
 * what GMS sent.
 */
final class ScriptFlow {

    private static final String FLOWS = "src/test/resources/flows/";
    private static final String STAND_IN = FLOWS + "script_stand_in.py";
    private static final int CONTEXT_LINES = 4;
    private static final String FIELD_SEPARATOR = "\t";

    private ScriptFlow() {
    }

    private static String around(List<String> lines, int at) {
        StringBuilder text = new StringBuilder();
        for (int i = Math.max(0, at - CONTEXT_LINES); i < Math.min(lines.size(), at + CONTEXT_LINES); i++) {
            text.append(i == at ? "  > " : "    ").append(lines.get(i)).append('\n');
        }
        return text.toString();
    }

    /**
     * The chain settings are the stand-in's names (player, endQuests, endMobs, anyValue, startNeeds, fieldScripts,
     * portalScripts, npcScripts); our lines of a kind in leftOut are not compared.
     */
    static void assertPlaysAsGms(String flow, List<String> sent, Map<String, Object> chain, Set<String> leftOut)
            throws IOException {
        Path file = Path.of(FLOWS + flow);
        try (var py = new PythonInterpreter()) {
            py.execfile(STAND_IN);
            py.set("sent", sent);
            chain.forEach(py::set);
            py.set("gms", file.toString());
            py.exec("Chain(StandIn(sent, player, endQuests, endMobs, anyValue), startNeeds, fieldScripts, portalScripts,"
                    + " npcScripts).play(gms)");
        }
        List<String> gms = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#") && !line.startsWith("=")).toList();
        List<String> ours = sent.stream().filter(line -> !leftOut.contains(line.split(FIELD_SEPARATOR, 2)[0])).toList();
        int same = 0;
        while (same < gms.size() && same < ours.size() && gms.get(same).equals(ours.get(same))) {
            same++;
        }
        if (same < gms.size() || same < ours.size()) {
            Assert.fail(flow + " line " + (same + 1) + " of " + gms.size() + " differs (" + (gms.size() - same)
                    + " GMS lines, " + (ours.size() - same) + " of ours left)\nGMS:\n" + around(gms, same) + "ours:\n"
                    + around(ours, same));
        }
    }
}
