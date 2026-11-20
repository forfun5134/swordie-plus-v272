package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.MobRequestResult;
import net.swordie.ms.life.mob.MobRequestResult.MoveMode;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * GMS answer to a MOB_REQUEST skill use, Qiongqi 8880900 using 274 level 2 (skill index 1, skillAfter 780):
 * First Adversary Kaling.txt 21:12:54.908 (request number 0x18), bodies as the 271 build sent them; the 272
 * readers 0x143770d10, 0x142347500 and 0x142348550 read the same fields.
 */
public class MobSkillRequestAnswerTest {

    private static final int QIONGQI = 0x00A3B9F4;

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    @Test
    public void skillDelayMatchesGms() {
        assertEquals("EA06" + "F4B9A300" + "0C030000" + "12010000" + "02000000" + "00000000" + "00000000" + "00000000",
                hex(MobPool.setSkillDelay(QIONGQI, 780, 274, 2, 0, List.of())));
    }

    @Test
    public void moveOrderMatchesGms() {
        assertEquals("4507" + "F4B9A300" + "00000000" + "04838700" + "29D40F00" + "00000000" + "01000000"
                        + "51040000" + "6A000000" + "00" + "0000803F" + "00000000",
                hex(MobPool.requestResult(QIONGQI, MobRequestResult.moveOrder(8880900, 0x000FD429, MoveMode.LEFT,
                        new Position(1105, 106)))));
    }

    @Test
    public void skillUseMatchesGms() {
        assertEquals("4507" + "F4B9A300" + "02000000" + "01000000" + "00" + "01" + "51040000" + "6A000000"
                        + "19000000",
                hex(MobPool.requestResult(QIONGQI, MobRequestResult.skillUse(1, false, true,
                        new Position(1105, 106), 0x18 + 1))));
    }

    @Test
    public void moveModeKeepsTheFacing() {
        assertEquals(1, MoveMode.facing(true).getVal());
        assertEquals(2, MoveMode.facing(false).getVal());
    }
}
