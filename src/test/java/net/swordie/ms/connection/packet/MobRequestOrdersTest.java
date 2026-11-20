package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.MobRequestResult;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.HexFormat;

import static org.junit.Assert.assertEquals;

/**
 * GMS orders to Qiongqi 8880900 (object 0x139657E5) in Bosses 20261023.txt, bodies as the 271 build sent them; the
 * 272 readers 0x142347a50 (attack), 0x142349190 (skill move) and 0x142349f20 (skill move end) read the same fields.
 */
public class MobRequestOrdersTest {

    private static final int QIONGQI = 0x139657E5;

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    @Test
    public void attackFacingRightMatchesGms() {
        // 17:19:03.037, answering request number 0
        assertEquals("4507" + "E5579613" + "01000000" + "0F000000" + "00000000" + "0000000000000000" + "01020000"
                        + "6A000000" + "01000000",
                hex(MobPool.requestResult(QIONGQI, MobRequestResult.attack(15, false, new Position(513, 106), 1))));
    }

    @Test
    public void attackFacingLeftMatchesGms() {
        // 17:19:08.889, answering request number 2
        assertEquals("4507" + "E5579613" + "01000000" + "0E000000" + "01000000" + "0000000000000000" + "A8020000"
                        + "6A000000" + "03000000",
                hex(MobPool.requestResult(QIONGQI, MobRequestResult.attack(14, true, new Position(680, 106), 3))));
    }

    @Test
    public void skillMoveMatchesGms() {
        // 17:19:20.419, 274 level 2 after the use answer with request number 4
        assertEquals("4507" + "E5579613" + "06000000" + "05000000" + "12010000" + "02000000" + "52FEFFFF"
                        + "2CFFFFFF",
                hex(MobPool.requestResult(QIONGQI, MobRequestResult.skillMove(5, 274, 2, new Position(-430, -212)))));
    }

    @Test
    public void skillMoveEndMatchesGms() {
        // 17:19:24.063, answering the arrival report 17:19:23.997
        assertEquals("4507" + "E5579613" + "16000000" + "34000000" + "52FEFFFF" + "2CFFFFFF",
                hex(MobPool.requestResult(QIONGQI, MobRequestResult.skillMoveEnd(52, new Position(-430, -212)))));
    }
}
