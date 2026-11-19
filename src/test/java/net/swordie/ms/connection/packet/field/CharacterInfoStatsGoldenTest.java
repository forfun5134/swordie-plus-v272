package net.swordie.ms.connection.packet.field;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** CHARACTER_INFO's stat block and override block against GMS bytes (272 logs, 1111-night). */
public class CharacterInfoStatsGoldenTest {

    private static Char chr(int gender, int level, int job, int[] totals, int maxHp, int maxMp, int[] traitExps) {
        CharacterStat cs = new CharacterStat(false);
        cs.setGender(gender);
        cs.setLevel(level);
        cs.setStr(4);
        cs.setDex(4);
        cs.setInt(4);
        cs.setLuk(4);
        cs.setCharismaExp(traitExps[0]);
        cs.setInsightExp(traitExps[1]);
        cs.setWillExp(traitExps[2]);
        cs.setCraftExp(traitExps[3]);
        cs.setSenseExp(traitExps[4]);
        cs.setCharmExp(traitExps[5]);
        AvatarData avatar = mock(AvatarData.class);
        when(avatar.getCharacterStat()).thenReturn(cs);
        Char chr = mock(Char.class);
        when(chr.getAvatarData()).thenReturn(avatar);
        when(chr.getJob()).thenReturn((short) job);
        when(chr.getTotalStat(BaseStat.str)).thenReturn(totals[0]);
        when(chr.getTotalStat(BaseStat.dex)).thenReturn(totals[1]);
        when(chr.getTotalStat(BaseStat.inte)).thenReturn(totals[2]);
        when(chr.getTotalStat(BaseStat.luk)).thenReturn(totals[3]);
        when(chr.getMaxHP()).thenReturn(maxHp);
        when(chr.getMaxMP()).thenReturn(maxMp);
        return chr;
    }

    private static OutPacket encode(Char chr) {
        OutPacket out = new OutPacket();
        FieldPacket.encodeInfoStats(out, chr);
        return out;
    }

    /** 2026-11-11 2234 Channel 1 23:55:03.080: a level 260 Hero; AP STR 1318, the window gets the total 18856. */
    @Test
    public void heroShowsTotalStatsAndTraitLevels() {
        assertBytes("01040170000000A8490000C607000029040000D5030000000000005B580100CDAB00005B580100"
                        + "08000000000000000400000000000000000000001F0000000000000000000000"
                        + "000000000000F03F000000000000F03F00000000"
                        + "FFFF0300" + "00".repeat(38),
                encode(chr(1, 260, 112, new int[]{18856, 1990, 1065, 981}, 88155, 43981,
                        new int[]{632, 0, 134, 0, 0, 11870})));
    }

    /** 2026-11-11 2234 Channel 1 23:06:40.789: a level 81 Illium without trait EXP. */
    @Test
    public void illiumWithoutTraits() {
        assertBytes("0051006B3B00005B0000005B000000210200005B00000000000000AB16000068200000AB160000"
                        + "00".repeat(32)
                        + "000000000000F03F000000000000F03F00000000"
                        + "FFFF0300" + "00".repeat(38),
                encode(chr(0, 81, 15211, new int[]{91, 91, 545, 91}, 5803, 8296, new int[6])));
    }

    /** 2026-11-11 2356 Channel 1 00:20:59.217: a level 200 job 19212 character; Insight 11040 EXP is trait level 30. */
    @Test
    public void insightElevenThousandIsLevelThirty() {
        assertBytes("01C8000C4B00000B030000CA020000A1230000840700000000000070730000DFB2000070730000"
                        + "050000001E000000000000000000000000000000050000000000000000000000"
                        + "000000000000F03F000000000000F03F00000000"
                        + "FFFF0300" + "00".repeat(38),
                encode(chr(1, 200, 19212, new int[]{779, 714, 9121, 1924}, 29552, 45791,
                        new int[]{228, 11040, 6, 0, 0, 200})));
    }
}
