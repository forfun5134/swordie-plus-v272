package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Life;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

/**
 * A monster's death in GMS v272's order: the leave first, then the EXP, then the drops (GMS v272:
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

    /** As on GMS, the controller is told it lost the mob (00 + its id) right before the leave. */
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

    /** 8500012 enters as the Clock's revive (appear -3 + the Clock's id) before the Clock leaves. */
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

    /**
     * GMS v272, Chaos Horntail's summon at its removeAfter: the controller loses it, its revives come in Mob.wz order
     * (the parts fading in, Horntail itself in its place), then it leaves; no HP bar.
     */
    @Test
    public void anExpiringSummonLosesItsControllerThenRevivesInMobWzOrder() {
        int summon = BossConstants.CHAOS_HORNTAIL_SUMMON;
        List<Integer> revives = List.of(8810102, 8810103, 8810104, 8810105, 8810106, 8810107, 8810108, 8810109,
                BossConstants.HORNTAIL_HARD);
        List<String> order = new ArrayList<>();
        Field field = new Field(BossConstants.CHAOS_HORNTAIL_FIELDID_3) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                order.add(OutHeader.getOutHeaderByOp(outPacket.getHeader()).name());
            }

            @Override
            public void spawnLife(Life life, Char onlyChar) {
                Mob revive = (Mob) life;
                order.add(revive.getTemplateId() + " " + revive.getAppearType());
            }

            @Override
            public void onMobDeath(Mob dead) {
            }
        };
        MobInfo info = new MobInfo(summon);
        revives.forEach(info::addRevive);
        Char controller = spy(MockUtil.createChar());
        doAnswer(call -> order.add("to controller " + PacketBytes.hex(call.<OutPacket>getArgument(0))))
                .when(controller).write(any(OutPacket.class));
        Mob mob;
        try (MockedStatic<MobData> data = mockStatic(MobData.class)) {
            data.when(() -> MobData.getMobDeepCopyById(anyInt())).thenAnswer(call -> new Mob(call.<Integer>getArgument(0)));
            data.when(() -> MobData.getMobInfoById(anyInt())).thenAnswer(call -> call.<Integer>getArgument(0) == summon
                    ? info : new MobInfo(call.<Integer>getArgument(0)));
            mob = new Mob(summon);
            mob.setObjectId(0x009147B2);
            field.addLife(mob);
            field.getLifeToControllers().put(mob, controller);
            mob.expire();
        }
        List<String> expected = new ArrayList<>();
        expected.add("to controller " + PacketBytes.hex(MobPool.changeController(mob, false, false)));
        revives.forEach(r -> expected.add(r + (r == BossConstants.HORNTAIL_HARD ? " -3" : " -2")));
        expected.add("MOB_LEAVE_FIELD");
        assertEquals(expected, order.stream().filter(e -> !e.startsWith("MOB_") || e.equals("MOB_LEAVE_FIELD")
                || e.equals("MOB_HP_INDICATOR")).toList());
    }

    /** Mob.wz order and repeats: GMS v272 revives Balrog's 8230008 into three 8230009. */
    @Test
    public void revivesKeepMobWzOrderAndRepeats() {
        MobInfo info = new MobInfo(8820108);
        info.addRevive(8820109);
        info.addRevive(8820100);
        assertEquals(List.of(8820109, 8820100), info.getRevives());
        MobInfo balrog = new MobInfo(8230008);
        for (int i = 0; i < 3; i++) {
            balrog.addRevive(8230009);
        }
        assertEquals(List.of(8230009, 8230009, 8230009), balrog.getRevives());
        assertEquals(MobAppearType.REVIVED, MobConstants.reviveAppearType(8820108, 8820109));
    }

    /** GMS v272 removes a mob at the first whole second after its removeAfter is up. */
    @Test
    public void anExpiryWaitsForTheNextWholeSecond() {
        assertEquals(1750, Mob.expireDelayMs(1, 10_000_250L));
        assertEquals(2000, Mob.expireDelayMs(1, 10_000_000L));
        assertEquals(5001, Mob.expireDelayMs(5, 10_000_999L));
    }

    /** The window GMS closes for a kill that gives EXP, before the EXP message. */
    @Test
    public void theKillsClosedWindowIsGmsBytes() {
        assertBytes("FF04 9B050000", FieldPacket.closeUI(Mob.KILL_EXP_CLOSED_UI));
    }
}
