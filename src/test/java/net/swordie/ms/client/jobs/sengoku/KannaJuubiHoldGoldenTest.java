package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Hakumenkonmou Juubi's buff time hold with Oni, Tengu and Orochi out, against GMS's stat packets (Gloom Kill.txt
 * 16:03:22.896 on the cast, 16:03:28.230 on the Final Blow): one packet per Shikigami each time. Blanked on both
 * sides: the count of active stats, the third flag byte at the end and each entry's key, elapsed time and t (on the
 * cast also n); t, and n on the cast, are checked apart, to the ms the test itself takes.
 */
public class KannaJuubiHoldGoldenTest {

    private static final String STAT_SET = "A500";
    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int FLAG_CHARS_FROM_END = 26;
    private static final int INDIE_CLOCK_CHARS = 16;
    private static final int INT_CHARS = 8;
    private static final long CLOCK_SLACK_MS = 50;

    private static final int JUUBI_TIME_SEC = 15;
    private static final int SOL_HECATE = 500001005;
    private static final int ORDER_CALC = 42110014;
    private static final int CRIMSON_FLAME = 42100008;
    private static final int RAIN_OF_DARKNESS = 42120021;
    private static final int IVORY_FANG = 42120015;
    private static final int ONI_TIME_MS = 55000;
    private static final int SHIKIGAMI_TIME_MS = 25000;
    private static final int ONI_LEFT_MS = 52867;
    private static final int TENGU_LEFT_MS = 23442;
    private static final int OROCHI_LEFT_MS = 23922;
    private static final int LATER_OROCHI_LEFT_MS = 24668;
    private static final int JUUBI_LEFT_AT_ONI_MS = 13556;
    private static final int JUUBI_LEFT_AT_TENGU_MS = 13108;
    private static final int OROCHI_REDUCE = 30;
    private static final int CRIMSON_FLAME_NBDR = 60;
    private static final int BERSERK_STACKS = 10;
    private static final int[] SKILLS = {Kanna.HEXA_SUMMON_ONI, KannaBerserk.BERSERK, CRIMSON_FLAME,
            Kanna.HEXA_SUMMON_TENGU, RAIN_OF_DARKNESS, Kanna.HEXA_SUMMON_OROCHI, IVORY_FANG, SOL_HECATE, ORDER_CALC};
    /** How long before the Final Blow each hold entry started, from the elapsed times in GMS's entries. */
    private static final Map<Integer, Integer> HOLD_AGE_MS = Map.of(
            Kanna.HEXA_SUMMON_ONI, 5330, KannaBerserk.BERSERK, 5330, CRIMSON_FLAME, 5330,
            Kanna.HEXA_SUMMON_TENGU, 5329, RAIN_OF_DARKNESS, 5329,
            Kanna.HEXA_SUMMON_OROCHI, 5330, IVORY_FANG, 5330);
    private static final Map<Integer, Integer> HELD_LEFT_MS = Map.of(
            Kanna.HEXA_SUMMON_ONI, ONI_LEFT_MS, KannaBerserk.BERSERK, ONI_LEFT_MS, CRIMSON_FLAME, ONI_LEFT_MS,
            Kanna.HEXA_SUMMON_TENGU, TENGU_LEFT_MS, RAIN_OF_DARKNESS, TENGU_LEFT_MS,
            Kanna.HEXA_SUMMON_OROCHI, OROCHI_LEFT_MS, IVORY_FANG, OROCHI_LEFT_MS);
    private static final Pattern ENTRY = Pattern.compile("(" + Arrays.stream(SKILLS)
            .mapToObj(s -> String.format("%08X", Integer.reverseBytes(s))).collect(Collectors.joining("|"))
            + ")([0-9A-F]{8})([0-9A-F]{16})([0-9A-F]{8})");
    /** How long before the Final Blow each buff was put; the Berserk stacks were put again during the hold. */
    private static final Map<Integer, Integer> BUFF_AGE_MS = Map.of(
            Kanna.HEXA_SUMMON_ONI, 7463, KannaBerserk.BERSERK, 786, CRIMSON_FLAME, 7462,
            Kanna.HEXA_SUMMON_TENGU, 6887, RAIN_OF_DARKNESS, 6886,
            Kanna.HEXA_SUMMON_OROCHI, 6407, IVORY_FANG, 6407);

    private static final String HOLD_ONI =
            "A500000000000000000000000002000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000100000059000000030000004B05830283"
            + "CE000074208211000000000F0000000000000000000000000000000000000037"
            + "8C820283CE000074208211000000000F00000000000000000000000000000000"
            + "0000002865820283CE000074208211000000000F000000000000000000000000"
            + "000000000000000000000000010100000000000AFFFFFFFF";

    private static final String HOLD_TENGU =
            "A500000000000000000000000002000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000100000059000000050000004B05830283"
            + "CE000074208211010000000F0000000000000000000000000000000000000037"
            + "8C820283CE000074208211010000000F00000000000000000000000000000000"
            + "00000055B38202925B000075208211000000000F000000000000000000000000"
            + "0000000000000055058302925B000075208211000000000F0000000000000000"
            + "00000000000000000000002865820283CE000074208211010000000F00000000"
            + "0000000000000000000000000000000000000000010100000000000AFFFFFFFF";

    private static final String HOLD_OROCHI =
            "A500000000000000000000000002000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000100000059000000070000004FB3820272"
            + "5D000076208211000000000F000000000000000000000000000000000000004B"
            + "05830283CE000074208211020000000F00000000000000000000000000000000"
            + "000000378C820283CE000074208211020000000F000000000000000000000000"
            + "0000000000000055B38202925B000075208211010000000F0000000000000000"
            + "000000000000000000000055058302925B000075208211010000000F00000000"
            + "0000000000000000000000000000005B058302725D000075208211010000000F"
            + "000000000000000000000000000000000000002865820283CE00007420821102"
            + "0000000F00000000000000000000000000000000000000000000000001010000"
            + "0000000AFFFFFFFF";

    private static final String RELEASE_ONI =
            "A500000000000000010080000003000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000400000030000000040000004B05830201"
            + "0000001F188211271D0000AAEB00000000000000000000000000000000000055"
            + "058302010000005F1A8211E71A0000A861000000000000000000000000000000"
            + "000000ED68CD1D010000004FF46A11F740170000000000000000000000000000"
            + "000000000000005B058302010000003F1C821107190000A86100000000000000"
            + "00000000000000000000004700000001000000286582023C0000002018821126"
            + "1D0000A9EB00000000000000000000000000000000000058000000060000004B"
            + "058302010000001F188211271D0000AAEB000000000000000000000000000000"
            + "000000378C82020A000000343282111203000095D10000000000000000000000"
            + "0000000000000055B3820201000000601A8211E61A0000A76100000000000000"
            + "000000000000000000000055058302010000005F1A8211E71A0000A861000000"
            + "0000000000000000000000000000003E8C820201000000112B8211350A000001"
            + "000000000000000000000000000000000000005B058302010000003F1C821107"
            + "190000A86100000000000000000000000000000000000059000000070000004F"
            + "B38202725D000076208211D01400000F00000000000000000000000000000000"
            + "0000004B0583020000000074208211D2140000E1140000000000000000000000"
            + "00000000000000378C82020000000074208211D2140000210300000000000000"
            + "000000000000000000000055B38202925B000075208211D11400000F00000000"
            + "00000000000000000000000000000055058302925B000075208211D11400000F"
            + "000000000000000000000000000000000000005B058302725D000075208211D1"
            + "1400000F00000000000000000000000000000000000000286582020000000074"
            + "208211D2140000E1140000000000000000000000000000000000000000000000"
            + "0101000000000017FFFFFFFF";

    private static final String RELEASE_TENGU =
            "A500000000000000010000000003000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000300000030000000040000004B05830201"
            + "0000001F188211271D0000AAEB00000000000000000000000000000000000055"
            + "058302010000005F1A8211E71A00007976000000000000000000000000000000"
            + "000000ED68CD1D010000004FF46A11F740170000000000000000000000000000"
            + "000000000000005B058302010000003F1C821107190000A86100000000000000"
            + "000000000000000000000058000000060000004B058302010000001F18821127"
            + "1D0000AAEB000000000000000000000000000000000000378C82020A00000034"
            + "3282111203000095D100000000000000000000000000000000000055B3820201"
            + "000000601A8211E61A0000787600000000000000000000000000000000000055"
            + "058302010000005F1A8211E71A00007976000000000000000000000000000000"
            + "0000003E8C820201000000112B8211350A000001000000000000000000000000"
            + "000000000000005B058302010000003F1C821107190000A86100000000000000"
            + "000000000000000000000059000000070000004FB38202725D000076208211D0"
            + "1400000F000000000000000000000000000000000000004B0583020000000074"
            + "208211D2140000E114000000000000000000000000000000000000378C820200"
            + "00000074208211D2140000210300000000000000000000000000000000000055"
            + "B382020000000075208211D1140000E014000000000000000000000000000000"
            + "000000550583020000000075208211D1140000E0140000000000000000000000"
            + "000000000000005B058302725D000075208211D11400000F0000000000000000"
            + "0000000000000000000000286582020000000074208211D2140000E114000000"
            + "00000000000000000000000000000000000000000101000000000018FFFFFFFF";

    private static final String RELEASE_OROCHI =
            "A500000000000000110100000003000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000500000030000000040000004B05830201"
            + "0000001F188211281D0000AAEB00000000000000000000000000000000000055"
            + "058302010000005F1A8211E81A00007976000000000000000000000000000000"
            + "000000ED68CD1D010000004FF46A11F840170000000000000000000000000000"
            + "000000000000005B058302010000003F1C8211081900007A7600000000000000"
            + "000000000000000000000034000000010000005B0583021E000000401C821107"
            + "190000797600000000000000000000000000000000000038000000010000004F"
            + "B3820201000000401C8211071900007976000000000000000000000000000000"
            + "00000058000000060000004B058302010000001F188211281D0000AAEB000000"
            + "000000000000000000000000000000378C82020A000000343282111303000095"
            + "D100000000000000000000000000000000000055B3820201000000601A8211E7"
            + "1A0000787600000000000000000000000000000000000055058302010000005F"
            + "1A8211E81A000079760000000000000000000000000000000000003E8C820201"
            + "000000112B8211360A000001000000000000000000000000000000000000005B"
            + "058302010000003F1C8211081900007A76000000000000000000000000000000"
            + "00000059000000070000004FB382020000000076208211D1140000E114000000"
            + "0000000000000000000000000000004B0583020000000074208211D3140000E1"
            + "14000000000000000000000000000000000000378C82020000000074208211D3"
            + "140000210300000000000000000000000000000000000055B382020000000075"
            + "208211D2140000E0140000000000000000000000000000000000005505830200"
            + "00000075208211D2140000E0140000000000000000000000000000000000005B"
            + "0583020000000075208211D2140000E114000000000000000000000000000000"
            + "000000286582020000000074208211D3140000E1140000000000000000000000"
            + "0000000000000000000000000101000000000019FFFFFFFF";

    private static final String HOLD_TENGU_SUMMONED =
            "A500000000000000000000000002000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000100000059000000040000004FB382025C"
            + "600000EAF68411630700000F000000000000000000000000000000000000004B"
            + "058302D8D600008DFC8411C0010000F434000000000000000000000000000000"
            + "00000055058302A86100004DFE84110000000034330000000000000000000000"
            + "000000000000005B0583025C600000EAF68411630700000F0000000000000000"
            + "00000000000000000000000000000000010100000000000EFFFFFFFF";

    private final List<String> sent = new ArrayList<>();
    private TemporaryStatManager tsm;
    private Kanna kanna;

    @Before
    public void setUp() {
        Char chr = mock(Char.class);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getClient()).thenReturn(mock(Client.class));
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        doAnswer(i -> {
            String hex = PacketBytes.hex(i.<OutPacket>getArgument(0)).replace(" ", "");
            if (hex.startsWith(STAT_SET)) {
                sent.add(hex);
            }
            return null;
        }).when(chr).write(any(OutPacket.class));
        kanna = new Kanna(chr);
        put(IndieBuffIcon, 1, Kanna.HEXA_SUMMON_ONI, ONI_TIME_MS);
        put(IndieBuffIcon, 1, Kanna.HEXA_SUMMON_TENGU, SHIKIGAMI_TIME_MS);
        put(IndieBuffIcon, 1, SOL_HECATE, 0);
        put(IndieBuffIcon, 1, Kanna.HEXA_SUMMON_OROCHI, SHIKIGAMI_TIME_MS);
        put(IndieNBDR, CRIMSON_FLAME_NBDR, CRIMSON_FLAME, ONI_TIME_MS - 1);
        put(IndieDamReduceR, OROCHI_REDUCE, Kanna.HEXA_SUMMON_OROCHI, SHIKIGAMI_TIME_MS - 1);
        put(IndieNoKnockBack, 1, IVORY_FANG, SHIKIGAMI_TIME_MS - 1);
        put(IndieCalcDamageStat, 1, Kanna.HEXA_SUMMON_ONI, ONI_TIME_MS);
        put(IndieCalcDamageStat, BERSERK_STACKS, KannaBerserk.BERSERK, ONI_LEFT_MS);
        put(IndieCalcDamageStat, 1, RAIN_OF_DARKNESS, SHIKIGAMI_TIME_MS - 1);
        put(IndieCalcDamageStat, 1, Kanna.HEXA_SUMMON_TENGU, SHIKIGAMI_TIME_MS);
        put(IndieCalcDamageStat, 1, ORDER_CALC, 1);
        put(IndieCalcDamageStat, 1, Kanna.HEXA_SUMMON_OROCHI, SHIKIGAMI_TIME_MS);
        summon(Kanna.ONI, ONI_TIME_MS, ONI_LEFT_MS);
        summon(Kanna.TENGU, SHIKIGAMI_TIME_MS, TENGU_LEFT_MS);
        summon(Kanna.OROCHI, SHIKIGAMI_TIME_MS, OROCHI_LEFT_MS);
        tsm.clearNewStats();
    }

    @After
    public void tearDown() {
        kanna.stopTimers();
    }

    private void put(CharacterTemporaryStat stat, int n, int skillId, int ms) {
        Option o = new Option(n, skillId, ms);
        o.setInMillis(true);
        tsm.putCharacterStatValue(stat, o, true);
    }

    private void summon(int type, int timeMs, int leftMs) {
        kanna.summonActor(type, timeMs / 1000);
        kanna.extendShikigami(type, leftMs - timeMs);
    }

    private static int le(String hex) {
        return Integer.reverseBytes(Integer.parseUnsignedInt(hex, 16));
    }

    /** The entries of the known skills in a packet, in order: skill id, n and t. */
    private static List<int[]> entries(String hex) {
        List<int[]> found = new ArrayList<>();
        Matcher m = ENTRY.matcher(hex);
        while (m.find()) {
            found.add(new int[]{le(m.group(1)), le(m.group(2)), le(m.group(4))});
        }
        return found;
    }

    /** Each entry in GMS's order with GMS's skill and n, and a t no more than drift ms past GMS's. */
    private static void assertSameEntries(String expected, String actual, long drift) {
        List<int[]> gms = entries(expected);
        List<int[]> ours = entries(actual);
        assertEquals(gms.size(), ours.size());
        for (int i = 0; i < gms.size(); i++) {
            String at = "entry " + i + " of skill " + gms.get(i)[0];
            assertEquals(at, gms.get(i)[0], ours.get(i)[0]);
            assertEquals(at, gms.get(i)[1], ours.get(i)[1]);
            long late = (long) ours.get(i)[2] - gms.get(i)[2];
            assertTrue(at + ": t " + ours.get(i)[2] + ", GMS " + gms.get(i)[2], late >= 0 && late <= drift);
        }
    }

    private static String blank(String hex, boolean timeLeft) {
        Matcher m = ENTRY.matcher(hex);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String n = timeLeft ? "X".repeat(INT_CHARS) : m.group(2);
            m.appendReplacement(sb, m.group(1) + n + "X".repeat(INDIE_CLOCK_CHARS + INT_CHARS));
        }
        m.appendTail(sb);
        hex = sb.toString();
        int end = hex.length() - TERMINATOR_CHARS;
        String counted = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        int flag = counted.length() - FLAG_CHARS_FROM_END;
        return counted.substring(0, flag) + "XX" + counted.substring(flag + 2);
    }

    private void assertHeld(int skillId, int leftMs) {
        Option hold = tsm.getOptByCTSAndSkill(IndieBuffTimeHold, skillId);
        assertEquals(JUUBI_TIME_SEC, hold.tOption);
        assertTrue(skillId + " held with " + hold.nOption + " ms left",
                hold.nOption <= leftMs && hold.nOption > leftMs - CLOCK_SLACK_MS);
    }

    @Test
    public void theCastHoldsEachShikigamiInItsOwnPacket() {
        kanna.holdShikigami(JUUBI_TIME_SEC);
        assertEquals(3, sent.size());
        assertEquals(blank(HOLD_ONI, true), blank(sent.get(0), true));
        assertEquals(blank(HOLD_TENGU, true), blank(sent.get(1), true));
        assertEquals(blank(HOLD_OROCHI, true), blank(sent.get(2), true));
        for (int skillId : new int[]{Kanna.HEXA_SUMMON_ONI, KannaBerserk.BERSERK, CRIMSON_FLAME}) {
            assertHeld(skillId, ONI_LEFT_MS);
        }
        assertHeld(Kanna.HEXA_SUMMON_TENGU, TENGU_LEFT_MS);
        assertHeld(RAIN_OF_DARKNESS, TENGU_LEFT_MS);
        assertHeld(Kanna.HEXA_SUMMON_OROCHI, OROCHI_LEFT_MS);
        assertHeld(IVORY_FANG, OROCHI_LEFT_MS);
    }

    @Test
    public void theFinalBlowGivesTheHeldTimeBack() {
        kanna.holdShikigami(JUUBI_TIME_SEC);
        put(IndieCalcDamageStat, BERSERK_STACKS, KannaBerserk.BERSERK, ONI_LEFT_MS);
        long now = System.currentTimeMillis();
        for (CharacterTemporaryStat stat : List.of(IndieBuffIcon, IndieNBDR, IndieDamReduceR, IndieNoKnockBack,
                IndieCalcDamageStat, IndieBuffTimeHold)) {
            Map<Integer, Integer> ages = stat == IndieBuffTimeHold ? HOLD_AGE_MS : BUFF_AGE_MS;
            for (Option o : tsm.getOptions(stat)) {
                Integer ago = ages.get(o.rOption);
                if (ago != null) {
                    o.tStartLong = now - ago;
                    o.tStart = (int) now - ago;
                }
                if (stat == IndieBuffTimeHold) {
                    o.nOption = HELD_LEFT_MS.get(o.rOption);
                }
            }
        }
        tsm.clearNewStats();
        sent.clear();
        kanna.releaseShikigami();
        long drift = System.currentTimeMillis() - now;
        assertEquals(3, sent.size());
        String[] gms = {RELEASE_ONI, RELEASE_TENGU, RELEASE_OROCHI};
        for (int i = 0; i < gms.length; i++) {
            assertEquals(blank(gms[i], false), blank(sent.get(i), false));
            assertSameEntries(gms[i], sent.get(i), drift);
        }
    }

    /** Gloom Kill.txt 16:06:28.874 to 16:06:30.754: Juubi with Orochi out, then Oni and Tengu summoned during it. */
    @Test
    public void aShikigamiSummonedDuringTheHoldIsHeldFromItsStart() {
        kanna.stopTimers();
        summon(Kanna.OROCHI, SHIKIGAMI_TIME_MS, LATER_OROCHI_LEFT_MS);
        kanna.holdShikigami(JUUBI_TIME_SEC);
        kanna.summonActor(Kanna.ONI, ONI_TIME_MS / 1000);
        kanna.holdNewShikigami(Kanna.HEXA_SUMMON_ONI, Kanna.ONI, ONI_TIME_MS / 1000, JUUBI_LEFT_AT_ONI_MS);
        kanna.summonActor(Kanna.TENGU, SHIKIGAMI_TIME_MS / 1000);
        for (Option o : tsm.getOptions(IndieBuffTimeHold)) {
            if (o.rOption == IVORY_FANG || o.rOption == Kanna.HEXA_SUMMON_OROCHI) {
                o.nOption = LATER_OROCHI_LEFT_MS;
            }
        }
        sent.clear();
        kanna.holdNewShikigami(Kanna.HEXA_SUMMON_TENGU, Kanna.TENGU, SHIKIGAMI_TIME_MS / 1000, JUUBI_LEFT_AT_TENGU_MS);
        assertEquals(1, sent.size());
        assertEquals(blank(HOLD_TENGU_SUMMONED, false), blank(sent.get(0), false));
        assertSameEntries(HOLD_TENGU_SUMMONED, sent.get(0), 0);
    }

    @Test
    public void withNoShikigamiOutNothingIsHeld() {
        kanna.stopTimers();
        sent.clear();
        kanna.holdShikigami(JUUBI_TIME_SEC);
        assertTrue(sent.isEmpty());
        assertTrue(tsm.getOptions(IndieBuffTimeHold).isEmpty());
    }
}
