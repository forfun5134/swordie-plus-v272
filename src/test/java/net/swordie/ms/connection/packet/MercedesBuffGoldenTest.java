package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * Mercedes buff packets as GMS sends them. Blanked on both sides: the count of active stats and the third flag byte
 * at the end, the byte after the flags of a moving stat, and the random key plus elapsed time of an Indie entry.
 */
public class MercedesBuffGoldenTest {

    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int OPCODE_CHARS = 4;
    private static final int ANCIENT_WARDING = 23121004;
    private static final int IGNIS_ROAR = 23110004;
    private static final int ISHTAR_RING = 23121000;
    private static final int IRKALLAS_WRATH = 400031024;
    private static final int SPIRIT_OF_ELLUEL = 400031007;
    private static final int UNFADING_GLORY = 23141500;

    private static Option seconds(int n, int skillId, int sec) {
        return new Option(n, skillId, sec);
    }

    private static Option millis(int n, int skillId, int ms) {
        Option o = new Option(n, skillId, ms);
        o.setInMillis(true);
        return o;
    }

    private static void put(TemporaryStatManager tsm, CharacterTemporaryStat stat, Option o) {
        tsm.putCharacterStatValue(stat, o, true);
    }

    private static final int FLAG_CHARS_FROM_END = 26;
    private static final int INDIE_CLOCK_CHARS = 16;

    private static final int MOVING_CHARS = 2;
    private static final int INT_CHARS = 8;

    private static String blankCount(String hex) {
        return blankCount(hex, 0);
    }

    private static String blankCount(String hex, int movingChars) {
        int end = hex.length() - TERMINATOR_CHARS;
        String blanked = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        int flag = blanked.length() - FLAG_CHARS_FROM_END - movingChars;
        blanked = blanked.substring(0, flag) + "XX" + blanked.substring(flag + 2);
        if (movingChars > 0) {
            int moving = blanked.length() - TERMINATOR_CHARS - COUNT_CHARS - INT_CHARS - MOVING_CHARS;
            blanked = blanked.substring(0, moving) + "XX" + blanked.substring(moving + MOVING_CHARS);
        }
        return blanked;
    }

    private static String blankIndieClock(String hex, int skillId) {
        String skill = String.format("%08X", Integer.reverseBytes(skillId));
        return hex.replaceAll(skill + "([0-9A-F]{8})[0-9A-F]{" + INDIE_CLOCK_CHARS + "}", skill + "$1XXXXXXXXXXXXXXXX");
    }

    private static void assertSameStats(String expected, TemporaryStatManager tsm, int skillId) {
        assertEquals(blankCount(blankIndieClock(expected, skillId)), blankCount(blankIndieClock(body(tsm), skillId)));
    }

    private static void assertSameMovingStats(String expected, TemporaryStatManager tsm, int skillId) {
        assertEquals(blankCount(blankIndieClock(expected, skillId), MOVING_CHARS),
                blankCount(blankIndieClock(body(tsm), skillId), MOVING_CHARS));
    }

    private static String body(TemporaryStatManager tsm) {
        return PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "").substring(OPCODE_CHARS);
    }

    @Test
    public void ancientWardingCastMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        put(tsm, EMHP, seconds(1500, ANCIENT_WARDING, 240));
        put(tsm, DamR, seconds(0, ANCIENT_WARDING, 240));
        put(tsm, IndiePADR, seconds(30, ANCIENT_WARDING, 240));
        String expected = "00000000000100000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "20000800000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "DC056CCC600180A9030000006CCC6001"
                + "80A90300000000000000000000000000"
                + "000100000028000000010000006CCC60"
                + "011E00000022A82D500000000080A903"
                + "00000000000000000000000000000000"
                + "0000000000010101000000000003FFFF"
                + "FFFF";
        assertSameStats(expected, tsm, ANCIENT_WARDING);
    }

    @Test
    public void ignisRoarStackMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        put(tsm, AddAttackCount, millis(2, IGNIS_ROAR, 44999));
        put(tsm, IndieBooster, seconds(-1, IGNIS_ROAR, 45));
        String expected = "00800000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000800"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "020074A16001C7AF0000000000000000"

                + "00000000000000010000000F00000001"

                + "00000074A16001FFFFFFFF9A31FA4F00"

                + "000000C8AF0000000000000000000000"

                + "00000000000000000000000001010000"

                + "00000031FFFFFFFF";
        assertSameStats(expected, tsm, IGNIS_ROAR);
    }

    @Test
    public void unfadingGloryInvincibilityMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        put(tsm, IndieNotDamaged, millis(1, UNFADING_GLORY, 6580));
        String expected = "00000000000004000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000010000"

                + "0032000000010000007C1C6101010000"

                + "00FA54665000000000B4190000000000"

                + "00000000000000000000000000000000"

                + "0000010100000000000DFFFFFFFF";
        assertSameStats(expected, tsm, UNFADING_GLORY);
    }

    @Test
    public void spiritOfElluelCastStatsMatchGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option stack = millis(1, SPIRIT_OF_ELLUEL, 33000);
        stack.xOption = -10000;
        put(tsm, TempSecondaryStat, stack);
        put(tsm, IndieBuffIcon, millis(1, SPIRIT_OF_ELLUEL, 33000));
        String expected = "00000000000001000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000010000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "01001FFDD717E8800000000000000000"

                + "000000F0D8FFFF000000000100000030"

                + "000000010000001FFDD71701000000AE"

                + "F02E5000000000E88000000000000000"

                + "00000000000000000000000000000000"

                + "010100000000000FFFFFFFFF";
        assertSameStats(expected, tsm, SPIRIT_OF_ELLUEL);
    }

    @Test
    public void ishtarRingHoldMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option held = millis(1, ISHTAR_RING, 0);
        held.xOption = 1;
        put(tsm, KeyDownMoving, held);
        String expected = "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000100000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "010068CC600100000000000000000000"

                + "00000001000000000000000000000000"

                + "00000000010101C30000000003FFFFFF"

                + "FF";
        assertSameMovingStats(expected, tsm, ISHTAR_RING);
    }

    @Test
    public void irkallasWrathGuardMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        put(tsm, IndieBuffIcon, millis(1, IRKALLAS_WRATH, 4000));
        put(tsm, IndieDamReduceR, millis(50, IRKALLAS_WRATH, 5000));
        put(tsm, IndieAntiMagicShell, millis(1, IRKALLAS_WRATH, 5000));
        String expected = "00000000000011000004000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000000000"

                + "00000000000000000000000000030000"

                + "00300000000100000030FDD717010000"

                + "008237ED4F00000000A00F0000000000"

                + "00000000000000000000000000340000"

                + "000100000030FDD717320000008237ED"

                + "4F000000008813000000000000000000"

                + "0000000000000000004A000000010000"

                + "0030FDD717010000008237ED4F000000"

                + "00881300000000000000000000000000"

                + "00000000000000000000010100000000"

                + "0006FFFFFFFF";
        assertSameStats(expected, tsm, IRKALLAS_WRATH);
    }
}
