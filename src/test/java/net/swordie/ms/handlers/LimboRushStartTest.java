package net.swordie.ms.handlers;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.MobPatternHandler.RunObjects;
import net.swordie.ms.handlers.MobPatternHandler.RunTarget;
import net.swordie.ms.handlers.PatternHotfixHandler.Rush;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Specter A's charges (PatternSystem 1010 001 backward, 002 forward; SkillData/rush distance 280) against GMS v272
 * End Bosses.txt (gms-1112-v272-friend1112), Limbo Normal phase 1, map 410009100.
 */
public class LimboRushStartTest {

    private static final int SPECTER_A = 8881300;
    private static final int OBJECT_ID = 0x008EED65;
    private static final int CHAR_ID = 0x00CB60E8;
    private static final int BACKWARD_RUSH = 101000001;
    private static final int FORWARD_RUSH = 101000002;
    private static final Rush BACK = new Rush(Rush.BACKWARD, 280);
    private static final Rush FORTH = new Rush(Rush.FORWARD, 280);
    private static final int RUN_DATA_AFTER_TARGET = 176 - 12;

    private static Field limboFloor() {
        List<Foothold> floor = List.of(
                new Foothold(75, 5, 3, -1262, 3, -1032, 3, 73, 0, 0),
                new Foothold(73, 5, 3, -1032, 3, -802, 3, 67, 75, 0),
                new Foothold(67, 5, 3, -802, 3, -572, 3, 68, 73, 0),
                new Foothold(68, 5, 3, -572, 3, -343, 3, 65, 67, 0),
                new Foothold(65, 5, 3, -343, 3, -113, 3, 71, 68, 0),
                new Foothold(71, 5, 3, -113, 3, 116, 3, 70, 65, 0),
                new Foothold(70, 5, 3, 116, 3, 346, 3, 66, 71, 0),
                new Foothold(66, 5, 3, 346, 3, 576, 3, 69, 70, 0),
                new Foothold(69, 5, 3, 576, 3, 806, 3, 72, 66, 0),
                new Foothold(72, 5, 3, 806, 3, 1036, 3, 74, 69, 0),
                new Foothold(74, 5, 3, 1036, 3, 1266, 3, 0, 72, 0));
        Field field = mock(Field.class);
        FieldInfo info = mock(FieldInfo.class);
        when(field.getInfo()).thenReturn(info);
        when(field.spotAlong(anyInt(), anyInt())).thenCallRealMethod();
        for (Foothold f : floor) {
            when(info.getFootholdById(f.getId())).thenReturn(f);
        }
        when(field.findFootHoldBelow(any(Position.class))).thenAnswer(call -> {
            int x = call.<Position>getArgument(0).getX();
            return floor.stream().filter(f -> f.getX1() <= x && x <= f.getX2()).findFirst().orElse(null);
        });
        return field;
    }

    private static byte[] where(String hex) {
        return HexFormat.of().parseHex(hex);
    }

    private static Position from(byte[] where) {
        ByteBuffer w = ByteBuffer.wrap(where).order(ByteOrder.LITTLE_ENDIAN);
        return new Position(w.getInt(0), w.getInt(4));
    }

    private static Mob specterAt(Position at) {
        Mob specter = new Mob(SPECTER_A);
        specter.setObjectId(OBJECT_ID);
        specter.setPosition(at);
        return specter;
    }

    private static Field controlledBy(Field field, Mob mob, Char controller) {
        mob.setField(field);
        when(field.getLifeToControllers()).thenReturn(Map.of(mob, controller));
        return field;
    }

    private static String start(int run, int patternId, Rush rush, String where) {
        byte[] at = where(where);
        // GMS's server position at a charge is not in the log; here the server has the mob where it was requested
        Mob specter = specterAt(from(at));
        Char chr = mock(Char.class);
        Field field = controlledBy(limboFloor(), specter, chr);
        RunTarget target = MobPatternHandler.chargeTarget(field, chr, specter, patternId, rush, at[8] != 0);
        specter.setPosition(new Position(target.x(), target.y()));
        OutPacket p = MobPatternHandler.startPattern(specter, CHAR_ID, run, patternId, 0, at, 0, 0, List.of(),
                List.of(), List.of(), RunObjects.NONE, target, false, List.of());
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    @Test
    public void forwardChargeStartMatchesGms() {
        // 18:44:02.366: requested at 221 facing left, target at 157; charged to -59 from foothold 70
        assertEquals("4507" + "65ED8E000E000000E860CB000100000042230506C5FFFFFF0300000000000000"
                        + "DD00000003000000019D00000003000000" + "C5FFFFFF0300000046000000"
                        + "00".repeat(RUN_DATA_AFTER_TARGET),
                start(1, FORWARD_RUSH, FORTH, "DD00000003000000019D00000003000000"));
    }

    @Test
    public void backwardChargeStartMatchesGms() {
        // 18:44:26.522: requested at -136 facing left, target at 64 behind it; charged to 144 from foothold 65
        assertEquals("4507" + "65ED8E000E000000E860CB00050000004123050690000000030000000000000078FFFFFF"
                        + "0300000001400000000300000090000000" + "0300000041000000"
                        + "00".repeat(RUN_DATA_AFTER_TARGET),
                start(5, BACKWARD_RUSH, BACK, "78FFFFFF03000000014000000003000000"));
    }

    @Test
    public void facingRightChargesGoTheOtherWay() {
        Field field = limboFloor();
        // 18:44:39.079 backward from -347 facing right: -627, foothold 68
        assertEquals(new RunTarget(-627, 3, 68),
                MobPatternHandler.rushTarget(field, BACK, new Position(-347, 3), false));
        // 18:44:53.920 forward from -464 facing right: -184, foothold 68
        assertEquals(new RunTarget(-184, 3, 68),
                MobPatternHandler.rushTarget(field, FORTH, new Position(-464, 3), false));
    }

    @Test
    public void aPatternWithoutARushHasNoTarget() {
        assertEquals(RunTarget.NONE,
                MobPatternHandler.rushTarget(limboFloor(), null, new Position(221, 3), true));
    }

    @Test
    public void aChargeStartsFromTheServersPositionNotTheRequestedOne() {
        Mob specter = specterAt(new Position(221, 3));
        Char chr = mock(Char.class);
        Field field = controlledBy(limboFloor(), specter, chr);
        assertEquals(new RunTarget(-59, 3, 70),
                MobPatternHandler.chargeTarget(field, chr, specter, FORWARD_RUSH, FORTH, true));
    }

    @Test
    public void onlyTheControllerCharges() {
        Mob specter = specterAt(new Position(221, 3));
        Field field = controlledBy(limboFloor(), specter, mock(Char.class));
        assertEquals(RunTarget.NONE,
                MobPatternHandler.chargeTarget(field, mock(Char.class), specter, FORWARD_RUSH, FORTH, true));
    }

    @Test
    public void chargesWithoutAGmsSampleAreNotRun() {
        Mob limbo = new Mob(8881320);
        limbo.setPosition(new Position(0, 3));
        Char chr = mock(Char.class);
        Field field = controlledBy(limboFloor(), limbo, chr);
        assertEquals(RunTarget.NONE, MobPatternHandler.chargeTarget(field, chr, limbo, 102300002,
                new Rush(Rush.FORWARD, 600), true));
    }

    @Test
    public void offTheFloorThereIsNoCharge() {
        assertEquals(RunTarget.NONE, MobPatternHandler.rushTarget(limboFloor(), FORTH, new Position(5000, 3), true));
    }

    @Test
    public void specterAsChargesCarryTheirRushData() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        assertEquals(BACK, PatternHotfixHandler.pattern(BACKWARD_RUSH).rush());
        assertEquals(FORTH, PatternHotfixHandler.pattern(FORWARD_RUSH).rush());
        assertNull(PatternHotfixHandler.pattern(101000000).rush());
    }
}
