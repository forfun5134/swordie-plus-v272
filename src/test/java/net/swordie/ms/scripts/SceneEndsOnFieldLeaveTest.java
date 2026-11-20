package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

/**
 * A map change in the middle of a scene ends its direction mode before the SET_FIELD: the 272 client keeps the mode
 * (no HUD, SKIP / AUTO, no walking) through a SET_FIELD. GMS v272 ends it in the warp's tick in every map change of
 * the v272 logs (53 of 53), e.g. 1111-night 2234 Channel 1 22:46:47.062: SET_IN_GAME_DIRECTION_MODE 00 01,
 * SET_STAND_ALONE_MODE 00, then EXTRA_SYSTEM_RESULT and SET_FIELD.
 */
public class SceneEndsOnFieldLeaveTest {

    private static final String DIRECTION_MODE_OFF = "0605 00 01";
    private static final String STAND_ALONE_OFF = "0705 00";
    private static final int CRYSTAL_ACADEMY_SCENE = 402000522;
    private static final int HENESYS = 100000000;
    private static final int OTHER_CHANNEL = 2;
    private static final int RESPONSE_SECONDS = 5;

    private Char chr;
    private ScriptManagerImpl sm;
    private Field sceneField;

    /** Stops the field change right after its scene check, before anything of the map change itself. */
    private static final class FieldChangeGoesOn extends RuntimeException {
    }

    @Before
    public void setUp() {
        chr = spy(MockUtil.createChar());
        doNothing().when(chr).dispose();
        doNothing().when(chr).write(any(OutPacket.class));
        sceneField = new Field(CRYSTAL_ACADEMY_SCENE);
        doReturn(sceneField).when(chr).getField();
        doReturn(CRYSTAL_ACADEMY_SCENE).when(chr).getFieldID();
        sm = new ScriptManagerImpl(chr);
        doReturn(sm).when(chr).getScriptManager();
    }

    private ScriptInfo scene() {
        var info = new ScriptInfo(ScriptType.Field, null, CRYSTAL_ACADEMY_SCENE, "enter_402000522");
        info.setActive(true);
        sm.getScripts().put(ScriptType.Field, info);
        sm.setLastActiveScriptType(ScriptType.Field);
        sm.lockInGameUI(true, false);
        Mockito.clearInvocations(chr);
        return info;
    }

    private List<OutPacket> sent() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        return sent.getAllValues();
    }

    private void assertSceneEnded(List<OutPacket> sent) {
        assertEquals(2, sent.size());
        assertBytes(DIRECTION_MODE_OFF, sent.get(0));
        assertBytes(STAND_ALONE_OFF, sent.get(1));
        assertFalse(sm.isUiLocked());
        assertFalse(sm.isInDirectionMode());
    }

    @Test
    public void aLockedSceneEndsAsGmsEndsItOnAMapChange() {
        scene();
        sm.endSceneOnFieldLeave(CRYSTAL_ACADEMY_SCENE);
        assertSceneEnded(sent());
    }

    @Test
    public void aDirectionModeWithoutTheLockEndsWithoutTheStandAloneMode() {
        sm.setInGameDirectionMode(true, true, false, false);
        Mockito.clearInvocations(chr);
        sm.endSceneOnFieldLeave(CRYSTAL_ACADEMY_SCENE);
        List<OutPacket> sent = sent();
        assertEquals(1, sent.size());
        assertBytes(DIRECTION_MODE_OFF, sent.get(0));
    }

    @Test
    public void aSkippedSceneHasItsStandAloneModeOffAlready() {
        scene();
        sm.skipScene();
        Mockito.clearInvocations(chr);
        sm.endSceneOnFieldLeave(CRYSTAL_ACADEMY_SCENE);
        List<OutPacket> sent = sent();
        assertEquals(1, sent.size());
        assertBytes(DIRECTION_MODE_OFF, sent.get(0));
    }

    @Test
    public void aMapChangeOutsideAScenesSendsNothing() {
        sm.endSceneOnFieldLeave(CRYSTAL_ACADEMY_SCENE);
        assertTrue(sent().isEmpty());
    }

    @Test
    public void theSceneWaitingOnTheLeftMapStops() throws Exception {
        ScriptInfo info = scene();
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> line = lines.submit(() -> sm.sendNext("I'm going to take a moment to think."));
            for (int i = 0; i < 500 && !info.isWaiting(); i++) {
                Thread.sleep(10);
            }
            assertTrue("the scene waits for the client", info.isWaiting());
            sm.endSceneOnFieldLeave(CRYSTAL_ACADEMY_SCENE);
            var stop = assertThrows(java.util.concurrent.ExecutionException.class,
                    () -> line.get(RESPONSE_SECONDS, TimeUnit.SECONDS));
            assertTrue(stop.getCause().getMessage().startsWith(ScriptManagerImpl.INTENDED_NPE_MSG));
            assertFalse(sm.isActive(ScriptType.Field));
        } finally {
            lines.shutdownNow();
        }
    }

    @Test
    public void aWaitingScriptOfTheNextMapKeepsRunning() {
        ScriptInfo info = scene();
        info.setParentID(HENESYS);
        sm.endSceneOnFieldLeave(CRYSTAL_ACADEMY_SCENE);
        assertTrue(sm.isActive(ScriptType.Field));
    }

    @Test
    public void aWarpEndsTheSceneBeforeTheMapChange() {
        scene();
        doThrow(new FieldChangeGoesOn()).when(chr).setInTrunk(false);
        assertThrows(FieldChangeGoesOn.class, () -> chr.warp(new Field(HENESYS), null, false));
        assertSceneEnded(sent());
    }

    @Test
    public void aChannelChangeEndsTheSceneBeforeTheMigration() {
        scene();
        doThrow(new FieldChangeGoesOn()).when(chr).removeLifesFromCurrentField();
        assertThrows(FieldChangeGoesOn.class, () -> chr.changeChannelAndWarp(OTHER_CHANNEL, HENESYS));
        assertSceneEnded(sent());
    }
}
