package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/**
 * Dimensional Missions against GMS v272 (gms-1112-v272-friend1112c): the eight missions of Quanah World Start
 * 21:56:12.741-.773, the emergency escape of Quanah World Bosses 22:05:59.127 and the Damien (Normal) boss mission
 * 22:30:50.769-.800. Record values are compared as key sets: GMS writes the keys in its own hash order.
 */
public class DimensionalMissionsTest {

    private static final int MESSAGE_RECORD = 0x01;
    private static final int MESSAGE_RECORD_EX = 0x0D;

    private final List<OutPacket> sent = new ArrayList<>();
    private final Char chr = spy(MockUtil.createChar());
    private final QuestManager qm = new QuestManager(chr);

    public DimensionalMissionsTest() {
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        doReturn(qm).when(chr).getQuestManager();
    }

    private void record(int id, String value) {
        qm.getOrCreateExRecord(id).setQrValue(value);
    }

    private static String sorted(String value) {
        TreeMap<String, String> map = new TreeMap<>();
        for (String pair : value.split(";")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                map.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
        }
        StringBuilder sb = new StringBuilder();
        map.forEach((k, v) -> sb.append(sb.length() == 0 ? "" : ";").append(k).append('=').append(v));
        return sb.toString();
    }

    private List<String> read() {
        List<String> lines = new ArrayList<>();
        for (OutPacket packet : sent) {
            ByteBuffer b = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
            int op = b.getShort() & 0xffff;
            if (op == OutHeader.INVENTORY_OPERATION.getValue()) {
                lines.add("inv " + b.remaining());
                continue;
            }
            int type = b.get();
            int id = b.getInt();
            if (type == MESSAGE_RECORD) {
                int state = b.get();
                lines.add(id + (state == 2 ? " complete" : " removed " + b.get()));
            } else if (type == MESSAGE_RECORD_EX) {
                byte[] text = new byte[b.getShort()];
                b.get(text);
                lines.add(id + " ex " + sorted(new String(text, StandardCharsets.US_ASCII)));
            }
        }
        return lines;
    }

    @Test
    public void tableIsTheMissionWindowsList() {
        assertEquals(110, DimensionalMissions.missions().size());
        assertTrue(DimensionalMissions.isMission(69197));
        assertTrue(DimensionalMissions.isMission(69306));
        assertFalse(DimensionalMissions.isMission(69675));
        assertEquals(50, DimensionalMissions.missions().stream()
                .filter(m -> m.type() == DimensionalMissions.Type.ROUND).count());
    }

    @Test
    public void firstMissionsCompleteAsGms() {
        record(DimensionalMissions.INSPECTOR, "exp=0;level=5;life=2");
        record(DimensionalMissions.DIMENSIONAL_SKILLS, "sp=1");
        for (int quest : new int[]{69197, 69237, 69238, 69239, 69240, 69241, 69242, 69243}) {
            assertTrue(DimensionalMissions.complete(chr, quest));
        }
        List<String> expected = new ArrayList<>(Arrays.asList(
                "69197 complete",
                "69197 ex state=2",
                "506362 ex maxmpp=1;sp=1",
                "506503 ex exp=0;level=5;life=2;rscore=50",
                "506503 ex exp=0;level=5;life=2;rscore=50;rscoremax=50",
                "506503 ex exp=0;level=5;life=2;rscore=50;rscoremax=50;rscoremaxr=0",
                "506697 ex r31=1",
                "inv 7", "inv 7"));
        int[] pscore = {50, 100, 200, 300, 450, 600, 750};
        for (int i = 0; i < pscore.length; i++) {
            int quest = 69237 + i;
            expected.addAll(Arrays.asList(quest + " complete", quest + " ex state=2",
                    "506362 ex maxmpp=" + (i + 2) + ";sp=1",
                    "506503 ex exp=0;level=5;life=2;pscore=" + pscore[i] + ";rscore=50;rscoremax=50;rscoremaxr=0",
                    "inv 7", "inv 7"));
        }
        assertEquals(expected, read());
        assertBytes("B500 0D 4D0E0100 0700 73746174653D32", sent.get(1));
        assertBytes("B500 0D 49BB0700 0500 7233313D31", sent.get(6));
        assertBytes("9600 00 00 00000000 00", sent.get(7));
        assertFalse("a completed mission is not completed again", DimensionalMissions.complete(chr, 69197));
    }

    @Test
    public void emergencyEscapeResetsTheRoundAsGms() {
        record(DimensionalMissions.DIMENSIONAL_SKILLS, "s1=176;sp=0;maxmpp=8;mps1=0;mps2=0;mps3=8;l1=1");
        record(DimensionalMissions.INSPECTOR, "exp=55200;level=5;rscoremaxr=0;life=0;pscore=750;rscore=50;rscoremax=50");
        record(DimensionalMissions.BATTLESIM, "dg=4");
        Quest done = new Quest(69197, QuestStatus.Completed);
        done.setQrValue("state=2");
        qm.getQuests().put(69197, done);

        DimensionalMissions.resetRound(chr);

        List<String> lines = read();
        assertEquals("506362 ex maxmpp=8;mps1=0;mps2=0;mps3=8", lines.get(0));
        assertEquals("506503 ex exp=0;level=1;life=2;pscore=750;rscore=0;rscoremax=50;rscoremaxr=0;run=1", lines.get(1));
        assertEquals("506521 ex ", lines.get(2));
        assertEquals("69197 ex ", lines.get(3));
        assertEquals("69197 removed 1", lines.get(4));
        assertEquals("69198 ex ", lines.get(5));
        assertEquals("69257 ex ", lines.get(24));
        assertEquals("69217 ex ", lines.get(34));
        assertEquals("69236 ex ", lines.get(lines.size() - 1));
        assertEquals(3 + 50 + 1, lines.size());
        assertBytes("B500 0D 99BA0700 0000", sent.get(2));
        assertBytes("B500 0D 4D0E0100 0000", sent.get(3));
        assertBytes("B500 01 4D0E0100 00 01", sent.get(4));
        assertEquals(null, qm.getQuestById(69197));
    }

    @Test
    public void bossMissionAddsToThePermanentScore() {
        record(DimensionalMissions.DIMENSIONAL_SKILLS, "maxmpp=8;mps1=0;mps2=0;mps3=8");
        record(DimensionalMissions.INSPECTOR, "exp=1769;level=2;rscoremaxr=0;life=2;run=1;pscore=750;rscore=0;rscoremax=50");
        assertTrue(DimensionalMissions.complete(chr, 69268));
        assertEquals(Arrays.asList(
                "69268 complete",
                "69268 ex state=2",
                "506362 ex maxmpp=9;mps1=0;mps2=0;mps3=8",
                "506503 ex exp=1769;level=2;life=2;pscore=800;rscore=0;rscoremax=50;rscoremaxr=0;run=1",
                "inv 7", "inv 7"), read());
    }

    @Test
    public void aRoundMissionGivesItsModulePointOnceAndKeepsTheBestRound() {
        record(DimensionalMissions.INSPECTOR, "level=5;life=2");
        DimensionalMissions.complete(chr, 69197);
        DimensionalMissions.resetRound(chr);
        sent.clear();
        DimensionalMissions.complete(chr, 69197);
        assertEquals(Arrays.asList(
                "69197 complete",
                "69197 ex state=2",
                "506503 ex exp=0;level=1;life=2;rscore=50;rscoremax=50;rscoremaxr=0;run=1",
                "506697 ex r31=1",
                "inv 7", "inv 7"), read());
        assertEquals("1", qm.getQuestById(DimensionalMissions.DIMENSIONAL_SKILLS).getProperty("maxmpp"));
    }

    /** Quanah World Bosses 21:50:32.057: the first Proving Fields kills (9602786, quanahExp 72) add level 1. */
    @Test
    public void huntingKillsAddInspectorExp() {
        record(DimensionalMissions.INSPECTOR, "life=2");
        DimensionalMissions.addHuntExp(chr, qm, 72);
        DimensionalMissions.addHuntExp(chr, qm, 72);
        assertEquals(Arrays.asList("506503 ex exp=72;level=1;life=2", "506503 ex exp=144;level=1;life=2"), read());
    }

    /** 22:22:07.902: the kill past the level's EXP raises the Inspector in that kill's own message, the rest kept. */
    @Test
    public void theKillPastTheLevelsExpLevelsUp() {
        record(DimensionalMissions.INSPECTOR, "exp=92664;level=1;rscoremaxr=0;life=2;run=1;pscore=750;rscore=0;rscoremax=50");
        DimensionalMissions.addHuntExp(chr, qm, 72);
        assertEquals(Arrays.asList(
                "506503 ex exp=41;level=2;life=2;pscore=750;rscore=0;rscoremax=50;rscoremaxr=0;run=1"), read());
    }

    /** gms-1117-v272-quanah-lethe 17:46:00.063 (a kill) and 18:03:19.233 (a Battlesim clear of 27600): levels 2 and 3. */
    @Test
    public void levelsTwoAndThreeTakeTheirLoggedExp() {
        record(DimensionalMissions.INSPECTOR, "exp=95441;level=2;rscoremaxr=0;life=2;run=1;pscore=850;rscore=0;rscoremax=50");
        DimensionalMissions.addHuntExp(chr, qm, 72);
        record(DimensionalMissions.INSPECTOR, "exp=74609;level=3;rscoremaxr=0;life=2;run=1;pscore=850;rscore=0;rscoremax=50");
        DimensionalMissions.addHuntExp(chr, qm, 27600);
        assertEquals(Arrays.asList(
                "506503 ex exp=37;level=3;life=2;pscore=850;rscore=0;rscoremax=50;rscoremaxr=0;run=1",
                "506503 ex exp=3869;level=4;life=2;pscore=850;rscore=0;rscoremax=50;rscoremaxr=0;run=1"), read());
    }

    @Test
    public void aLevelWithNoKnownExpKeepsAddingUp() {
        record(DimensionalMissions.INSPECTOR, "exp=55200;level=5;life=2");
        DimensionalMissions.addHuntExp(chr, qm, 72);
        assertEquals(Arrays.asList("506503 ex exp=55272;level=5;life=2"), read());
    }
}
