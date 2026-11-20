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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A map's first-enter script runs on the map's own script manager, which acts for whoever is in the map at each call.
 * The player left the map while the script ran (a probe passing through a PvP map, enter_battlepvp): the end of the
 * run read the map's character twice, found it gone the second time and threw on the script thread, so the run
 * never ended (its script info stayed active, its end hooks never ran). The script's dispose read it twice the same way.
 */
public class FieldScriptNobodyLeftTest {

    public static final int MAP = 960000000;
    private static final String SCRIPT = "test_first_enter_player_leaves";
    private static final long WAIT_S = 15;
    private static final long SETTLE_MS = 300;
    private static final String BODY = String.join("\n",
            "from net.swordie.ms.scripts import FieldScriptNobodyLeftTest as T",
            "T.leave()",
            "");

    private static volatile boolean leaving;
    // reads of the map's characters that still find the player once it started leaving
    private static final AtomicInteger readsBeforeGone = new AtomicInteger();

    /** The player starts leaving: the next read of the map's characters still finds it, later ones don't. */
    public static void leave() {
        readsBeforeGone.set(1);
        leaving = true;
    }

    /** Watches one character's scripts: when they end. */
    private static final class Watch implements ServerHooks.Hooks {
        private final Char chr;
        private final CountDownLatch ended = new CountDownLatch(1);

        private Watch(Char chr) {
            this.chr = chr;
        }

        @Override
        public Object onScriptStart(Char c) {
            return c == chr ? this : null;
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
        leaving = false;
        chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        doNothing().when(chr).dispose();
        Field field = mock(Field.class);
        when(field.getInfo()).thenReturn(mock(FieldInfo.class));
        when(field.getId()).thenReturn(MAP);
        when(field.getChars()).thenAnswer(inv ->
                !leaving || readsBeforeGone.getAndDecrement() > 0 ? List.of(chr) : List.of());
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
        watch = new Watch(chr);
        ServerHooks.register(watch);
    }

    @After
    public void tearDown() {
        ServerHooks.unregister(watch);
        cache.remove(dir);
    }

    @Test
    public void aFirstEnterScriptWhosePlayerLeftEndsAndClearsItsRun() throws Exception {
        assertTrue(sm.startScript(MAP, MAP, SCRIPT, ScriptType.FirstEnterField, Map.of("chr", chr)));

        assertTrue("the script never ended", watch.ended.await(WAIT_S, TimeUnit.SECONDS));
        Thread.sleep(SETTLE_MS);
        assertNull(sm.getChr());
        assertNull(sm.getScripts().get(ScriptType.FirstEnterField));
        assertFalse(sm.isActive(ScriptType.FirstEnterField));
        verify(chr, never()).dispose();
    }

    @Test
    public void aMapScriptsDisposeAsThePlayerLeavesUsesTheCharacterItRead() {
        leave();
        sm.dispose(false);

        verify(chr).setTalkingToNpc(false);
        verify(chr).dispose();
        assertNull(sm.getChr());
    }

    @Test
    public void aMapScriptsDisposeWithNobodyInTheMapTouchesNoCharacter() {
        readsBeforeGone.set(0);
        leaving = true;
        sm.dispose(false);

        verify(chr, never()).setTalkingToNpc(false);
        verify(chr, never()).dispose();
    }
}
