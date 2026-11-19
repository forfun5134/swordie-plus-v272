package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import javax.script.ScriptException;
import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/**
 * enter_402000522 (a locked scene) left behind as the player warped on: the next map's field script took the Field
 * script info and ended, stopping it between the scene's active check and its wait on sm.sendDelay(30).
 */
public class ScriptInfoGoneMidWaitTest {

    private static final int CRYSTAL_ACADEMY_SCENE = 402000522;
    private static final int SCENE_DELAY = 30;
    private static final long LONG_WAIT_MS = TimeUnit.SECONDS.toMillis(30);
    private static final long PROMPT_MS = TimeUnit.SECONDS.toMillis(5);
    private static final int MAPLE_ADMINISTRATOR = 2007;
    private static final byte NEXT = 1;

    private final Char chr = spy(MockUtil.createChar());
    private ScriptManagerImpl sm;
    private ScriptInfo scene;

    @Before
    public void setUp() {
        doNothing().when(chr).dispose();
        doNothing().when(chr).write(any(OutPacket.class));
        sm = spy(new ScriptManagerImpl(chr));
        scene = new ScriptInfo(ScriptType.Field, null, CRYSTAL_ACADEMY_SCENE, "enter_402000522");
        scene.setActive(true);
        sm.getScripts().put(ScriptType.Field, scene);
        sm.setLastActiveScriptType(ScriptType.Field);
    }

    /** Another thread's stop of the Field script right after this thread's active check. */
    private void stopFieldAfterTheActiveCheck() {
        doAnswer(inv -> {
            boolean active = (boolean) inv.callRealMethod();
            sm.getScripts().remove(ScriptType.Field);
            return active;
        }).when(sm).isActive(ScriptType.Field);
    }

    @Test
    public void aDelayWhoseScriptInfoWasStoppedEndsTheScriptAsStopped() throws Exception {
        stopFieldAfterTheActiveCheck();
        NullPointerException stop = assertThrows(NullPointerException.class, () -> sm.sendDelay(SCENE_DELAY));

        assertTrue(stop.getMessage(), stop.getMessage().startsWith(ScriptManagerImpl.INTENDED_NPE_MSG));
        assertEquals("stopped (its script info was stopped while it waited)", endOf(stop));
    }

    @Test
    public void aSceneWaitWithoutItsScriptInfoGoesOnAtOnce() {
        sm.getScripts().remove(ScriptType.Field);
        long start = System.currentTimeMillis();

        sm.sceneWait((int) LONG_WAIT_MS);

        assertTrue(System.currentTimeMillis() - start < PROMPT_MS);
    }

    @Test
    public void aSceneWaitWhoseScriptInfoIsStoppedMidWaitGoesOn() throws Exception {
        CompletableFuture<Void> waiting = CompletableFuture.runAsync(() -> sm.sceneWait((int) LONG_WAIT_MS));
        long deadline = System.currentTimeMillis() + PROMPT_MS;
        while (!scene.isWaiting() && System.currentTimeMillis() < deadline) {
            Thread.onSpinWait();
        }
        assertTrue("sceneWait never waited", scene.isWaiting());

        sm.stop(ScriptType.Field);

        waiting.get(PROMPT_MS, TimeUnit.MILLISECONDS);
        assertFalse(scene.isActive());
    }

    @Test
    public void anAnswerForAScriptInfoStartedAfterItsLookupIsDropped() {
        sm.getScripts().remove(ScriptType.Field);
        doAnswer(inv -> {
            sm.getScripts().put(ScriptType.Field, scene);
            return inv.callRealMethod();
        }).when(sm).isActive(ScriptType.Field);

        sm.handleAction(ScriptType.Field, NpcMessageType.SayNext, NEXT, 0, null);

        assertNull(scene.awaitResponse(0));
    }

    @Test
    public void anAnswerWithoutItsScriptInfoIsDropped() {
        sm.getScripts().remove(ScriptType.Field);

        sm.handleAction(ScriptType.Field, NpcMessageType.SayNext, NEXT, 0, null);

        assertNull(sm.getScriptInfoByType(ScriptType.Field));
    }

    @Test
    public void theIdsOfAMissingScriptInfoAreTheFallbacks() {
        assertEquals(MAPLE_ADMINISTRATOR, sm.getParentIDByScriptType(ScriptType.Quest));
        assertEquals(0, sm.getObjectIDByScriptType(ScriptType.Reactor));
        assertEquals(CRYSTAL_ACADEMY_SCENE, sm.getParentIDByScriptType(ScriptType.Field));
    }

    @Test
    public void removeReactorWithoutAReactorScriptRemovesNothing() {
        Field field = new Field(CRYSTAL_ACADEMY_SCENE);
        doReturn(field).when(chr).getField();

        sm.removeReactor();

        assertTrue(field.getLifes().isEmpty());
    }

    private String endOf(NullPointerException stop) throws Exception {
        Method failed = ScriptManagerImpl.class.getDeclaredMethod("scriptFailed", ScriptException.class, String.class,
                ScriptType.class, boolean.class);
        failed.setAccessible(true);
        ScriptException e = new ScriptException(stop);
        return (String) failed.invoke(sm, e, "enter_402000522", ScriptType.Field, false);
    }
}
