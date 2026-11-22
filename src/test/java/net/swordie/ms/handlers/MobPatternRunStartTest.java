package net.swordie.ms.handlers;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.MobPatternHandler.RunObjects;
import net.swordie.ms.handlers.MobPatternHandler.RunTarget;
import net.swordie.ms.handlers.PatternHotfixHandler.CooldownChange;
import net.swordie.ms.handlers.PatternHotfixHandler.PatternInfo;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobPatternDriver;
import net.swordie.ms.life.mob.MobPatternDriver.SelectorState;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

public class MobPatternRunStartTest {

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    @Test
    public void useReplyCarriesEveryPatternsCooltimeAndSharedDelayLeft() {
        OutPacket p = new OutPacket(OutHeader.MOB_REQUEST_RESULT);
        MobPatternHandler.encodeSelectorStates(p, List.of(
                new SelectorState(106900000, -7797, 3000),
                new SelectorState(106900001, -7797, 3000),
                new SelectorState(106900002, -7797, 3000),
                new SelectorState(106900003, 47556, 3000),
                new SelectorState(106900004, -7797, 3000),
                new SelectorState(106900005, 20000, 3000),
                new SelectorState(106900006, 30203, 3000),
                new SelectorState(106900007, 124203, 3000)));
        assertEquals("4507" + "08000000"
                + "202A5F06" + "8BE1FFFF" + "B80B0000" + "212A5F06" + "8BE1FFFF" + "B80B0000"
                + "222A5F06" + "8BE1FFFF" + "B80B0000" + "232A5F06" + "C4B90000" + "B80B0000"
                + "242A5F06" + "8BE1FFFF" + "B80B0000" + "252A5F06" + "204E0000" + "B80B0000"
                + "262A5F06" + "FB750000" + "B80B0000" + "272A5F06" + "2BE50100" + "B80B0000", hex(p));
    }

    @Test
    public void runEndAnswerRepeatsTheMobRunAndState() {
        assertEquals("D103" + "E8C21000" + "00000000" + "00000000" + "00",
                hex(MobPatternDriver.runEnd(0x0010C2E8, 0, 0, (byte) 0)));
        assertEquals("D103" + "EAC21000" + "03000000" + "01000000" + "00",
                hex(MobPatternDriver.runEnd(0x0010C2EA, 3, 1, (byte) 0)));
    }

    @Test
    public void lotusPhaseOneStartMatchesGms() {
        Mob lotus = new Mob(8881100);
        lotus.setObjectId(0x0010C2E8);
        lotus.setPosition(new Position(0, -16));
        byte[] where = HexFormat.of().parseHex("00000000F0FFFFFF0173000000F0FFFFFF");
        OutPacket p = MobPatternHandler.startPattern(lotus, 1000, 0, 100000005, 0, where, 0, 0, List.of(),
                List.of(), List.of(), RunObjects.NONE, RunTarget.NONE, false, List.of());
        assertEquals("4507" + "E8C210000E000000E80300000000000005E1F50500000000F0FFFFFF0000000000000000F0FFFFFF"
                + "0173000000F0FFFFFF" + "00".repeat(176), hex(p));
        assertEquals(p.getData().length - 2, MobPatternHandler.startPatternLength(0, 0, 0, 0, 0, List.of(), false, 0));
    }

    @Test
    public void lotusSlotStartMatchesGms() {
        Mob lotus = new Mob(8881100);
        lotus.setObjectId(0x0010C2E8);
        lotus.setPosition(new Position(0, -16));
        byte[] where = HexFormat.of().parseHex("00000000F0FFFFFF0130FFFFFFF0FFFFFF");
        OutPacket p = MobPatternHandler.startPattern(lotus, 0x00C68BBB, 3, 100000000, 0, where, 0, 0,
                List.of(1, 2, 3, 0), List.of(), List.of(), RunObjects.NONE, RunTarget.NONE, false, List.of());
        // Quanah World Bosses 22:32:00.924, 241 bytes: a pattern not made with the tool has no selector state
        assertEquals("4507" + "E8C210000E000000BB8BC6000300000000E1F50500000000F0FFFFFF0000000000000000F0FFFFFF"
                + "0130FFFFFFF0FFFFFF" + "00".repeat(24) + "04000000" + "01000000" + "02000000" + "03000000"
                + "00000000" + "00".repeat(148), hex(p));
        assertEquals(p.getData().length - 2, readStart(p.getData()));
    }

    @Test
    public void maleficToolStartIsReadToItsLastByte() {
        Mob star = new Mob(8881901);
        star.setObjectId(0x000F4242);
        star.setPosition(new Position(0, 0));
        OutPacket p = MobPatternHandler.startPattern(star, 288, 0, 109200002, 0, new byte[17], 0, 3, List.of(),
                List.of(), List.of(), RunObjects.NONE, RunTarget.NONE, true, List.of(
                        new SelectorState(109200000, -5688, 1000),
                        new SelectorState(109200001, -688, 1000),
                        new SelectorState(109200002, 6000, 1000),
                        new SelectorState(109200005, -3688, 1000)));
        assertEquals("4507" + "42420F000E000000200100000000000082428206" + "00".repeat(29)
                + "00".repeat(120) + "00000000" + "00".repeat(12) + "03000000" + "01000000".repeat(3)
                + "00".repeat(36)
                + "04000000" + "80428206C8E9FFFFE8030000" + "8142820650FDFFFFE8030000"
                + "8242820670170000E8030000" + "8542820698F1FFFFE8030000", hex(p));
        assertEquals(p.getData().length - 2, readStart(p.getData()));
        assertEquals(p.getData().length - 2, MobPatternHandler.startPatternLength(0, 3, 0, 0, 0, List.of(), true, 4));
    }

    @Test
    public void clientReaderModelReadsGmsToolStartToItsLastByte() {
        // 272 End Bosses 18:41:00.848, Malefic Star 8881900 pattern 109100017: run data, then 22 selector states
        byte[] gms = HexFormat.of().parseHex("4507" + GMS_MALEFIC_START);
        assertEquals(525, gms.length - 2);
        assertEquals(525, readStart(gms));
    }

    @Test
    public void maleficStarToolStartMatchesGmsOutsideItsObjectRecords() {
        // 272 End Bosses 18:40:32.902, Malefic Star 8881901 pattern 109200001: one Command flag, 7 selector states;
        // GMS's one +1a0 record (bytes 113-432) comes from a v272 type 2 Command, which our pattern data doesn't have
        byte[] gms = HexFormat.of().parseHex("4507" + GMS_MALEFIC_STAR_START);
        assertEquals(633, readStart(gms));
        Mob star = new Mob(8881901);
        star.setObjectId(0x008E8DC8);
        star.setPosition(new Position(0, 0));
        byte[] where = HexFormat.of().parseHex("0000000000000000005500000000000000");
        OutPacket p = MobPatternHandler.startPattern(star, 0x00CB60E8, 2, 109200001, 0, where, 0, 1, List.of(),
                List.of(), List.of(), RunObjects.NONE, RunTarget.NONE, true, List.of(
                        new SelectorState(109200000, 11858, 0),
                        new SelectorState(109200001, 23000, 0),
                        new SelectorState(109200002, -6229, 0),
                        new SelectorState(109200003, 11858, 0),
                        new SelectorState(109200004, -6229, 0),
                        new SelectorState(109200005, 1922, 0),
                        new SelectorState(109200006, 1922, 0)));
        String body = GMS_MALEFIC_STAR_START;
        assertEquals("4507" + body.substring(0, 2 * 113) + "00000000" + body.substring(2 * 433), hex(p));
        assertEquals(p.getData().length - 2, readStart(p.getData()));
    }

    @Test
    public void clientReaderModelWalksGmsInnerRecords() {
        // 272 End Bosses 18:40:10.981, pattern 110900000: one +1a0 record holding one 0x140d57700 record
        byte[] gms = HexFormat.of().parseHex("4507" + GMS_MALEFIC_RECORD_START);
        assertEquals(561, gms.length - 2);
        assertEquals(561, readStart(gms));
    }

    @Test
    public void baldrixZoneHitStartMatchesGms() {
        // 272 End Bosses 18:48:38.222, 237 bytes: 104100005 carries its zone's offset and radius
        OutPacket p = baldrixStart(6, 104100005, -2, "FEFFFFFF12000000005A00000012000000", List.of(350),
                List.of(new int[]{0, -220}), List.of());
        assertEquals("4507" + GMS_BALDRIX_ZONE_HIT, hex(p));
        assertEquals(p.getData().length - 2, readStart(p.getData()));
        assertEquals(p.getData().length - 2, MobPatternHandler.startPatternLength(0, 0, 1, 1, 0, List.of(), false, 0));
    }

    @Test
    public void baldrixZoneTimerStartMatchesGms() {
        // 272 End Bosses 18:48:26.109, 229 bytes: 104100003's zone deadline (SkillData/x 12000 less GMS's 26 ms)
        OutPacket p = baldrixStart(3, 104100003, 163, "A100000012000000002400000012000000", List.of(),
                List.of(), List.of(11974));
        assertEquals("4507" + GMS_BALDRIX_ZONE_TIMER, hex(p));
        assertEquals(p.getData().length - 2, readStart(p.getData()));
        assertEquals(p.getData().length - 2, MobPatternHandler.startPatternLength(0, 0, 0, 0, 1, List.of(), false, 0));
    }

    private static final int LOTUS_DEBRIS = 100200004;

    private static PatternInfo lotusDebris() throws Exception {
        Path blob = Path.of("resources/data/boss-patterns.bin");
        assumeTrue(Files.isRegularFile(blob));
        for (List<PatternInfo> set : PatternHotfixHandler.buildIndex(Files.readAllBytes(blob)).values()) {
            for (PatternInfo p : set) {
                if (p.id() == LOTUS_DEBRIS) {
                    return p;
                }
            }
        }
        throw new AssertionError("no Lotus debris pattern in the blob");
    }

    private static List<Integer> xs(List<int[]> points) {
        List<Integer> out = new java.util.ArrayList<>();
        for (int[] p : points) {
            out.add(p[0]);
            assertEquals(-486, p[1]);
        }
        return out;
    }

    @Test
    public void lotusDebrisFallsAcrossTheWholeFieldLikeGms() throws Exception {
        PatternInfo debris = lotusDebris();
        // Quanah World Bosses 22:33:16.336 (Lotus at 395) and 22:33:32.325 (Lotus at 671)
        assertEquals(List.of(305, 485, 105, 685, -95, 885, -295, 1085, -495, 1285, -695, 1485, 1685, 1685, 1885,
                1885), xs(MobPatternHandler.debrisPoints(395, debris)));
        assertEquals(List.of(527, 707, 327, 907, 127, 1107, -73, 1307, -273, 1507, -473, 1707, -673, -673),
                xs(MobPatternHandler.debrisPoints(617, debris)));
    }

    @Test
    public void lotusDebrisStartMatchesGms() throws Exception {
        Mob lotus = new Mob(8881101);
        lotus.setObjectId(0x0010C9E6);
        lotus.setPosition(new Position(395, 97));
        byte[] where = HexFormat.of().parseHex("8B01000061000000018A02000061000000");
        OutPacket p = MobPatternHandler.startPattern(lotus, 0x00C68BBB, 2, LOTUS_DEBRIS, 0, where, 0, 0, List.of(),
                MobPatternHandler.debrisPoints(395, lotusDebris()), List.of(), RunObjects.NONE, RunTarget.NONE,
                false, List.of());
        assertEquals("4507" + "E6C910000E000000BB8BC6000200000044EEF8058B01000061000000000000008B01000061000000"
                + "018A02000061000000" + "00".repeat(20) + "10000000"
                + "310100001AFEFFFFE50100001AFEFFFF690000001AFEFFFFAD0200001AFEFFFFA1FFFFFF1AFEFFFF"
                + "750300001AFEFFFFD9FEFFFF1AFEFFFF3D0400001AFEFFFF11FEFFFF1AFEFFFF050500001AFEFFFF"
                + "49FDFFFF1AFEFFFFCD0500001AFEFFFF950600001AFEFFFF950600001AFEFFFF5D0700001AFEFFFF"
                + "5D0700001AFEFFFF" + "00".repeat(152), hex(p));
    }

    @Test
    public void lotusDebrisCenterStaysWithinItsBoxOfTheMob() throws Exception {
        PatternInfo debris = lotusDebris();
        int[] box = debris.range(0);
        for (int i = 0; i < 200; i++) {
            List<int[]> points = MobPatternHandler.legacyPoints(new Position(395, 97), LOTUS_DEBRIS, debris);
            int center = (points.get(0)[0] + points.get(1)[0]) / 2;
            assertTrue(center >= 395 + box[0] && center <= 395 + box[2]);
        }
    }

    @Test
    public void baldrixZonePatternsTakeTheirListsFromSkillData() throws Exception {
        Path blob = Path.of("resources/data/boss-patterns.bin");
        assumeTrue(Files.isRegularFile(blob));
        Map<Integer, PatternInfo> baldrix = new HashMap<>();
        for (PatternInfo p : PatternHotfixHandler.buildIndex(Files.readAllBytes(blob)).get(104100)) {
            baldrix.put(p.id(), p);
        }
        PatternInfo hit = baldrix.get(104100005);
        assertEquals(List.of(350), MobPatternHandler.legacySlots(104100005, hit));
        List<int[]> points = MobPatternHandler.legacyPoints(new Position(0, 0), 104100005, hit);
        assertEquals(1, points.size());
        assertArrayEquals(new int[]{0, -220}, points.get(0));
        assertEquals(List.of(), MobPatternHandler.legacyDeadlines(104100005, hit));
        PatternInfo timer = baldrix.get(104100003);
        assertEquals(List.of(12000), MobPatternHandler.legacyDeadlines(104100003, timer));
        assertEquals(List.of(), MobPatternHandler.legacySlots(104100003, timer));
        assertEquals(List.of(), MobPatternHandler.legacyPoints(new Position(0, 0), 104100003, timer));
        for (int id : new int[]{104100000, 104100001, 104100002}) {
            PatternInfo plain = baldrix.get(id);
            assertEquals(List.of(), MobPatternHandler.legacySlots(id, plain));
            assertEquals(List.of(), MobPatternHandler.legacyPoints(new Position(0, 0), id, plain));
            assertEquals(List.of(), MobPatternHandler.legacyDeadlines(id, plain));
        }
    }

    @Test
    public void baldrixStrikeStartRepeatsTheRequestedFacing() {
        // 272 End Bosses 18:50:35.205 request, 18:50:35.242 start (227 bytes): facing 0 kept with the target on the left
        byte[] request = HexFormat.of().parseHex("4334948A8094594BB2C382C8DB5F8F000E000000E860CB0010000000A0703406"
                + "00440100001200000000A600000012000000");
        Mob baldrix = new Mob(8881601);
        baldrix.setObjectId(0x008F5FDB);
        baldrix.setPosition(new Position(253, 18));
        ByteBuffer b = ByteBuffer.wrap(request, 33, 17).slice().order(ByteOrder.LITTLE_ENDIAN);
        byte[] where = MobPatternHandler.runWhere(baldrix, b);
        OutPacket p = MobPatternHandler.startPattern(baldrix, 0x00CB60E8, 16, 104100000, 0, where, 0, 0, List.of(),
                List.of(), List.of(), RunObjects.NONE, RunTarget.NONE, false, List.of());
        assertEquals("4507" + GMS_BALDRIX_STRIKE, hex(p));
    }

    @Test
    public void manualPatternsWithEnterSyncAreLeftToTheServerOrder() throws Exception {
        Path blob = Path.of("resources/data/boss-patterns.bin");
        assumeTrue(Files.isRegularFile(blob));
        Map<Integer, PatternInfo> all = new HashMap<>();
        for (List<PatternInfo> set : PatternHotfixHandler.buildIndex(Files.readAllBytes(blob)).values()) {
            for (PatternInfo p : set) {
                all.put(p.id(), p);
            }
        }
        for (int id : new int[]{104100004, 104101004, 101000004, 101001004, 102300005, 102301005}) {
            assertTrue(String.valueOf(id), all.get(id).serverOrdered());
        }
        for (int id : new int[]{104100000, 104100001, 104100002, 104100003, 104100005, 101100001}) {
            assertFalse(String.valueOf(id), all.get(id).serverOrdered());
        }
    }

    @Test
    public void everyPatternSetKeepsPatternsTheDriverQueues() throws Exception {
        Path blob = Path.of("resources/data/boss-patterns.bin");
        assumeTrue(Files.isRegularFile(blob));
        Map<Integer, List<PatternInfo>> index = PatternHotfixHandler.buildIndex(Files.readAllBytes(blob));
        List<Integer> empty = index.entrySet().stream()
                .filter(e -> !e.getValue().isEmpty() && e.getValue().stream().allMatch(PatternInfo::serverOrdered))
                .map(Map.Entry::getKey).sorted().toList();
        assertTrue(index.size() > 200);
        assertEquals(List.of(), empty);
    }

    private static OutPacket baldrixStart(int run, int patternId, int x, String where, List<Integer> slots,
                                          List<int[]> points, List<Integer> deadlines) {
        Mob baldrix = new Mob(8881601);
        baldrix.setObjectId(0x008F5FDB);
        baldrix.setPosition(new Position(x, 18));
        return MobPatternHandler.startPattern(baldrix, 0x00CB60E8, run, patternId, 0,
                HexFormat.of().parseHex(where), 0, 0, slots, points, deadlines, RunObjects.NONE, RunTarget.NONE,
                false, List.of());
    }

    private static final String GMS_BALDRIX_ZONE_HIT = "DB5F8F000E000000E860CB0006000000A5703406FEFFFFFF1200000000000000"
            + "FEFFFFFF12000000005A00000012000000" + "00".repeat(20) + "01000000" + "0000000024FFFFFF" + "01000000"
            + "5E010000" + "00".repeat(148);

    private static final String GMS_BALDRIX_ZONE_TIMER = "DB5F8F000E000000E860CB0003000000A3703406A30000001200000000000000"
            + "A100000012000000002400000012000000" + "00".repeat(48) + "01000000" + "C62E0000" + "00".repeat(124);

    private static final String GMS_BALDRIX_STRIKE = "DB5F8F000E000000E860CB0010000000A0703406FD00000012000000"
            + "00000000" + "440100001200000000A600000012000000" + "00".repeat(176);

    private static final String GMS_MALEFIC_RECORD_START = "FC898E000E000000E860CB000000000020339C06000000004001000000000000000000004001000000E8FEFFFF40010000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000100000001000000060000000600000001000000FC898E00F286870020339C0600000000E9000000000000"
            + "000000000000000000000000000000000000000000000000000100000000000000A2FEFFFF400100000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000FFFFFFFF0200000000000000000000"
            + "00640000000000000000000000000000000000000000000000000000000000000000000000010000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000010000000100000000000000000000000000000000000000000000"
            + "00000000000000000000000000FFFFFFFFFFFFFFFF00000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000FFFFFFFF000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000001000000010000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000100000020339C06000000005BFAFFFF";

    private static final String GMS_MALEFIC_STAR_START = "C88D8E000E000000E860CB0002000000814282060000000000000000000000000000000000000000005500000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000100000001000000570E00009D03000001000000C88D8E00ED8687008142820600000000C8000000820000"
            + "0038FFFFFF0000000000000000000000000000000000000000010000000200000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000010000000000000001000000FFFFFFFF0400000000000000000000"
            + "0064000000000000000000000001000000000000009600000000000000FFFFFFFF00000000010000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000010000000100000000000000000000000000000000000000000000"
            + "00000000000000000000000000FFFFFFFFFFFFFFFF00000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000FFFFFFFF000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000001000000010000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000700000080428206522E00000000000081428206D8590000000000"
            + "0082428206ABE7FFFF0000000083428206522E00000000000084428206ABE7FFFF00000000854282068207000000000000864282"
            + "068207000000000000";

    private static final String GMS_MALEFIC_START = "C78D8E000E000000E860CB0009000000F1BB8006EB0100000000000000000000E501000000000000011901000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000100000000000000FFFFFFFF010000000000000001000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000100000000000000000000000100000000000000000000"
            + "00000000000100000001000000010000000100000000000000000000000000000000000000000000000000000000000000160000"
            + "00E0BB800662FBFFFFB20B0000E1BB800662FBFFFFB20B0000E2BB800662FBFFFFB20B0000E3BB800662FBFFFFB20B0000E4BB80"
            + "06D40D0000B20B0000E5BB8006DBFDFFFFB20B0000E6BB8006560F0000B20B0000E7BB8006A54F0000B20B0000E8BB8006B8FCFF"
            + "FFB20B0000E9BB8006DBFDFFFFB20B0000EABB8006AA72FFFFB20B0000EBBB8006AA72FFFFB20B0000ECBB8006AA72FFFFB20B00"
            + "00EDBB8006AA72FFFFB20B0000EEBB8006AA72FFFFB20B0000EFBB8006AA72FFFFB20B0000F0BB8006225FFFFFB20B0000F1BB80"
            + "067B1A0600B20B0000F2BB80065B5B0300B20B0000F3BB80063B9C0000B20B0000F4BB800662FBFFFFB20B0000F5BB800662FBFF"
            + "FFB20B0000";

    /**
     * Bytes the 272 client reads from a start reply after the opcode, following 0x142347360: header, the 17-byte
     * block, run data 0x140d55710 and, when a selector state count follows, 0x142c676b0. A +1a0 record (0x140d55e90)
     * holds 0x140d57700 records.
     */
    private static int readStart(byte[] data) {
        ByteBuffer b = ByteBuffer.wrap(data, 2, data.length - 2).slice().order(ByteOrder.LITTLE_ENDIAN);
        b.position(49);
        b.getLong();
        b.getInt();
        ints(b);
        longs(b);
        longs(b);
        ints(b);
        ints(b);
        ints(b);
        longs(b);
        longs(b);
        b.getInt();
        ints(b);
        for (int i = b.getInt(); i > 0; i--) {
            skip(b, b.getShort());
        }
        b.getLong();
        for (int i = b.getInt(); i > 0; i--) {
            for (int j = b.getInt(); j > 0; j--) {
                innerRecord(b);
            }
            skip(b, 12);
            b.getInt();
            longs(b);
            ints(b);
            skip(b, 32);
        }
        longs(b);
        ints(b);
        ints(b);
        for (int i = b.getInt(); i > 0; i--) {
            ints(b);
        }
        longs(b);
        ints(b);
        ints(b);
        b.getLong();
        actionBlock(b);
        b.getLong();
        if (b.hasRemaining()) {
            skip(b, 12 * b.getInt());
        }
        return b.position();
    }

    /** 0x140cee340, the +270 block. */
    private static void actionBlock(ByteBuffer b) {
        skip(b, 16);
        for (int i = 0; i < 3; i++) {
            ints(b);
        }
        longs(b);
        for (int i = 0; i < 3; i++) {
            ints(b);
        }
        for (int i = b.getInt(); i > 0; i--) {
            b.getInt();
            ints(b);
        }
        for (int map = 0; map < 4; map++) {
            for (int i = b.getInt(); i > 0; i--) {
                skip(b, b.getShort());
                switch (map) {
                    case 0 -> ints(b);
                    case 1 -> longs(b);
                    case 2 -> b.getInt();
                    default -> b.getLong();
                }
            }
        }
    }

    /**
     * 0x140d57700: 132 bytes of ints (8 at +28 and a 12- and a 16-byte block), the +88 string map to ints
     * (0x140b27640), 48 bytes, the +c8 action block and the +210 map of int to 8 bytes.
     */
    private static void innerRecord(ByteBuffer b) {
        skip(b, 132);
        for (int i = b.getInt(); i > 0; i--) {
            skip(b, b.getShort());
            b.getInt();
        }
        skip(b, 48);
        actionBlock(b);
        skip(b, 12 * b.getInt());
    }

    private static void ints(ByteBuffer b) {
        skip(b, 4 * b.getInt());
    }

    private static void longs(ByteBuffer b) {
        skip(b, 8 * b.getInt());
    }

    private static void skip(ByteBuffer b, int bytes) {
        b.position(b.position() + bytes);
    }

    @Test
    public void limboPlatformRunCarriesThePlatformNameAndStamp() {
        OutPacket p = new OutPacket(OutHeader.MOB_REQUEST_RESULT);
        MobPatternHandler.encodeRunData(p, 0, 0, List.of(), List.of(), List.of(),
                new MobPatternHandler.RunObjects(List.of("limbo1_5"), 0x07D2BBDE), RunTarget.NONE);
        assertEquals("4507" + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000100000008006C696D626F315F35DEBBD20700000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000" + "00000000", hex(p));
        assertEquals(p.getData().length - 2, MobPatternHandler.runDataLength(0, 0, 0, 0, 0, List.of("limbo1_5")));
    }

    @Test
    public void startHandlersMoveOtherPatternsCooltimes() throws Exception {
        Path blob = Path.of("resources/data/boss-patterns.bin");
        assumeTrue(Files.isRegularFile(blob));
        Map<Integer, List<PatternInfo>> index = PatternHotfixHandler.buildIndex(Files.readAllBytes(blob));
        Map<Integer, PatternInfo> first = new HashMap<>();
        for (PatternInfo p : index.get(106900)) {
            first.put(p.id(), p);
        }
        assertEquals(List.of(new CooldownChange(1069, 6, 8000)), first.get(106900003).cooldownChanges());
        assertEquals(List.of(new CooldownChange(1069, 3, 8000)), first.get(106900006).cooldownChanges());
        assertEquals(List.of(), first.get(106900005).cooldownChanges());
        assertEquals(5000, first.get(106900007).allMobsGlobalCooltimeMs());
        assertEquals(0, first.get(106900003).allMobsGlobalCooltimeMs());
    }
}
