package net.swordie.ms.handlers.life;

import net.swordie.ms.life.Reactor;
import net.swordie.ms.scripts.ScriptManagerImpl;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class RootAbyssRoseScriptTest {
    private static final int FIRST_ROSE = 1058022;
    private static final int LAST_ROSE = 1058029;
    private static final int ROSE_RED = 30018;

    @Test
    public void everyRoseRunsTheSharedRoseScript() throws Exception {
        for (int id = FIRST_ROSE; id <= LAST_ROSE; id++) {
            Path script = Path.of("scripts/reactor", id + "action.py");
            assertTrue(script + " is missing", Files.isRegularFile(script));
            assertTrue(script + " doesn't run rootabyssrose.py",
                    Files.readString(script).contains("scripts/reactor/rootabyssrose.py"));
        }
    }

    @Test
    public void clickingAnUnpaintedRosePaintsItAndCountsIt() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Reactor reactor = mock(Reactor.class);
        when(sm.hasQuest(ROSE_RED)).thenReturn(true);
        when(sm.getQRValue(ROSE_RED, "rose")).thenReturn("2");

        run(sm, reactor);

        verify(sm).setQRValue(ROSE_RED, "rose", "3");
        verify(reactor).increaseState();
        verify(reactor).broadcastChangeState();
        verify(sm).dispose();
    }

    @Test
    public void aPaintedRoseIsNotCountedAgain() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Reactor reactor = mock(Reactor.class);
        when(reactor.getState()).thenReturn((byte) 1);
        when(sm.hasQuest(ROSE_RED)).thenReturn(true);

        run(sm, reactor);

        verify(sm, never()).setQRValue(eq(ROSE_RED), eq("rose"), anyString());
        verify(reactor, never()).increaseState();
        verify(sm).dispose();
    }

    private static void run(ScriptManagerImpl sm, Reactor reactor) {
        try (var py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("reactor", reactor);
            py.exec("execfile(\"scripts/reactor/" + FIRST_ROSE + "action.py\")");
        }
    }
}
