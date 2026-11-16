package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The whole 5th job chain in quest order (1460 Call of the Erdas, 1461 Blessings of the Goddess, the three Arcane
 * Stones 1462-1464, 1465 Record of Power, 1466 A Greater Power) against what GMS v272 sent, line by line
 * (src/test/resources/flows). The quest, field, portal and NPC scripts run one after the other on the same quest
 * state, each map's script after the warp that leads into it, so a step that no longer hands over to the next one
 * (a record key, a quest left unstarted, a warp, a script under a name its map or NPC doesn't run) fails here. The
 * first line that differs is the first broken step.
 */
public class FifthJobChainTest {

    private static final String FLOWS = "src/test/resources/flows/";
    private static final String STAND_IN = FLOWS + "script_stand_in.py";
    private static final int OPCODE_BYTES = 2;
    private static final int CONTEXT_LINES = 4;

    private static final int CALL_OF_THE_ERDAS = 1460;
    private static final int BLESSINGS_OF_THE_GODDESS = 1461;
    private static final int STONE_OF_MAPLE_WORLD = 1462;
    private static final int STONE_OF_GRANDIS = 1463;
    private static final int STONE_OF_TYNERUM = 1464;
    private static final int RECORD_OF_POWER = 1465;
    private static final int A_GREATER_POWER = 1466;
    private static final int HAPPY_ERDA = 8641000;
    private static final int GUIDE_TIMER = 1480;
    private static final int HORIZON_PORTAL = 1540941;
    private static final int STARTED = 1;
    private static final int DONE = 2;

    /** Quest.wz Check: the quests each one needs before it starts, with the state they must be in. */
    private static final Map<Integer, Map<Integer, Integer>> START_NEEDS = Map.of(
            BLESSINGS_OF_THE_GODDESS, Map.of(CALL_OF_THE_ERDAS, DONE),
            STONE_OF_MAPLE_WORLD, Map.of(BLESSINGS_OF_THE_GODDESS, STARTED),
            STONE_OF_GRANDIS, Map.of(BLESSINGS_OF_THE_GODDESS, STARTED),
            STONE_OF_TYNERUM, Map.of(BLESSINGS_OF_THE_GODDESS, STARTED),
            RECORD_OF_POWER, Map.of(BLESSINGS_OF_THE_GODDESS, DONE),
            A_GREATER_POWER, Map.of(RECORD_OF_POWER, DONE));
    /** Quest.wz Check: what a quest needs done before it completes. */
    private static final Map<Integer, List<Integer>> END_QUESTS = Map.of(
            BLESSINGS_OF_THE_GODDESS, List.of(STONE_OF_MAPLE_WORLD, STONE_OF_GRANDIS, STONE_OF_TYNERUM));
    private static final Map<Integer, List<Integer>> END_MOBS = Map.of(A_GREATER_POWER, List.of(HAPPY_ERDA));
    /** Map.wz onUserEnter where it isn't the map's own enter script. */
    private static final Map<Integer, String> FIELD_SCRIPTS = Map.of(100000201, "henesys_first");
    /** Map.wz: the script of the portal the logged client used in each map. */
    private static final Map<Integer, String> PORTAL_SCRIPTS = Map.of(
            100000201, "pt_horizonPortal", 400000001, "pt_horizonPortal", 105300000, "pt_horizonPortal",
            270000000, "talkToPresent");
    /** Npc.wz script where it isn't the NPC's id. */
    private static final Map<Integer, String> NPC_SCRIPTS = Map.of(HORIZON_PORTAL, "npc_horizonPortal");
    private static final String UP_ARROW_GUIDE = "guide";
    private static final String FIFTH_JOB_EFFECTS = "Effect/5skill.img/";

    private final List<String> sent = new ArrayList<>();

    /** The packets a script writes itself and the log is compared on: the spotlight, the up-arrow guide, the 5th job screen. */
    private void note(OutPacket packet) {
        OutHeader header = OutHeader.getOutHeaderByOp(packet.getHeader());
        byte[] data = packet.getData();
        byte[] payload = Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
        boolean compared = header == OutHeader.FIELD_LIGHT;
        if (header == OutHeader.FIELD_EFFECT && payload.length > 2) {
            int length = Math.min((payload[1] & 0xFF) | (payload[2] & 0xFF) << 8, payload.length - 3);
            String first = new String(payload, 3, length, StandardCharsets.ISO_8859_1);
            compared = first.equals(UP_ARROW_GUIDE) || first.startsWith(FIFTH_JOB_EFFECTS);
        }
        if (compared) {
            sent.add("packet\t" + header + "\t" + HexFormat.of().formatHex(payload));
        }
    }

    private Char character() {
        Char chr = mock(Char.class);
        Job job = mock(Job.class);
        when(chr.getJobHandler()).thenReturn(job);
        doAnswer(i -> {
            sent.add("vskills");
            return null;
        }).when(job).GiveVSkills(any());
        doAnswer(i -> {
            note(i.getArgument(0));
            return null;
        }).when(chr).write(any(OutPacket.class));
        return chr;
    }

    private static String around(List<String> lines, int at) {
        StringBuilder text = new StringBuilder();
        for (int i = Math.max(0, at - CONTEXT_LINES); i < Math.min(lines.size(), at + CONTEXT_LINES); i++) {
            text.append(i == at ? "  > " : "    ").append(lines.get(i)).append('\n');
        }
        return text.toString();
    }

    private void assertPlaysAsGms(String flow) throws IOException {
        Path file = Path.of(FLOWS + flow);
        try (var py = new PythonInterpreter()) {
            py.execfile(STAND_IN);
            py.set("sent", sent);
            py.set("player", character());
            py.set("endQuests", END_QUESTS);
            py.set("endMobs", END_MOBS);
            py.set("anyValue", Set.of(GUIDE_TIMER));
            py.set("startNeeds", START_NEEDS);
            py.set("fieldScripts", FIELD_SCRIPTS);
            py.set("portalScripts", PORTAL_SCRIPTS);
            py.set("npcScripts", NPC_SCRIPTS);
            py.set("gms", file.toString());
            py.exec("Chain(StandIn(sent, player, endQuests, endMobs, anyValue), startNeeds, fieldScripts, portalScripts,"
                    + " npcScripts).play(gms)");
        }
        List<String> gms = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#") && !line.startsWith("=")).toList();
        int same = 0;
        while (same < gms.size() && same < sent.size() && gms.get(same).equals(sent.get(same))) {
            same++;
        }
        if (same < gms.size() || same < sent.size()) {
            Assert.fail(flow + " line " + (same + 1) + " of " + gms.size() + " differs (" + (gms.size() - same)
                    + " GMS lines, " + (sent.size() - same) + " of ours left)\nGMS:\n" + around(gms, same) + "ours:\n"
                    + around(sent, same));
        }
    }

    /**
     * gms-1113-v272-lethe-skip-arcane 2026-11-13 2022 Channel 1, 20:37:07-20:40:36 (the arrival in the Memory Keeper's
     * Room to the Gate of the Present) and 20:42:41-20:42:44 (the Memory Keeper's Arcane Symbol).
     */
    @Test
    public void theChainPlaysAsGmsSentItFromTheFirstQuestToTheFirstArcaneSymbol() throws IOException {
        assertPlaysAsGms("fifth-job-272.tsv");
    }

    /**
     * gms-1111-v272-1111-night 2026-11-11 2356 Channel 1, 24:16:56-24:17:55: another character's three goddesses,
     * with the Horizon Portal clicked inside each Horizon.
     */
    @Test
    public void theGoddessesPlayAsGmsSentThemWithTheHorizonPortalClicked() throws IOException {
        assertPlaysAsGms("fifth-job-272-goddesses.tsv");
    }
}
