package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * SUMMONED_ATTACK as the v272 client sends it: the Variable Rect writer (Illium's Ex and Machina) puts the rect index
 * in front of the shared block, the other writers don't. Every packet ends with one int the server doesn't read.
 */
public class SummonedAttackDecodeTest {

    private static final int HEAD_BYTES = 8;
    private static final int CLOSING_INT = 4;
    private static final int ELDER_CRYSTAL = 152101000;
    private static final int MACHINA = 152101008;
    private static final int DEUS = 152121005;
    private static final int ARROW_PLATTER = 3111005;

    /** The v272 client of this server: the Variable Rect attack of Ex/Machina with no target, 96 bytes. */
    private static final String EX_MACHINA_NO_TARGET = "67 42 0F 00 FF FF FF FF 68 BD EC 05 88 E0 10 09 B1 03 11 09 "
            + "00 00 00 00 00 00 00 00 01 00 00 00 00 00 00 14 00 53 75 6D 6D 6F 6E 20 56 61 72 69 61 62 6C 65 20 52 "
            + "65 63 74 68 BD EC 05 00 00 00 00 00 0A 04 00 BA 02 4E 01 BA 02 4D 01 00 FF FF FF FF 00 00 00 00 00 00 "
            + "00 00 00 00 67 83 0A E4";

    /** gms-1121-friend-classes, Illium.txt 22:09:56.011: the Variable Rect attack with rect index 1, four hits. */
    private static final String EX_MACHINA_ONE_TARGET = "F1 63 06 00 FF FF FF FF 50 F4 38 08 88 E0 10 09 B1 03 11 09 "
            + "01 00 00 00 00 00 00 00 04 00 00 00 00 00 00 14 00 53 75 6D 6D 6F 6E 20 56 61 72 69 61 62 6C 65 20 52 "
            + "65 63 74 50 F4 38 08 00 00 00 00 00 0A 14 00 B6 00 94 00 02 00 93 00 00 FF FF FF FF 00 00 00 00 00 00 "
            + "00 00 00 00 48 D4 7A 00 DD 60 83 00 07 00 00 00 00 00 1A 00 00 00 11 DD 60 83 00 02 B4 FF 94 00 B4 FF "
            + "94 00 13 00 00 00 00 00 00 00 00 00 01 00 00 00 00 00 00 00 00 E9 8A 0F 00 00 00 00 00 65 E1 0E 00 00 "
            + "00 00 00 8C 99 0D 00 00 00 00 00 E0 46 07 00 00 00 00 00 00 00 00 00 00 01 A0 FF 45 00 C8 FF 9D 00 B4 "
            + "FF 71 00 00 00 00 00 00 00 00 00 00 00 DD 60 83 00 6D CA BD 2F 04 00 00 00 00 00 00 00 F0 0A 3A AA 01 "
            + "00 00 00 6C 4A 55 45 07 00 00 00 CC 78 1C 85 0D 00 00 00 95 97 A2 48 67 83 0A E4";

    /** gms-1121-friend-classes, Illium.txt 22:10:09.150: the Summon Storm attack of Machina, no rect index. */
    private static final String MACHINA_STORM = "0A 64 06 00 FF FF FF FF A4 27 39 08 90 E0 10 09 00 00 00 00 00 00 "
            + "00 00 08 01 00 00 00 00 00 0C 00 53 75 6D 6D 6F 6E 20 53 74 6F 72 6D A4 27 39 08 00 00 00 00 00 0B 11 "
            + "01 C4 00 DC FE 66 FF 52 FE 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 35 DC 7A 00 DF 60 83 00 07 00 "
            + "00 00 00 00 01 00 00 00 03 DF 60 83 00 01 B0 FF DC FE B5 FF DC FE 64 00 00 00 00 00 00 00 00 00 00 00 "
            + "00 00 00 00 00 00 00 C9 75 03 00 00 00 00 00 00 00 00 00 00 01 78 FF 3C FE 05 00 CB FE 8B FF 4C FE 00 "
            + "00 00 00 00 00 00 00 00 00 DF 60 83 00 6D CA BD 2F 03 00 00 00 00 00 00 00 E9 94 46 77 01 00 00 00 E9 "
            + "94 46 77 07 00 00 00 2A 2D 99 13 45 03 0E B4";

    /** gms-1121-friend-classes, Illium.txt 22:11:17.790: Deus attacks as a summon of its own, six hits. */
    private static final String DEUS_BASIC = "69 65 06 00 FF FF FF FF C4 33 3A 08 AD 2E 11 09 00 00 00 00 00 00 00 "
            + "00 1C 00 00 00 00 00 00 0C 00 53 75 6D 6D 6F 6E 20 42 61 73 69 63 C4 33 3A 08 00 00 00 00 00 0A 16 00 "
            + "50 00 80 FD 67 00 27 00 00 FF FF FF FF 00 00 00 00 00 00 00 00 00 00 C1 EB 7A 00 DD 60 83 00 07 00 00 "
            + "00 00 00 00 00 00 00 03 DD 60 83 00 01 62 FF 94 00 5E FF 94 00 04 00 00 00 A4 01 00 00 00 00 00 00 00 "
            + "00 00 00 00 00 00 39 1E 27 00 00 00 00 00 B2 15 2B 00 00 00 00 00 39 1E 27 00 00 00 00 00 F1 18 17 00 "
            + "00 00 00 00 56 06 14 00 00 00 00 00 BC E8 26 00 00 00 00 00 00 00 00 00 00 01 35 FF 44 00 7A FF 94 00 "
            + "5D FF 51 00 00 00 00 00 00 00 00 00 00 00 DD 60 83 00 6D CA BD 2F 05 00 00 00 00 00 00 00 F0 0A 3A AA "
            + "01 00 00 00 6C 4A 55 45 07 00 00 00 CC 78 1C 85 0D 00 00 00 95 97 A2 48 0E 00 00 00 35 D6 4C 57 4B C4 "
            + "05 5A";

    /** gms-1115-v272-bowmaster, 2026-11-15 1355 Channel 1.txt 15:01:56.062: the Summon Manual attack of a Bowmaster. */
    private static final String ARROW_PLATTER_MANUAL = "5B B2 75 00 FF FF FF FF 04 8E 4E 09 5D 78 2F 00 00 00 00 00 "
            + "00 00 00 00 1A 00 00 00 00 00 00 0D 00 53 75 6D 6D 6F 6E 20 4D 61 6E 75 61 6C 04 8E 4E 09 00 00 00 00 "
            + "00 0A 11 00 FB 00 02 00 B5 00 02 00 00 00 00 00 00 04 00 E0 6E 1F 00 00 00 00 00 87 55 28 05 5C 0F 96 "
            + "00 07 00 00 00 00 00 03 00 00 00 05 5C 0F 96 00 02 90 01 02 00 90 01 02 00 64 00 00 00 C2 01 00 00 00 "
            + "00 01 00 00 00 00 00 00 00 00 E3 32 19 00 00 00 00 00 00 00 00 00 00 01 51 01 7E FF D7 01 02 00 8F 01 "
            + "D0 FF 00 00 00 00 00 00 00 00 00 00 5C 0F 96 00 A8 F7 BD 01 01 00 00 00 01 00 00 00 1B 14 F0 44 9B F2 "
            + "4A 96";

    private static byte[] bytes(String hex) {
        String[] parts = hex.trim().split(" ");
        byte[] out = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return out;
    }

    private static AttackInfo decode(String hex) {
        InPacket inPacket = new InPacket(bytes(hex));
        inPacket.decodeArr(HEAD_BYTES);
        AttackInfo ai = new AttackInfo();
        ai.sui = new SkillUseInfo();
        AttackHandler.decodeSummonedAttack(inPacket, ai);
        assertEquals(CLOSING_INT, inPacket.getUnreadAmount());
        return ai;
    }

    @Test
    public void exMachinaWithoutATargetReadsToTheEnd() {
        AttackInfo ai = decode(EX_MACHINA_NO_TARGET);
        assertEquals(ELDER_CRYSTAL, ai.skillId);
        assertEquals(4, ai.hits);
        assertTrue(ai.mobAttackInfo.isEmpty());
    }

    @Test
    public void exMachinaReadsItsRectIndexAndItsHits() {
        AttackInfo ai = decode(EX_MACHINA_ONE_TARGET);
        assertEquals(ELDER_CRYSTAL, ai.skillId);
        assertEquals(1, ai.mobAttackInfo.size());
        MobAttackInfo mai = ai.mobAttackInfo.get(0);
        assertEquals(0x7AD448, mai.mobId);
        assertArrayEquals(new long[]{1018601, 975205, 891276, 476896}, mai.damages);
    }

    @Test
    public void machinasStormAttackHasNoRectIndex() {
        AttackInfo ai = decode(MACHINA_STORM);
        assertEquals(MACHINA, ai.skillId);
        assertEquals(1, ai.mobAttackInfo.size());
        assertEquals(0x7ADC35, ai.mobAttackInfo.get(0).mobId);
    }

    @Test
    public void deusAttacksAsASummon() {
        AttackInfo ai = decode(DEUS_BASIC);
        assertEquals(DEUS, ai.skillId);
        assertEquals(1, ai.mobAttackInfo.size());
        assertEquals(6, ai.mobAttackInfo.get(0).damages.length);
    }

    @Test
    public void anotherClassesSummonHasNoRectIndex() {
        AttackInfo ai = decode(ARROW_PLATTER_MANUAL);
        assertEquals(ARROW_PLATTER, ai.skillId);
        assertEquals(1, ai.mobAttackInfo.size());
        assertArrayEquals(new long[]{1651427}, ai.mobAttackInfo.get(0).damages);
    }
}
