package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

/**
 * A stage body spawned by StagedBossHelper carries the helper's walkedByServer flag, and the walked ones reach the
 * player without MOB_CHANGE_CONTROLLER (GMS v272 End Bosses 18:48:10.617 Baldrix 8881601, Quanah World Bosses Lotus
 * 8881101/8881102: MOB_ENTER_FIELD only).
 */
public class ServerWalkedStageSpawnTest {

    private static final int CHAR_ID = 0x00CB60E8;
    private MockedStatic<MobData> mobData;

    @Before
    public void templatesWithoutTheDatFiles() {
        mobData = mockStatic(MobData.class);
        mobData.when(() -> MobData.getMobInfoById(anyInt())).thenAnswer(call -> new MobInfo(call.getArgument(0)));
        mobData.when(() -> MobData.getMobDeepCopyById(anyInt())).thenAnswer(call -> new Mob(call.getArgument(0)));
    }

    @After
    public void releaseTemplates() {
        mobData.close();
    }

    private record Spawned(Mob mob, List<OutPacket> sent) {
    }

    private static Field fieldWithPlayer(int fieldId, List<OutPacket> sent) {
        Foothold ground = new Foothold(1, 0, 0, -2000, 0, 2000, 0, 0, 0, 0);
        Field field = new Field(fieldId) {
            @Override
            public Foothold findFootHoldBelow(Position pos) {
                return ground;
            }
        };
        Char chr = spy(MockUtil.createChar());
        doReturn(CHAR_ID).when(chr).getId();
        doReturn(false).when(chr).isHidden();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        field.getChars().add(chr);
        return field;
    }

    private static Mob mobOf(Field field, int templateId) {
        return field.getMobs().stream().filter(m -> m.getTemplateId() == templateId).findFirst().orElse(null);
    }

    private static long controlPackets(List<OutPacket> sent, int objectId) {
        return sent.stream().filter(p -> p.getHeader() == OutHeader.MOB_CHANGE_CONTROLLER.getValue())
                .filter(p -> ByteBuffer.wrap(p.getData(), 3, 4).order(ByteOrder.LITTLE_ENDIAN).getInt() == objectId)
                .count();
    }

    private static Spawned spawnBaldrix(int stage) {
        List<OutPacket> sent = new ArrayList<>();
        StagedBossHelper.Stage s = new BaldrixInstanceHelper().stages()[stage];
        Field field = fieldWithPlayer(s.fieldId(), sent);
        new BaldrixInstanceHelper() {
            @Override
            protected Field getField() {
                return field;
            }
        }.spawnStage(stage);
        return new Spawned(mobOf(field, s.holderId()), sent);
    }

    private static Spawned spawnLotus(int stage) {
        List<OutPacket> sent = new ArrayList<>();
        StagedBossHelper.Stage s = new LotusV265InstanceHelper().stages()[stage];
        Field field = fieldWithPlayer(s.fieldId(), sent);
        new LotusV265InstanceHelper() {
            @Override
            protected Field getField() {
                return field;
            }
        }.spawnStage(stage);
        return new Spawned(mobOf(field, s.holderId()), sent);
    }

    @Test
    public void baldrixPhaseOneIsSpawnedWalkedAndUncontrolled() {
        Spawned p1 = spawnBaldrix(0);
        assertNotNull(p1.mob());
        assertTrue(p1.mob().isWalkedByServer());
        assertEquals(0, controlPackets(p1.sent(), p1.mob().getObjectId()));
        Spawned p2 = spawnBaldrix(1);
        assertNotNull(p2.mob());
        assertFalse(p2.mob().isWalkedByServer());
        assertTrue(controlPackets(p2.sent(), p2.mob().getObjectId()) > 0);
    }

    @Test
    public void lotusPhasesTwoAndThreeAreSpawnedWalkedAndUncontrolled() {
        Spawned p1 = spawnLotus(0);
        assertNotNull(p1.mob());
        assertFalse(p1.mob().isWalkedByServer());
        assertTrue(controlPackets(p1.sent(), p1.mob().getObjectId()) > 0);
        for (int stage = 1; stage <= 2; stage++) {
            Spawned walked = spawnLotus(stage);
            assertNotNull(walked.mob());
            assertTrue(walked.mob().isWalkedByServer());
            assertEquals(0, controlPackets(walked.sent(), walked.mob().getObjectId()));
        }
    }

    @Test
    public void aLotusPatternMonsterIsStillHandedToThePlayer() {
        List<OutPacket> sent = new ArrayList<>();
        StagedBossHelper.Stage s = new LotusV265InstanceHelper().stages()[1];
        Field field = fieldWithPlayer(s.fieldId(), sent);
        LotusV265InstanceHelper lotus = new LotusV265InstanceHelper() {
            @Override
            protected Field getField() {
                return field;
            }
        };
        int helperId = BossConstants.LOTUS_V265_MOB_BASE[0] + LotusV265InstanceHelper.HELPER_OFFSETS[1][0];
        Mob helper = lotus.spawnAdd(helperId, new Position(s.x(), s.y()), 0);
        assertNotNull(helper);
        assertFalse(helper.isWalkedByServer());
        assertTrue(controlPackets(sent, helper.getObjectId()) > 0);
    }
}
