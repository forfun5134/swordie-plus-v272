package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/**
 * A mob the server walks with move orders gets no MOB_CHANGE_CONTROLLER: every mob with move orders in the GMS v272
 * logs (End Bosses 8881300/8881302/8881601/8881603/8881700/8881900, Erel Light 8881151/8881152, Quanah World Bosses
 * 8881101/8881102) comes with MOB_ENTER_FIELD only and the client never sends MOB_MOVE for it.
 */
public class ServerWalkedMobControlTest {

    private static final int BALDRIX = 8881601;
    private static final int OBJECT_ID = 0x008F5FDB;
    private static final int CHAR_ID = 0x00CB60E8;

    private static Mob mob(Field field) {
        Mob mob = new Mob(BALDRIX) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(BALDRIX);
            }

            @Override
            public void distributeExp() {
            }

            @Override
            public void dropDrops() {
            }
        };
        mob.setField(field);
        mob.setObjectId(OBJECT_ID);
        return mob;
    }

    private static Char recording(Field field, int id, List<String> sent) {
        Char chr = spy(MockUtil.createChar());
        doReturn(id).when(chr).getId();
        doAnswer(call -> sent.add(PacketBytes.hex(call.<OutPacket>getArgument(0)))).when(chr).write(any(OutPacket.class));
        field.getChars().add(chr);
        return chr;
    }

    @Test
    public void theControllerOfAServerWalkedMobGetsOnlyItsTarget() {
        Field field = new Field(410014200);
        List<String> toController = new ArrayList<>();
        List<String> toOther = new ArrayList<>();
        Char controller = recording(field, CHAR_ID, toController);
        recording(field, CHAR_ID + 1, toOther);
        Mob mob = mob(field);
        mob.setWalkedByServer(true);
        mob.notifyControllerChange(controller);
        // End Bosses 18:48:10.583, right before Baldrix's MOB_ENTER_FIELD at 18:48:10.617
        assertEquals(List.of(PacketBytes.hex(MobPool.nextTargetFromSvr(OBJECT_ID, CHAR_ID))), toController);
        PacketBytes.assertBytes("3A07 DB5F8F00 E860CB00", MobPool.nextTargetFromSvr(OBJECT_ID, CHAR_ID));
        assertTrue(toOther.isEmpty());
    }

    @Test
    public void otherMobsStillLetTheOthersKnowTheyDoNotControlIt() {
        Field field = new Field(410014200);
        List<String> toOther = new ArrayList<>();
        Char controller = spy(MockUtil.createChar());
        recording(field, CHAR_ID + 1, toOther);
        Mob mob = mob(field);
        mob.notifyControllerChange(controller);
        assertEquals(List.of(PacketBytes.hex(MobPool.changeController(mob, false, false))), toOther);
    }

    @Test
    public void aServerWalkedMobDiesWithoutAControlRelease() {
        assertEquals(0, controlReleasesOnDeath(true));
        assertEquals(1, controlReleasesOnDeath(false));
    }

    private static long controlReleasesOnDeath(boolean walkedByServer) {
        List<String> order = new ArrayList<>();
        Field field = new Field(410014200) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                order.add(OutHeader.getOutHeaderByOp(outPacket.getHeader()).name());
            }

            @Override
            public void onMobDeath(Mob dead) {
            }
        };
        List<OutPacket> toController = new ArrayList<>();
        Char controller = spy(MockUtil.createChar());
        doReturn(CHAR_ID).when(controller).getId();
        doAnswer(call -> toController.add(call.getArgument(0))).when(controller).write(any(OutPacket.class));
        Mob mob = mob(field);
        mob.setWalkedByServer(walkedByServer);
        field.getLifeToControllers().put(mob, controller);
        mob.setHp(0);
        mob.die(true);
        assertTrue(order.contains("MOB_LEAVE_FIELD"));
        return toController.stream()
                .filter(p -> p.getHeader() == OutHeader.MOB_CHANGE_CONTROLLER.getValue())
                .filter(p -> ByteBuffer.wrap(p.getData(), 3, 4).order(ByteOrder.LITTLE_ENDIAN).getInt() == OBJECT_ID)
                .count();
    }
}
