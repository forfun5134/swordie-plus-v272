package net.swordie.ms.scripts;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InGameDirectionEventType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A skipped scene still gives the camera back. Rondo's Hat (993166026) zoomed onto a bush, the skip swallowed its
 * zoomCameraBack, and the camera stayed there: the map stopped scrolling with the player.
 */
public class SceneSkipCameraTest {
    private static final int RESPONSE_SECONDS = 5;

    @Rule public StandInDatabase db = new StandInDatabase();

    private final List<Integer> directionEvents = new CopyOnWriteArrayList<>();

    private Char player() {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Char chr = new Char() {
            @Override public World getWorld() { return world; }

            @Override public void write(OutPacket outPacket) {
                if (outPacket.getHeader() == OutHeader.IN_GAME_DIRECTION_EVENT.getValue()) {
                    directionEvents.add(outPacket.getData()[2] & 0xFF);
                }
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("CameraTest");
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        return chr;
    }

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

    private long zooms() {
        return directionEvents.stream().filter(t -> t == InGameDirectionEventType.CameraZoom.getVal()).count();
    }

    private long releases() {
        return directionEvents.stream()
                .filter(t -> t == InGameDirectionEventType.CameraReleaseFromUserPoint.getVal()).count();
    }

    @Test public void aSkippedSceneStillReleasesTheCamera() throws Exception {
        ScriptManagerImpl sm = player().getScriptManager();
        ScriptInfo info = scene(sm);
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> first = lines.submit(() -> sm.sayMonologue("Rondo's hat is in that bush.", false));
            awaitWaiting(info);
            sm.skipScene();
            first.get(RESPONSE_SECONDS, TimeUnit.SECONDS);
            long before = releases();
            Future<Integer> release = lines.submit(() -> sm.releaseCamera(0));
            assertEquals(1, release.get(RESPONSE_SECONDS, TimeUnit.SECONDS).intValue());
            assertEquals("the camera is still released", before + 1, releases());
        } finally {
            lines.shutdownNow();
        }
    }

    @Test public void aSkippedSceneStillZoomsTheCameraBack() throws Exception {
        ScriptManagerImpl sm = player().getScriptManager();
        ScriptInfo info = scene(sm);
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> first = lines.submit(() -> sm.sayMonologue("Rondo's hat is in that bush.", false));
            awaitWaiting(info);
            sm.skipScene();
            first.get(RESPONSE_SECONDS, TimeUnit.SECONDS);
            long before = zooms();
            Future<Integer> back = lines.submit(sm::zoomCameraBack);
            assertEquals("a skipped scene doesn't wait for the camera", 1,
                    back.get(RESPONSE_SECONDS, TimeUnit.SECONDS).intValue());
            assertEquals("the camera is still given back", before + 1, zooms());
        } finally {
            lines.shutdownNow();
        }
    }

    @Test public void theSceneEndZoomsBackACameraTheScriptLeftZoomed() throws Exception {
        ScriptManagerImpl sm = player().getScriptManager();
        ScriptInfo info = scene(sm);
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> zoom = lines.submit(() -> sm.zoomCamera(0, 2000, 0, -830, 370));
            awaitWaiting(info);
            sm.skipScene();
            zoom.get(RESPONSE_SECONDS, TimeUnit.SECONDS);
            long before = zooms();
            long releasesBefore = releases();
            sm.lockInGameUI(false, true);
            assertEquals("unlocking zooms the camera back", before + 1, zooms());
            assertEquals("and releases it to the character", releasesBefore + 1, releases());
            sm.lockInGameUI(true, false);
            sm.lockInGameUI(false, true);
            assertEquals("only once", before + 1, zooms());
            assertEquals("only once", releasesBefore + 1, releases());
        } finally {
            lines.shutdownNow();
        }
    }
}
