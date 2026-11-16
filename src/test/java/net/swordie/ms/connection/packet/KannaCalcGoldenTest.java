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
 * Kanna's Shikigami summon packets as GMS sends them: the icon and calc entry, Crimson Flame, then the Berserk
 * stacks. Blanked on both sides: the count of active stats, the third flag byte at the end, and the random key plus
 * elapsed time of an Indie entry.
 */
public class KannaCalcGoldenTest {

    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int FLAG_CHARS_FROM_END = 26;
    private static final int INDIE_CLOCK_CHARS = 16;
    private static final int HEXA_SUMMON_ONI = 42141003;
    private static final int CRIMSON_FLAME = 42100008;
    private static final int BERSERK = 42110007;
    private static final int ONI_TIME_MS = 55000;
    private static final int HEXA_SUMMON_TENGU = 42141013;
    private static final int HEXA_SUMMON_OROCHI = 42141019;
    private static final int SOL_HECATE = 500001005;
    private static final int RADIANT_FLAME = 500061069;
    private static final int RAIN_OF_DARKNESS = 42120021;
    private static final int RADIANT_FLAME_TIME_MS = 31000;
    private static final int SHIKIGAMI_TIME_MS = 25000;
    private static final int BERSERK_START_STACKS = 10;
    private static final int BERSERK_DECAYED_STACKS = 9;
    private static final int BERSERK_TIME_LEFT_MS = 22919;
    private static final int RADIANT_BERSERK_TIME_LEFT_MS = 39920;
    private static final int SOL_HECATE_TIME_MS = -56728;

    private static Option millis(int n, int skillId, int ms) {
        Option o = new Option(n, skillId, ms);
        o.setInMillis(true);
        return o;
    }

    private static void put(TemporaryStatManager tsm, CharacterTemporaryStat stat, Option o) {
        tsm.putCharacterStatValue(stat, o, true);
    }

    private static String blankCount(String hex) {
        int end = hex.length() - TERMINATOR_CHARS;
        String blanked = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        int flag = blanked.length() - FLAG_CHARS_FROM_END;
        return blanked.substring(0, flag) + "XX" + blanked.substring(flag + 2);
    }

    private static String blankIndieClock(String hex, int... skillIds) {
        for (int skillId : skillIds) {
            String skill = String.format("%08X", Integer.reverseBytes(skillId));
            hex = hex.replaceAll(skill + "([0-9A-F]{8})[0-9A-F]{" + INDIE_CLOCK_CHARS + "}", skill + "$1XXXXXXXXXXXXXXXX");
        }
        return hex;
    }

    private static void assertSameStats(String expected, TemporaryStatManager tsm, int... skillIds) {
        String actual = PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");
        assertEquals(blankCount(blankIndieClock(expected, skillIds)), blankCount(blankIndieClock(actual, skillIds)));
    }

    private static TemporaryStatManager newTsm() {
        return new TemporaryStatManager(mock(Char.class));
    }

    @Test
    public void oniSummonGivesIconAndCalcEntry() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieBuffIcon, millis(1, HEXA_SUMMON_ONI, ONI_TIME_MS));
        put(tsm, IndieCalcDamageStat, millis(1, HEXA_SUMMON_ONI, ONI_TIME_MS));
        assertSameStats("A5000000000000000100000000010000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000002"
                + "00000030000000010000004B05830201"
                + "0000009EE3691100000000D8D6000000"
                + "00000000000000000000000000000058"
                + "000000010000004B058302010000009E"
                + "E3691100000000D8D600000000000000"
                + "00000000000000000000000000000000"
                + "0101000000000004FFFFFFFF",
                tsm, HEXA_SUMMON_ONI);
    }

    @Test
    public void crimsonFlameIsAPacketOfItsOwn() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieNBDR, millis(60, CRIMSON_FLAME, ONI_TIME_MS - 1));
        assertSameStats("A5000000000000000000800000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000001"
                + "0000004700000001000000286582023C"
                + "0000009FE3691100000000D7D6000000"
                + "00000000000000000000000000000000"
                + "000000000101000000000005FFFFFFFF",
                tsm, CRIMSON_FLAME);
    }

    @Test
    public void berserkStartsAtTenStacks() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieCalcDamageStat, millis(1, HEXA_SUMMON_ONI, ONI_TIME_MS));
        put(tsm, IndieCalcDamageStat, millis(BERSERK_START_STACKS, BERSERK, ONI_TIME_MS - 1));
        assertSameStats("A5000000000000000000000000010000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000001"
                + "00000058000000020000004B05830201"
                + "0000009EE3691101000000D8D6000000"
                + "00000000000000000000000000000037"
                + "8C82020A0000009FE3691100000000D7"
                + "D6000000000000000000000000000000"
                + "00000000000000000101000000000006"
                + "FFFFFFFF",
                tsm, HEXA_SUMMON_ONI, BERSERK);
    }

    @Test
    public void berserkLosesAStackWithTheTimeLeft() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieCalcDamageStat, millis(1, HEXA_SUMMON_ONI, ONI_TIME_MS));
        put(tsm, IndieCalcDamageStat, millis(BERSERK_DECAYED_STACKS, BERSERK, BERSERK_TIME_LEFT_MS));
        assertSameStats("A5000000000000000000000000010000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000001"
                + "00000058000000020000004B05830201"
                + "000000E6726511517D0000D8D6000000"
                + "00000000000000000000000000000037"
                + "8C82020900000037F065110000000087"
                + "59000000000000000000000000000000"
                + "00000000000000000101000000000039"
                + "FFFFFFFF",
                tsm, HEXA_SUMMON_ONI, BERSERK);
    }

    @Test
    public void radiantFlameAddsItsIconAndCalcEntry() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieBuffIcon, millis(1, HEXA_SUMMON_ONI, ONI_TIME_MS));
        put(tsm, IndieBuffIcon, millis(1, RADIANT_FLAME, RADIANT_FLAME_TIME_MS));
        put(tsm, IndieBuffIcon, millis(1, HEXA_SUMMON_TENGU, SHIKIGAMI_TIME_MS));
        put(tsm, IndieBuffIcon, millis(1, SOL_HECATE, SOL_HECATE_TIME_MS));
        put(tsm, IndieBuffIcon, millis(1, HEXA_SUMMON_OROCHI, SHIKIGAMI_TIME_MS));
        put(tsm, IndieCalcDamageStat, millis(1, HEXA_SUMMON_ONI, ONI_TIME_MS));
        put(tsm, IndieCalcDamageStat, millis(1, RADIANT_FLAME, RADIANT_FLAME_TIME_MS));
        put(tsm, IndieCalcDamageStat, millis(BERSERK_START_STACKS, BERSERK, RADIANT_BERSERK_TIME_LEFT_MS));
        put(tsm, IndieCalcDamageStat, millis(1, RAIN_OF_DARKNESS, SHIKIGAMI_TIME_MS - 1));
        put(tsm, IndieCalcDamageStat, millis(1, HEXA_SUMMON_TENGU, SHIKIGAMI_TIME_MS));
        put(tsm, IndieCalcDamageStat, millis(1, HEXA_SUMMON_OROCHI, SHIKIGAMI_TIME_MS));
        assertSameStats("A5000000000000000100000000010000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000002"
                + "00000030000000050000004B05830201"
                + "0000006D2198117A3B0000D8D6000000"
                + "0000000000000000000000000000008D"
                + "53CE1D01000000E75C98110000000018"
                + "79000000000000000000000000000000"
                + "00000055058302010000007723981170"
                + "390000A8610000000000000000000000"
                + "00000000000000ED68CD1D0100000078"
                + "B494116FA803006822FFFF0000000000"
                + "00000000000000000000005B05830201"
                + "000000E525981102370000A861000000"
                + "00000000000000000000000000000058"
                + "000000060000004B058302010000006D"
                + "2198117A3B0000D8D600000000000000"
                + "00000000000000000000008D53CE1D01"
                + "000000E75C9811000000001879000000"
                + "00000000000000000000000000000037"
                + "8C82020A000000555C981192000000F0"
                + "9B000000000000000000000000000000"
                + "00000055B3820201000000782398116F"
                + "390000A7610000000000000000000000"
                + "00000000000000550583020100000077"
                + "23981170390000A86100000000000000"
                + "00000000000000000000005B05830201"
                + "000000E525981102370000A861000000"
                + "00000000000000000000000000000000"
                + "00000000010100000000001AFFFFFFFF",
                tsm, HEXA_SUMMON_ONI, RADIANT_FLAME, HEXA_SUMMON_TENGU, SOL_HECATE, HEXA_SUMMON_OROCHI, BERSERK,
                RAIN_OF_DARKNESS);
    }
}
