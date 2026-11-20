package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.MonsterParkResult;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.constants.ServerFeatures.Feature.MONSTER_PARK_UNLIMITED;

/** MONSTER_PARK_RESULT: the Monster Park and Extreme windows and the answer to Enter. */
public class MonsterParkGoldenTest {
    private static final String LIMITED_GATE_1 = "1B0B 01000000 01000000 01000000 02000000 0E000000 07000000 9D103D00 BE235000 00000000 0A000000 01000000 00000000 12004175 746F2053 65637572 69747920 41726561 07004D61 67617469 61690000 00720000 00000000 00010000 00010000 0011004D 6F737379 20547265 6520466F 72657374 0A004569 6C6E466F 72657374 73000000 7C000000 00000000 01000000 02000000 15005365 63726574 20506972 61746520 48696465 6F757409 00576869 74654865 72627D00 00008600 00000000 00000100 00000300 00001700 4F746865 72776F72 6C642042 6174746C 6567726F 756E6408 0068656C 69736975 6D870000 00900000 00000000 00010000 00040000 001B0044 616E6765 726F7573 6C792049 736F6C61 74656420 466F7265 73740600 4C656166 72658C00 00009500 00000000 00000100 00000500 00001100 436C616E 64657374 696E6520 5275696E 730C0047 6F6C6454 656D706C 65544896 0000009F 00000000 00000001 00000006 0000000B 00527569 6E656420 43697479 07006E65 6F436974 79A00000 00A90000 00000000 00010000 00070000 00140046 6F726573 74206F66 20446561 64205472 6565730D 00456C4E 61746844 756E6765 6F6EAA00 0000B300 00000000 00000100 00000800 00001500 4E657374 206F6620 61204465 61642044 7261676F 6E06004C 65616672 65B40000 00BD0000 00000000 00010000 00090000 0011004B 6E696768 74205374 726F6E67 686F6C64 0F006465 73747275 6374696F 6E546F77 6EBE0000 00C70000 00000000 00";
    private static final String UNLIMITED_GATE_1 = "1B0B 01000000 01000000 01000000 FFFFFF7F FFFFFF7F FFFFFF7F 9D103D00 BE235000 00000000 0A000000 01000000 00000000 12004175 746F2053 65637572 69747920 41726561 07004D61 67617469 61690000 00720000 00000000 00010000 00010000 0011004D 6F737379 20547265 6520466F 72657374 0A004569 6C6E466F 72657374 73000000 7C000000 00000000 01000000 02000000 15005365 63726574 20506972 61746520 48696465 6F757409 00576869 74654865 72627D00 00008600 00000000 00000100 00000300 00001700 4F746865 72776F72 6C642042 6174746C 6567726F 756E6408 0068656C 69736975 6D870000 00900000 00000000 00010000 00040000 001B0044 616E6765 726F7573 6C792049 736F6C61 74656420 466F7265 73740600 4C656166 72658C00 00009500 00000000 00000100 00000500 00001100 436C616E 64657374 696E6520 5275696E 730C0047 6F6C6454 656D706C 65544896 0000009F 00000000 00000001 00000006 0000000B 00527569 6E656420 43697479 07006E65 6F436974 79A00000 00A90000 00000000 00010000 00070000 00140046 6F726573 74206F66 20446561 64205472 6565730D 00456C4E 61746844 756E6765 6F6EAA00 0000B300 00000000 00000100 00000800 00001500 4E657374 206F6620 61204465 61642044 7261676F 6E06004C 65616672 65B40000 00BD0000 00000000 00010000 00090000 0011004B 6E696768 74205374 726F6E67 686F6C64 0F006465 73747275 6374696F 6E546F77 6EBE0000 00C70000 00000000 00";

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void results() {
        // after the gate: the world free allowance (2), world clear limit (14) and character clear limit (7) the v271
        // selector shows (reader 0x1426CF440); the counters go out as quest-ex records (MonsterPark.openWindow)
        assertBytes(LIMITED_GATE_1, ContentPacket.monsterParkWindow(1));
        assertBytes("1B0B 01000000 02000000", ContentPacket.monsterParkResult(MonsterParkResult.extremeWindow()));
        assertBytes("1B0B 02000000 01000000 0000", ContentPacket.monsterParkResult(MonsterParkResult.entered()));
        assertBytes("1B0B 02000000 00000000 03004E6F 2E", ContentPacket.monsterParkResult(MonsterParkResult.refused("No.")));
    }

    @Test
    public void extreme() {
        List<ContentPacket.ExtremeHunt> hunt = List.of(new ContentPacket.ExtremeHunt(0x958F1D, 0, 50), new ContentPacket.ExtremeHunt(0x958F1F, 0, 50),
                new ContentPacket.ExtremeHunt(0x958F21, 0, 50), new ContentPacket.ExtremeHunt(0x958F23, 0, 50));
        assertBytes("400A 04000000 1D8F9500 00000000 32000000 1D8F9500 1F8F9500 00000000 32000000 1F8F9500 218F9500 00000000 32000000 218F9500 238F9500 00000000 32000000 238F9500 02000000", ContentPacket.monsterParkExtremeReset(hunt));
        assertBytes("3F0A 08070000 04000000 1D8F9500 00000000 32000000 1D8F9500 1F8F9500 00000000 32000000 1F8F9500 218F9500 00000000 32000000 218F9500 238F9500 00000000 32000000 238F9500 02000000 B80B0000 06060000 35F8FFFF FCFFFFFF 0F000000 D0000000 F8000000", ContentPacket.monsterParkExtremeStart(1800, hunt, 3000, 1542, -1995, -4, 15, 208, 248));
        assertBytes("410A 1D8F9500 05000000 32000000 1D8F9500", ContentPacket.monsterParkExtremeHunt(0x958F1D, 5, 50));
    }

    /** GMS bytes, 271.5 logs with the v272 opcodes: Dailies Weeklies Monster Park.txt 00:16:35-00:16:43, 00:19:41. */
    @Test
    public void extremeAltarAndBoss() {
        assertBytes("430A 55000000 01000000", ContentPacket.monsterParkExtremeAltar(0x55, 1));
        assertBytes("430A 56000000 02000000", ContentPacket.monsterParkExtremeAltar(0x56, 2));
        assertBytes("430A 57000000 00000000", ContentPacket.monsterParkExtremeAltar(0x57, 0));
        // the int after the time is zeroed here: GMS sent 1C000000 (28), what it counts is unknown
        assertBytes("420A 01000000 04000000 E09D3A52115ADD01 00000000 E8030000 30750000",
                ContentPacket.monsterParkExtremeBoss(1, 4, ftMillis("E09D3A52115ADD01"), 1000, 30000));
        assertBytes("420A 02000000 04000000 509F97CE115ADD01 00000000 C7030000 60EA0000",
                ContentPacket.monsterParkExtremeBoss(2, 4, ftMillis("509F97CE115ADD01"), 967, 60000));
    }

    private static long ftMillis(String le) {
        long ft = 0;
        for (int i = 7; i >= 0; i--) {
            ft = (ft << 8) | Integer.parseInt(le.substring(i * 2, i * 2 + 2), 16);
        }
        return FileTime.fromClientFileTime(ft);
    }

    /** The window's limits are the character's world's: none with monster_park_unlimited, else the official ones. */
    @Test
    public void windowLimitsFollowTheCharactersWorld() {
        Char limited = character(WorldId.Bera);
        Char unlimited = character(WorldId.Kronos);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(MONSTER_PARK_UNLIMITED, false));
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of(MONSTER_PARK_UNLIMITED, true));

        assertBytes(LIMITED_GATE_1, ContentPacket.monsterParkWindow(limited, 1));
        assertBytes(UNLIMITED_GATE_1, ContentPacket.monsterParkWindow(unlimited, 1));
    }

    private static Char character(WorldId world) {
        Account account = new Account(0, world.getVal());
        Char chr = new Char();
        chr.setAccount(account);
        return chr;
    }
}
