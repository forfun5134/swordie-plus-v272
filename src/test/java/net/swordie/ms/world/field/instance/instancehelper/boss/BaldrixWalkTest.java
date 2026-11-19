package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobMoveAction;
import net.swordie.ms.life.mob.MobRequestResult;
import net.swordie.ms.life.mob.MobRequestResult.MoveMode;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** Baldrix's phase 1 walk: GMS v272 End Bosses 18:48:15-18:52:00, Baldrix 8881601. */
public class BaldrixWalkTest {

    private static final int OBJECT_ID = 0x008F5FDB;
    private static final int CHAR_ID = 0x00CB60E8;
    private static final int FLOOR_Y = 18;
    private static final long TICK_MS = 250;
    private static final int TURN_MS = 3000;

    @Test
    public void leftOrderMatchesGms() {
        // 18:48:22.092; GMS's byte before the direction is 1, the client reads it for move modes 100-199 only
        String gms = "DB5F8F00" + "00000000" + "C1858700" + "E860CB00" + "00000000" + "01000000" + "69000000"
                + "12000000" + "01" + "0000803F" + "00000000";
        String ours = HexFormat.of().withUpperCase().formatHex(MobPool.requestResult(0x008F5FDB,
                MobRequestResult.moveOrder(8881601, 0x00CB60E8, MobRequestResult.MoveMode.LEFT,
                        new Position(105, 18))).getData());
        assertEquals("4407" + gms.substring(0, 64) + "00" + gms.substring(66), ours);
    }

    @Test
    public void mobWzSpeedMinusTwentyWalksAboutEightyPixelsASecond() {
        // 18:50:44.088 left from 510, 18:50:46.425 right from 409, 18:50:47.546 left from 498: 89 px in 1.121 s
        assertEquals(80, MoveOrderWalk.pxPerSecond(-20));
    }

    /**
     * From a move order, the server's spot at the next pattern start (the run start's server x, MOB_REQUEST_RESULT
     * type 14) as GMS had it: order time, mode, x, then the run start's time and server x.
     */
    @Test
    public void theWalkFromAnOrderEndsWhereGmsHadIt() {
        assertWalk(105, MoveMode.LEFT, 910, 31);   // 18:48:22.092 -> 18:48:23.002
        assertWalk(24, MoveMode.RIGHT, 1753, 163); // 18:48:24.356 -> 18:48:26.109
        assertWalk(0, MoveMode.LEFT, 984, -78);    // 18:50:16.182 -> 18:50:17.166
        assertWalk(-168, MoveMode.RIGHT, 836, -101); // 18:50:19.542 -> 18:50:20.378
        assertWalk(510, MoveMode.LEFT, 569, 463);  // 18:50:44.088 -> 18:50:44.657
    }

    @Test
    public void anOrderTurnsTheWalkingActionAsTheClientDoes() {
        assertEquals(MobMoveAction.MOVE.facing(true), walked(105, MoveMode.LEFT, 910, new ArrayList<>()).getMoveAction());
        assertEquals(MobMoveAction.MOVE.facing(false), walked(24, MoveMode.RIGHT, 1753, new ArrayList<>()).getMoveAction());
    }

    @Test
    public void onlyPhaseOneIsWalkedByTheServer() {
        BaldrixInstanceHelper helper = new BaldrixInstanceHelper();
        assertTrue(helper.walkedByServer(0));
        assertFalse(helper.walkedByServer(1));
        assertFalse(helper.walkedByServer(2));
    }

    private static void assertWalk(int fromX, MoveMode mode, long walkMs, int gmsX) {
        List<String> sent = new ArrayList<>();
        int x = walk(fromX, mode, walkMs, sent);
        assertEquals(1, sent.size());
        assertEquals(HexFormat.of().withUpperCase().formatHex(MobPool.requestResult(OBJECT_ID,
                MobRequestResult.moveOrder(8881601, CHAR_ID, mode, new Position(fromX, FLOOR_Y))).getData()), sent.get(0));
        assertTrue(fromX + " " + mode + " " + walkMs + " ms: " + x + ", GMS " + gmsX, Math.abs(x - gmsX) <= 3);
    }

    static int walk(int fromX, MoveMode mode, long walkMs, List<String> sent) {
        return walked(fromX, mode, walkMs, sent).getPosition().getX();
    }

    static Mob walked(int fromX, MoveMode mode, long walkMs, List<String> sent) {
        Mob body = new Mob(8881601);
        body.setObjectId(OBJECT_ID);
        body.getForcedMobStat().setSpeed(-20);
        body.setPosition(new Position(fromX, FLOOR_Y));
        Char target = mock(Char.class);
        when(target.getId()).thenReturn(CHAR_ID);
        Foothold floor = mock(Foothold.class);
        when(floor.getId()).thenReturn(1);
        Field field = mock(Field.class);
        when(field.findFootHoldBelow(any())).thenReturn(floor);
        when(field.spotAlong(eq(1), anyInt())).thenAnswer(call -> new double[]{call.<Integer>getArgument(1), FLOOR_Y});
        body.setField(field);
        when(field.getLifeToControllers()).thenReturn(Map.of(body, target));
        doAnswer(call -> sent.add(HexFormat.of().withUpperCase().formatHex(call.<OutPacket>getArgument(0).getData())))
                .when(field).broadcastPacket(any(OutPacket.class));
        MoveOrderWalk walk = new MoveOrderWalk();
        try (MockedStatic<Util> util = mockStatic(Util.class, CALLS_REAL_METHODS)) {
            util.when(() -> Util.getRandom(anyInt(), anyInt())).thenAnswer(call ->
                    call.<Integer>getArgument(0) > 0 ? TURN_MS : mode == MoveMode.LEFT ? 0 : 1);
            walk.tick(field, body, 0);
            walk.tick(field, body, TURN_MS);
            for (long t = TICK_MS; t < walkMs; t += TICK_MS) {
                walk.tick(field, body, TURN_MS + t);
            }
            walk.tick(field, body, TURN_MS + walkMs);
        }
        return body;
    }
}
