package net.swordie.ms.scripts;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptEngine;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A map's first-enter scene (ZipangTengou_SC, 800024500) runs on the map's script manager, which acts for whoever is
 * in the map: the player left during the scene and the next blind found nobody. The scene stops quietly instead of
 * failing with an error.
 */
public class SceneCharacterGoneTest {

    private static final int MAP = 800024500;
    private static final String SCRIPT = "test_scene_character_gone";
    private static final long WAIT_S = 15;
    private static final String BODY = String.join("\n",
            "from net.swordie.ms.scripts import SceneCharacterGoneTest as T",
            "T.leave()",
            "sm.blind(1, 255, 0, 0, 0, 0)",
            "");

    private static volatile boolean left;

    public static void leave() {
        left = true;
    }

    private static final class Watch implements ServerHooks.Hooks {
        private final CountDownLatch ended = new CountDownLatch(1);
        private final List<String> errors = new CopyOnWriteArrayList<>();

        @Override
        public Object onScriptStart(Char c) {
            return this;
        }

        @Override
        public void onScriptError(Char chr, String name, ScriptType type, String message) {
            errors.add(name + ": " + message);
        }

        @Override
        public void onScriptEnd(Object token) {
            if (token == this) {
                ended.countDown();
            }
        }
    }

    private Char chr;
    private ScriptManagerImpl sm;
    private Watch watch;
    private Map<String, CompiledScript> cache;
    private String dir;

    @Before
    @SuppressWarnings("unchecked")
    public void setUp() throws Exception {
        left = false;
        chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        doNothing().when(chr).dispose();
        Field field = mock(Field.class);
        when(field.getInfo()).thenReturn(mock(FieldInfo.class));
        when(field.getId()).thenReturn(MAP);
        when(field.getChars()).thenAnswer(inv -> left ? List.of() : List.of(chr));
        sm = new ScriptManagerImpl(field);

        java.lang.reflect.Field engineField = ScriptManagerImpl.class.getDeclaredField("scriptEngine");
        engineField.setAccessible(true);
        ScriptEngine engine = (ScriptEngine) engineField.get(null);
        java.lang.reflect.Field cacheField = ScriptManagerImpl.class.getDeclaredField("scriptCache");
        cacheField.setAccessible(true);
        cache = (Map<String, CompiledScript>) cacheField.get(null);
        dir = String.format("%s/%s/%s.py", ServerConstants.SCRIPT_DIR,
                ScriptType.FirstEnterField.getDir().toLowerCase(), SCRIPT);
        cache.put(dir, ((Compilable) engine).compile(BODY));
        watch = new Watch();
        ServerHooks.register(watch);
    }

    @After
    public void tearDown() {
        ServerHooks.unregister(watch);
        cache.remove(dir);
    }

    @Test
    public void aSceneWhosePlayerLeftStopsWithoutAnError() throws Exception {
        assertTrue(sm.startScript(MAP, MAP, SCRIPT, ScriptType.FirstEnterField, Map.of("chr", chr)));

        assertTrue("the script never ended", watch.ended.await(WAIT_S, TimeUnit.SECONDS));
        assertEquals(List.of(), watch.errors);
    }

    @Test
    public void aBlindReachesThePlayerStillInTheMap() {
        sm.blind(1, 255, 0, 0, 0, 0);

        verify(chr).write(any(OutPacket.class));
    }
}
