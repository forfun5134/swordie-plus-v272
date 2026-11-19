package net.swordie.ms.scripts;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptEngine;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * A field script that warps on to a map running the same script (Reclamation HQ Surroundings 1 to 2, both
 * enter_2023helisiumD) and then disposes leaves the next map's run going.
 */
public class FieldScriptHandoverTest {

    public static final int FIRST_MAP = 993167510;
    public static final int NEXT_MAP = 993167520;
    public static final String SCRIPT = "test_same_script_both_maps";
    private static final long WAIT_S = 15;
    private static final long SETTLE_MS = 300;
    private static final String BODY = String.join("\n",
            "from net.swordie.ms.scripts import FieldScriptHandoverTest as T",
            "if parentID == T.FIRST_MAP:",
            "    sm.startScript(T.NEXT_MAP, T.SCRIPT, scriptType)",
            "    T.awaitNextMapRunning()",
            "    try:",
            "        sm.dispose()",
            "    finally:",
            "        T.firstMapDone()",
            "else:",
            "    T.nextMapRunning()",
            "    T.awaitRelease()",
            "");

    private static CountDownLatch nextMapRunning;
    private static CountDownLatch firstMapDone;
    private static CountDownLatch release;

    private ScriptManagerImpl sm;
    private Map<String, CompiledScript> cache;
    private String dir;

    public static void nextMapRunning() {
        nextMapRunning.countDown();
    }

    public static void awaitNextMapRunning() throws InterruptedException {
        nextMapRunning.await(WAIT_S, TimeUnit.SECONDS);
    }

    public static void firstMapDone() {
        firstMapDone.countDown();
    }

    public static void awaitRelease() throws InterruptedException {
        release.await(WAIT_S, TimeUnit.SECONDS);
    }

    @Before
    @SuppressWarnings("unchecked")
    public void setUp() throws Exception {
        nextMapRunning = new CountDownLatch(1);
        firstMapDone = new CountDownLatch(1);
        release = new CountDownLatch(1);
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        doNothing().when(chr).dispose();
        sm = new ScriptManagerImpl(chr);
        doReturn(sm).when(chr).getScriptManager();
        Field field = mock(Field.class);
        when(field.getInfo()).thenReturn(mock(FieldInfo.class));
        when(field.getId()).thenReturn(NEXT_MAP);
        doReturn(field).when(chr).getField();
        doReturn(NEXT_MAP).when(chr).getFieldID();

        java.lang.reflect.Field engineField = ScriptManagerImpl.class.getDeclaredField("scriptEngine");
        engineField.setAccessible(true);
        ScriptEngine engine = (ScriptEngine) engineField.get(null);
        java.lang.reflect.Field cacheField = ScriptManagerImpl.class.getDeclaredField("scriptCache");
        cacheField.setAccessible(true);
        cache = (Map<String, CompiledScript>) cacheField.get(null);
        dir = String.format("%s/%s/%s.py", ServerConstants.SCRIPT_DIR, ScriptType.Field.getDir().toLowerCase(), SCRIPT);
        cache.put(dir, ((Compilable) engine).compile(BODY));
    }

    @After
    public void tearDown() {
        release.countDown();
        cache.remove(dir);
    }

    @Test
    public void disposeAfterTheWarpLeavesTheNextMapsRunOfTheSameScript() throws Exception {
        sm.startScript(FIRST_MAP, SCRIPT, ScriptType.Field);
        assertTrue(nextMapRunning.await(WAIT_S, TimeUnit.SECONDS));
        assertTrue(firstMapDone.await(WAIT_S, TimeUnit.SECONDS));
        Thread.sleep(SETTLE_MS);

        ScriptInfo running = sm.getScripts().get(ScriptType.Field);
        assertNotNull(running);
        assertTrue(sm.isActive(ScriptType.Field));
        assertEquals(NEXT_MAP, running.getParentID());
    }
}
