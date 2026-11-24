package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

/**
 * A monster's death in GMS v272's order: the leave first, then the EXP, then the drops (35,496 deaths in 23 v272 logs:
 * MOB_LEAVE_FIELD follows the controller change, and drops never come before the EXP message).
 */
public class MobDeathOrderTest {

    private static final int PROVING_FIELDS_MOB = 9602786;

    @Test
    public void theLeaveComesBeforeTheExpAndTheDrops() {
        List<String> order = new ArrayList<>();
        Field field = new Field(693106101) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                order.add(OutHeader.getOutHeaderByOp(outPacket.getHeader()).name());
            }

            @Override
            public void onMobDeath(Mob dead) {
            }
        };
        Mob mob = new Mob(PROVING_FIELDS_MOB) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(PROVING_FIELDS_MOB);
            }

            @Override
            public void distributeExp() {
                order.add("exp");
            }

            @Override
            public void dropDrops() {
                order.add("drops");
            }
        };
        mob.setField(field);
        mob.setHp(0);
        mob.die(true);
        assertEquals(List.of("MOB_LEAVE_FIELD", "exp", "drops"), order.stream()
                .filter(e -> e.equals("MOB_LEAVE_FIELD") || e.equals("exp") || e.equals("drops")).toList());
    }

    /** 34,544 of the 35,496 deaths: the controller is told it lost the mob (00 + its id) right before the leave. */
    @Test
    public void theControllerLosesTheMobRightBeforeTheLeave() {
        List<String> order = new ArrayList<>();
        Field field = new Field(693106101) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                order.add(OutHeader.getOutHeaderByOp(outPacket.getHeader()).name());
            }

            @Override
            public void onMobDeath(Mob dead) {
            }
        };
        Mob mob = new Mob(PROVING_FIELDS_MOB) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(PROVING_FIELDS_MOB);
            }

            @Override
            public void distributeExp() {
            }

            @Override
            public void dropDrops() {
            }
        };
        Char controller = spy(MockUtil.createChar());
        doAnswer(call -> order.add("to controller " + PacketBytes.hex(call.<OutPacket>getArgument(0))))
                .when(controller).write(any(OutPacket.class));
        mob.setField(field);
        mob.setObjectId(0x0F416C);
        field.getLifeToControllers().put(mob, controller);
        mob.setHp(0);
        mob.die(true);
        int leave = order.indexOf("MOB_LEAVE_FIELD");
        assertEquals("to controller " + PacketBytes.hex(MobPool.changeController(mob, false, false)), order.get(leave - 1));
        assertBytes("C606 00 6C410F00", MobPool.changeController(mob, false, false));
    }

    /** Papulatus 11-11 20:28:22.447: 8500012 enters as the Clock's revive (appear -3 + the Clock's id) before the Clock leaves. */
    @Test
    public void theReviveEntersBeforeTheDeadMobLeaves() {
        List<String> order = new ArrayList<>();
        Field field = new Field(220080200) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                order.add(OutHeader.getOutHeaderByOp(outPacket.getHeader()).name());
            }

            @Override
            public void onMobDeath(Mob dead) {
            }
        };
        Mob mob = new Mob(8500011) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(8500011);
            }

            @Override
            public void distributeExp() {
            }

            @Override
            public void dropDrops() {
            }

            @Override
            public void reviveMob() {
                order.add("revive");
            }
        };
        mob.setField(field);
        mob.setHp(0);
        mob.die(true);
        assertEquals(List.of("revive", "MOB_LEAVE_FIELD"), order.stream()
                .filter(e -> e.equals("revive") || e.equals("MOB_LEAVE_FIELD")).toList());
    }

    /** Quanah World Bosses 21:50:32.057: the window GMS closes for a kill that gives EXP, before the EXP message. */
    @Test
    public void theKillsClosedWindowIsGmsBytes() {
        assertBytes("FF04 9B050000", FieldPacket.closeUI(Mob.KILL_EXP_CLOSED_UI));
    }
}
