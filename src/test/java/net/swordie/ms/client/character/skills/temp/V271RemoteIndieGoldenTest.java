package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.jobs.shine.ErelLight;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.util.Util;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Another player's Indie stats against GMS v272 (gms-1111-v272-1111-night, gms-1112-v272-friend1112, -friend1112c):
 * REMOTE_SET_TEMPORARY_STAT byte for byte (Lethe, Kanna, Cadena, two V skills), the Indie section of USER_ENTER_FIELD
 * (Kanna, Hayato, Lethe, Ren) and REMOTE_RESET_TEMPORARY_STAT with and without the section. The options are put
 * oldest first, so the lists also follow the stat manager's GMS order.
 */
public class V271RemoteIndieGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final int CHAR_ID_BYTES = 4;
    private static final int BASE_SPEED = 100;
    private static final byte[] ENTER_SECTION_START = HexFormat.of().parseHex("0E0000002E000000");

    /** 2026-11-11 2234 Channel 1.txt 22:36:54.642, charId 13045777 speed 100 */
    private static final String LETHE_SET = "1110C700000000000000010000000000"
            + "00000000000000000000000000000000"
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
            + "0000003000000002000000883A730B01"
            + "000000E78DB603E7050000EAD2000000"
            + "000000000000000000000000000000E8"
            + "B3710B01000000CE93B603000000008B"
            + "E0000000000000000000000000000000"
            + "00000064000000";

    /** 2026-11-11 2356 Channel 1.txt 24:23:09.444, charId 13048728 speed 143 */
    private static final String KANNA_SET = "981BC700000000000000010000000000"
            + "00000000000000000000000000000000"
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
            + "00000030000000030000002BB782021E"
            + "000000A621180401000000A861000000"
            + "0000000000000000000000000000006B"
            + "E280020A000000C9201804DE000000D8"
            + "D6000000000000000000000000000000"
            + "00000019908202140000002D2118047A"
            + "000000A8610000000000000000000000"
            + "000000000000008F000000";

    /** Quanah World Bosses.txt 22:23:56.812, charId 13007669 speed 129 */
    private static final String CADENA_SET = "357BC600000000000000010000000000"
            + "00000000000000000000000000000000"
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
            + "000000300000000200000055DDC40402"
            + "000000CBC8830001000000FFFFFF7F00"
            + "000000000000000000000000000000D5"
            + "B6D2030100000041F482008BD4000000"
            + "00000000000000000000000000000000"
            + "00000081000000";

    /** Events.txt 19:04:20.161, charId 12501800 speed 158 */
    private static final String MAGE_V_SET = "28C3BE00000000000000010000000000"
            + "00000000000000000000000000000000"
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
            + "000000300000000100000037D6D71701"
            + "00000011AFE30701000000409C000000"
            + "0000000000000000000000000000009E"
            + "000000";

    /** 2026-11-11 2234 Channel 1.txt 22:41:13.054, charId 13038036 speed 142 */
    private static final String WARRIOR_V_SET = "D4F1C600000000000000010000000000"
            + "00000000000000000000000000000000"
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
            + "0000003000000001000000F9AED71701"
            + "0000005385BA03000000001F4E000000"
            + "0000000000000000000000000000008E"
            + "000000";

    /** 2026-11-11 2234 Channel 1.txt 22:38:38.068 */
    private static final String KANNA_ENTER = "0E0000002E0000000000000030000000"
            + "010000006BE280020A000000E40FB803"
            + "C6170000D8D600000000000000000000"
            + "00000000000000003200000000000000"
            + "33000000000000003500000000000000"
            + "39000000000000003A00000000000000"
            + "45000000000000004600000000000000"
            + "4700000001000000286582023C000000"
            + "E40FB803C6170000D8D6000000000000"
            + "00000000000000000000000048000000"
            + "000000004A0000000000000053000000"
            + "000000005400000000000000";

    /** 2026-11-11 2234 Channel 1.txt 23:22:00.674 */
    private static final String HAYATO_ENTER = "0E0000002E0000000000000030000000"
            + "00000000320000000000000033000000"
            + "00000000350000000000000039000000"
            + "000000003A0000000000000045000000"
            + "00000000460000000000000047000000"
            + "0000000048000000000000004A000000"
            + "00000000530000000000000054000000"
            + "01000000E5227302660FC7006408DF03"
            + "9ED50000704301000000000000000000"
            + "0000000000000000";

    /** Quanah World Bosses.txt 22:03:50.129 */
    private static final String LETHE_ENTER = "0E0000002E0000000000000030000000"
            + "030000009861730B0100000081097100"
            + "AA55000057B300000000000000000000"
            + "0000000000000000883A730B01000000"
            + "81097100AA5500008EB5000000000000"
            + "00000000000000000000000055DDC404"
            + "0200000090B65F009BA81100FFFFFF7F"
            + "00000000000000000000000000000000"
            + "32000000000000003300000000000000"
            + "35000000000000003900000000000000"
            + "3A00000001000000E5E7C4040A000000"
            + "45457100E6190000FFFFFF7F00000000"
            + "00000000000000000000000045000000"
            + "00000000460000000000000047000000"
            + "0000000048000000000000004A000000"
            + "00000000530000000000000054000000"
            + "00000000";

    /** 272 End Bosses.txt 18:50:10.617 */
    private static final String REN_ENTER = "0E0000002E0000000000000030000000"
            + "01000000FED29A09010000005FB8D607"
            + "32000000307500000000000000000000"
            + "00000000000000003200000001000000"
            + "FED29A090100000061B8D60730000000"
            + "04060000000000000000000000000000"
            + "00000000330000000000000035000000"
            + "0000000039000000000000003A000000"
            + "00000000450000000000000046000000"
            + "00000000470000000000000048000000"
            + "000000004A0000000000000053000000"
            + "000000005400000000000000";

    /** 2026-11-11 2356 Channel 1.txt 24:23:17.061, removed [48] */
    private static final String LETHE_RESET = "00000000000001000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "010000003000000003000000D388730B"
            + "0100000098F01704E34E0000204E0000"
            + "00000000000000000000000000000000"
            + "9861730B01000000B2EF1704C94F0000"
            + "204E0000000000000000000000000000"
            + "00000000B3D6D7170E000000CFF01704"
            + "AC4E0000307500000000000000000000"
            + "04000000B0D6D71711000000B1D6D717"
            + "0A000000B2D6D7170C000000B7D6D717"
            + "060000000000000001";

    /** 2026-11-11 2356 Channel 1.txt 24:40:16.644, removed [38, 44, 84] */
    private static final String NOT_SHOWN_RESET = "00000000401000000000100000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "0300000026000000000000002C000000"
            + "00000000540000000000000001";

    /** Quanah World Bosses.txt 22:22:51.846, removed [0, 31, 335, 440, 441] */
    private static final String NO_SECTION_RESET = "01000080000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000080000000000000"
            + "00000000000000030000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "01";

    /** 2026-11-11 2356 Channel 1.txt 24:22:56.866: Lethe, Dominus: Fel Tempest put (its set skips the effect). */
    private static final String FEL_TEMPEST_SET = "F0FAC600000000000000010000000000"
            + "00000000000000000000000000000000"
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
            + "0000003000000003000000D388730B01"
            + "00000098F0170400000000204E000000"
            + "00000000000000000000000000000098"
            + "61730B01000000B2EF1704E600000020"
            + "4E000000000000000000000000000000"
            + "000000883A730B01000000EFEE1704A9"
            + "010000204E0000000000000000000000"
            + "000000000000007E000001";

    /** 2026-11-11 2356 Channel 1.txt 24:22:56.958: Lethe, Chains of Command put. */
    private static final String CHAINS_OF_COMMAND_SET = "F0FAC600000000000000010000000000"
            + "00000000000000000000000000000000"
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
            + "0000003000000004000000D388730B01"
            + "00000098F0170437000000204E000000"
            + "00000000000000000000000000000098"
            + "61730B01000000B2EF17041D01000020"
            + "4E000000000000000000000000000000"
            + "000000883A730B01000000EFEE1704E0"
            + "010000204E0000000000000000000000"
            + "00000000000000B3D6D7170E000000CF"
            + "F0170400000000307500000000000000"
            + "00000004000000B0D6D71711000000B1"
            + "D6D7170A000000B2D6D7170C000000B7"
            + "D6D71706000000000000007E000001";

    /** 2026-11-11 2234 Channel 1.txt 23:55:05.379: Erel Light, Light's Blessing shield. */
    private static final String LIGHTS_BLESSING_SET = "96ABC600000000000000000020000000"
            + "00000000000000000000000000000000"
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
            + "0000004500000001000000F8AFCB0A25"
            + "500000B126FE03000000001027000000"
            + "00000002000000010000000000000002"
            + "00000096ABC600000000000000000094"
            + "000000";

    /** The server time of the packet being built: GMS sends an entry's start as its key, so key + elapsed. */
    private static int packetTime;

    private static Option opt(int n, int skillId, int key, int elapsed, int term) {
        Option o = new Option(n, skillId, term);
        o.setInMillis(true);
        o.tStart = key;
        packetTime = key + elapsed;
        return o;
    }

    private static Option withValue(Option o, int key, int value) {
        o.indieValues2.put(key, value);
        return o;
    }

    private static TemporaryStatManager tsm(int speed) {
        Char chr = mock(Char.class);
        when(chr.getTotalStat(BaseStat.speed)).thenReturn(speed - BASE_SPEED);
        return new TemporaryStatManager(chr);
    }

    private static void put(TemporaryStatManager tsm, CharacterTemporaryStat cts, Option... options) {
        for (Option o : options) {
            tsm.putCharacterStatValue(cts, o, true);
        }
    }

    private static void removed(TemporaryStatManager tsm, CharacterTemporaryStat... stats) {
        for (CharacterTemporaryStat cts : stats) {
            tsm.getRemovedStats().put(cts, List.of(new Option()));
        }
    }

    private static String hex(byte[] data, int from, int to) {
        return HexFormat.of().withUpperCase().formatHex(Arrays.copyOfRange(data, from, to));
    }

    private static String atNow(Supplier<String> s) {
        try (MockedStatic<Util> util = mockStatic(Util.class, CALLS_REAL_METHODS)) {
            util.when(Util::getCurrentTime).thenAnswer(i -> packetTime);
            return s.get();
        }
    }

    private static void assertSet(String gms, int charId, int speed, Consumer<TemporaryStatManager> puts) {
        assertEquals(gms, atNow(() -> {
            TemporaryStatManager tsm = tsm(speed);
            puts.accept(tsm);
            byte[] data = UserRemote.setTemporaryStat(charId, tsm, (short) 0).getData();
            return hex(data, OPCODE_BYTES, data.length);
        }));
    }

    private static void assertEnterSection(String gms, Consumer<TemporaryStatManager> puts) {
        assertEquals(gms, atNow(() -> {
            TemporaryStatManager tsm = tsm(BASE_SPEED);
            puts.accept(tsm);
            OutPacket out = new OutPacket(0);
            V271RemoteStats.encodeEnter(out, tsm, tsm.getCurrentStats());
            byte[] data = out.getData();
            for (int i = 0; i + ENTER_SECTION_START.length <= data.length; i++) {
                if (Arrays.equals(data, i, i + ENTER_SECTION_START.length, ENTER_SECTION_START, 0,
                        ENTER_SECTION_START.length)) {
                    return hex(data, i, Math.min(data.length, i + gms.length() / 2));
                }
            }
            return "no Indie section";
        }));
    }

    private static void assertReset(String gms, Consumer<TemporaryStatManager> state) {
        assertEquals(gms, atNow(() -> {
            TemporaryStatManager tsm = tsm(BASE_SPEED);
            state.accept(tsm);
            assertTrue(V271RemoteStats.hasRemoved(tsm));
            byte[] data = UserRemote.resetTemporaryStat(0, tsm).getData();
            return hex(data, OPCODE_BYTES + CHAR_ID_BYTES, data.length);
        }));
    }

    @Test
    public void letheVassalIcons() {
        assertSet(LETHE_SET, 13045777, 100, tsm -> put(tsm, IndieBuffIcon,
                opt(1, 192101000, 62295527, 1511, 53994), opt(1, 192001000, 62297038, 0, 57483)));
    }

    @Test
    public void kannaIconsListedByBucket() {
        assertSet(KANNA_SET, 13048728, 143, tsm -> put(tsm, IndieBuffIcon, opt(10, 42001003, 68690121, 222, 55000),
                opt(20, 42111001, 68690221, 122, 25000), opt(30, 42121003, 68690342, 1, 25000)));
    }

    @Test
    public void cadenaIconWithoutTermAndTheLinkIcon() {
        assertSet(CADENA_SET, 13007669, 129, tsm -> put(tsm, IndieBuffIcon, opt(1, 64141013, 8582209, 54411, 0),
                opt(2, 80010581, 8636619, 1, Integer.MAX_VALUE)));
    }

    @Test
    public void fifthJobSkillIcons() {
        assertSet(MAGE_V_SET, 12501800, 158, tsm -> put(tsm, IndieBuffIcon, opt(1, 400021047, 132362001, 1, 40000)));
        assertSet(WARRIOR_V_SET, 13038036, 142, tsm -> put(tsm, IndieBuffIcon, opt(1, 400011001, 62555475, 0, 19999)));
    }

    @Test
    public void aSetSendsNoIndieStatTheClientDoesNotShow() {
        assertSet(WARRIOR_V_SET, 13038036, 142, tsm -> {
            put(tsm, IndieBuffIcon, opt(1, 400011001, 62555475, 0, 19999));
            put(tsm, IndieDamR, opt(20, 400011001, 62555475, 0, 19999));
        });
    }

    @Test
    public void enterListsAllFourteenShownStats() {
        assertEnterSection(KANNA_ENTER, tsm -> {
            put(tsm, IndieBuffIcon, opt(10, 42001003, 62394340, 6086, 55000));
            put(tsm, IndieNBDR, opt(60, 42100008, 62394340, 6086, 55000));
        });
        assertEnterSection(HAYATO_ENTER,
                tsm -> put(tsm, IndieLoopEffect, opt(13045606, 41100005, 64948324, 54686, 82800)));
        assertEnterSection(LETHE_ENTER, tsm -> {
            put(tsm, IndieBuffIcon, opt(2, 80010581, 6272656, 1157275, Integer.MAX_VALUE),
                    opt(1, 192111000, 7408001, 21930, 45911), opt(1, 192101000, 7408001, 21930, 46478));
            put(tsm, IndieHitDamageInclHPR, opt(10, 80013285, 7423301, 6630, Integer.MAX_VALUE));
            put(tsm, IndieDamR, opt(20, 192101000, 7408001, 21930, 46478));
        });
        assertEnterSection(REN_ENTER, tsm -> {
            put(tsm, IndieBuffIcon, opt(1, 161141502, 131512415, 50, 30000));
            put(tsm, IndieNotDamaged, opt(1, 161141502, 131512417, 48, 1540));
        });
    }

    @Test
    public void resetListsTheIconsLeft() {
        assertReset(LETHE_RESET, tsm -> {
            put(tsm, IndieBuffIcon, opt(1, 192111000, 68677554, 20425, 20000), opt(1, 192121043, 68677784, 20195, 20000),
                    withValue(withValue(withValue(withValue(opt(14, 400021171, 68677839, 20140, 30000),
                            400021168, 17), 400021169, 10), 400021170, 12), 400021175, 6));
            removed(tsm, IndieBuffIcon);
        });
    }

    @Test
    public void resetListsEveryRemovedIndieStatWhenOneIsShown() {
        assertReset(NOT_SHOWN_RESET, tsm -> removed(tsm, IndieIgnoreMobpdpR, IndiePMdR, IndieLoopEffect));
    }

    @Test
    public void resetHasNoIndieSectionWithoutAShownStat() {
        assertReset(NO_SECTION_RESET, tsm -> removed(tsm, IndiePAD, IndieCr, Stance, AsrR, TerR));
    }

    @Test
    public void anIndieStatTheClientDoesNotShowSendsNoResetAlone() {
        TemporaryStatManager tsm = tsm(BASE_SPEED);
        removed(tsm, IndiePartyDrop);
        assertFalse(V271RemoteStats.hasRemoved(tsm));
    }

    @Test
    public void aPutThatSkipsTheEffectFlagsTheRemoteSetToo() {
        assertSet(FEL_TEMPEST_SET, 13040368, 126, tsm -> {
            put(tsm, IndieBuffIcon, opt(1, 192101000, 68677359, 425, 20000), opt(1, 192111000, 68677554, 230, 20000));
            tsm.clearNewStats();
            put(tsm, IndieBuffIcon, opt(1, 192121043, 68677784, 0, 20000));
        });
        assertSet(CHAINS_OF_COMMAND_SET, 13040368, 126, tsm -> {
            put(tsm, IndieBuffIcon, opt(1, 192101000, 68677359, 480, 20000), opt(1, 192111000, 68677554, 285, 20000),
                    opt(1, 192121043, 68677784, 55, 20000));
            tsm.clearNewStats();
            put(tsm, IndieBuffIcon, withValue(withValue(withValue(withValue(opt(14, 400021171, 68677839, 0, 30000),
                    400021168, 17), 400021169, 10), 400021170, 12), 400021175, 6));
            put(tsm, IndieDamR, opt(9, 400021171, 68677839, 0, 30000));
            put(tsm, DemonMageChainCommand, opt(1, 400021171, 68677839, 0, 30000));
        });
    }

    /** Light's Blessing as ErelLight builds it: 30% of a 68,390 max HP for 10 s (Skill.wz x and y). */
    private static Option lightsBlessing() {
        Option o = ErelLight.lightsBlessingShield(13020054, 68390, 30, 10);
        o.tStart = 66987697;
        packetTime = o.tStart;
        return o;
    }

    @Test
    public void aShieldCarriesItsFirstValueMap() {
        assertSet(LIGHTS_BLESSING_SET, 13020054, 148, tsm -> put(tsm, IndieProtectiveShield, lightsBlessing()));
    }

    @Test
    public void theOwnersSetListsTheShieldTheSameWay() {
        String entry = LIGHTS_BLESSING_SET.substring(LIGHTS_BLESSING_SET.indexOf("4500000001000000"),
                LIGHTS_BLESSING_SET.length() - "94000000".length());
        String local = atNow(() -> {
            TemporaryStatManager tsm = tsm(BASE_SPEED);
            put(tsm, IndieProtectiveShield, lightsBlessing());
            byte[] data = WvsContext.temporaryStatSet(tsm).getData();
            return hex(data, 0, data.length);
        });
        assertTrue(local, local.contains(entry));
    }
}
