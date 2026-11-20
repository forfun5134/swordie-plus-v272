package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.life.mob.MobRequestResult;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Lotus's walk on phases 2 and 3: GMS v272 Quanah World Bosses 22:33:00-22:35:41. */
public class LotusWalkTest {

    @Test
    public void phasesTwoAndThreeComeOnTheirUpperPlatforms() {
        assertEquals(new Position(515, 97), LotusV265InstanceHelper.PHASE_2_SPAWN);
        assertEquals(new Position(515, 90), LotusV265InstanceHelper.PHASE_3_SPAWN);
    }

    @Test
    public void mobWzSpeedMinusTwentyWalksAboutEightyPixelsASecond() {
        // 22:33:01.131 left from 515, 22:33:02.238 turned at 428: 87 px in 1.107 s
        assertEquals(80, MoveOrderWalk.pxPerSecond(-20));
        assertEquals(100, MoveOrderWalk.pxPerSecond(0));
    }

    @Test
    public void theWalkFromAnOrderEndsWhereGmsTurnedIt() {
        // 22:33:01.131 left from 515, the next order 22:33:02.238 at 428
        assertTrue(Math.abs(BaldrixWalkTest.walk(515, MobRequestResult.MoveMode.LEFT, 1107, new ArrayList<>()) - 428) <= 3);
    }

    @Test
    public void phasesTwoAndThreeAreWalkedByTheServer() {
        LotusV265InstanceHelper helper = new LotusV265InstanceHelper();
        assertFalse(helper.walkedByServer(0));
        assertTrue(helper.walkedByServer(1));
        assertTrue(helper.walkedByServer(2));
    }

    @Test
    public void stopOrderMatchesGms() {
        // 22:33:06.198; GMS's byte before the direction is 1, the client reads it for move modes 100-199 only
        String gms = "E6C91000" + "00000000" + "CD838700" + "BB8BC600" + "00000000" + "00000000" + "93010000"
                + "61000000" + "01" + "0000803F" + "00000000";
        String ours = HexFormat.of().withUpperCase().formatHex(MobPool.requestResult(0x0010C9E6,
                MobRequestResult.moveOrder(8881101, 0x00C68BBB, MobRequestResult.MoveMode.STOP,
                        new Position(403, 97))).getData());
        assertEquals("4507" + gms.substring(0, 64) + "00" + gms.substring(66), ours);
    }
}
