package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;

/** FIELD_SET_EVENT against GMS v272 First Adversary Easy (272 End Bosses.txt). */
public class BossFieldSetInfoPacketGoldenTest {

    private static final int GMS_CHAR = 0x00CB60E8;

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData()).substring(4);
    }

    @Test
    public void endMatchesGmsV272() {
        // 18:38:31.502, phase 2 start
        assertEquals("030000000003000000000000000100000006000000" + "00", hex(BossFieldSetInfoPacket.end()));
    }

    @Test
    public void timerTickMatchesGmsV272() {
        // 18:36:15.201
        assertEquals("19000000F4010000070077656174686572", hex(BossFieldSetInfoPacket.timerTick(500, "weather")));
    }

    @Test
    public void levelEffectMatchesGmsV272() {
        // 18:36:24.757 LeveDec; GMS bytes 104-111 (a per-packet value) sent as 0
        String gms = "0400000007004C657665446563000000000100000000000000010000002D04000000000000E860CB0002000000"
                + "000000002B00426F73734669727374416476657273617279"
                + "2E696D672F636F6D6D6F6E2F47617567654566666563742F310B000000E7030000E8BC140000000000"
                + "0000000000000000"
                + "000000000000000000000000000000000000000004000000";
        assertEquals(gms, hex(BossFieldSetInfoPacket.levelEffect("LeveDec", 1, GMS_CHAR)));
        assertEquals(142, BossFieldSetInfoPacket.levelEffect("LeveDec", 1, GMS_CHAR).getData().length - 2);
    }
}
