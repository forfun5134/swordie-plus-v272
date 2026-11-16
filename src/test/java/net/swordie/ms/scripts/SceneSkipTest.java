package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.Assert.*;

/** The scene's skip button (SCENE_SKIP_REQUEST) ends a story scene, but never answers a question. */
public class SceneSkipTest {
    private static final int RESPONSE_SECONDS = 5;

    @Rule public StandInDatabase db = new StandInDatabase();

    private ScriptInfo scene(ScriptManagerImpl sm) {
        var info = new ScriptInfo(ScriptType.Field, null, 0, "scene");
        info.setActive(true);
        sm.getScripts().put(ScriptType.Field, info);
        sm.setLastActiveScriptType(ScriptType.Field);
        sm.lockInGameUI(true, false);
        return info;
    }

    private void awaitWaiting(ScriptInfo info) throws InterruptedException {
        for (int i = 0; i < 500 && !info.isWaiting(); i++) {
            Thread.sleep(10);
        }
        assertTrue("the scene waits for the client", info.isWaiting());
    }

    @Test public void skipDuringAMonologueEndsTheScene() throws Exception {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        ScriptManagerImpl sm = chr.getScriptManager();
        ScriptInfo info = scene(sm);
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> first = lines.submit(() -> sm.sayMonologue("My life used to be so boring.", false));
            awaitWaiting(info);
            sm.skipScene();
            assertTrue(sm.isSceneSkipping());
            assertEquals(1, first.get(RESPONSE_SECONDS, TimeUnit.SECONDS).intValue());
            Future<Integer> next = lines.submit(() -> sm.sayMonologue("Then I found this book.", false));
            assertEquals("a skipped scene doesn't wait for its later lines", 1,
                    next.get(RESPONSE_SECONDS, TimeUnit.SECONDS).intValue());
        } finally {
            lines.shutdownNow();
        }
    }

    @Test public void aSkippedSceneDoesNotWaitForItsCamera() throws Exception {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        ScriptManagerImpl sm = chr.getScriptManager();
        ScriptInfo info = scene(sm);
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> first = lines.submit(() -> sm.sayMonologue("My life used to be so boring.", false));
            awaitWaiting(info);
            sm.skipScene();
            first.get(RESPONSE_SECONDS, TimeUnit.SECONDS);
            Future<Integer> zoom = lines.submit(() -> sm.zoomCamera(17000, 1000, 17000, -500, 350));
            assertEquals(1, zoom.get(RESPONSE_SECONDS, TimeUnit.SECONDS).intValue());
            Future<Integer> zoomIn = lines.submit(() -> sm.zoomCamera(1500, 1000, 0, 150));
            assertEquals(1, zoomIn.get(RESPONSE_SECONDS, TimeUnit.SECONDS).intValue());
            Future<Integer> move = lines.submit(() -> sm.moveCamera(false, 300, 0, 0));
            assertEquals(1, move.get(RESPONSE_SECONDS, TimeUnit.SECONDS).intValue());
        } finally {
            lines.shutdownNow();
        }
    }

    @Test public void skipNeverAnswersAQuestion() throws Exception {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        ScriptManagerImpl sm = chr.getScriptManager();
        ScriptInfo info = scene(sm);
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> choice = lines.submit(() -> sm.sendAskYesNo("Skip the story?") ? 1 : 0);
            awaitWaiting(info);
            sm.skipScene();
            assertFalse(sm.isSceneSkipping());
            try {
                choice.get(1, TimeUnit.SECONDS);
                fail("the skip button answered a question");
            } catch (TimeoutException expected) {
                // still waiting for the player's own answer
            }
        } finally {
            lines.shutdownNow();
        }
    }
}
