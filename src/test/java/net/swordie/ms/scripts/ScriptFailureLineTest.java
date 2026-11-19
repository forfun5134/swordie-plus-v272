package net.swordie.ms.scripts;

import org.junit.Test;

import javax.script.Compilable;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/** A script that can't be parsed logs the compile line; one that raises while it runs logs its error and line. */
public class ScriptFailureLineTest {

    private static final String NAME = "q100000s";
    private final ScriptEngine engine = new ScriptEngineManager().getEngineByName(ScriptManagerImpl.SCRIPT_ENGINE_NAME);

    private ScriptException compileError(String script) {
        return assertThrows(ScriptException.class, () -> ((Compilable) engine).compile(script));
    }

    private ScriptException runError(String script) throws ScriptException {
        var compiled = ((Compilable) engine).compile(script);
        return assertThrows(ScriptException.class, () -> compiled.eval(engine.createBindings()));
    }

    @Test
    public void aSyntaxErrorIsACompileError() {
        ScriptException e = compileError("x = 1\nif x\n    y = 2\n");

        assertEquals("Unable to compile script q100000s!", ScriptManagerImpl.failureLine(e, NAME, true));
        assertEquals("Unable to compile script q100000s!", ScriptManagerImpl.failureLine(e, NAME, false));
    }

    @Test
    public void aSyntaxErrorRaisedWhileRunningIsStillACompileError() throws ScriptException {
        ScriptException e = runError("exec 'if x'\n");

        assertEquals("Unable to compile script q100000s!", ScriptManagerImpl.failureLine(e, NAME, false));
    }

    @Test
    public void aNameErrorIsARuntimeErrorWithItsLine() throws ScriptException {
        ScriptException e = runError("x = 1\ny = undefined_name\n");

        assertEquals("Script q100000s failed: NameError: name 'undefined_name' is not defined (line 2)",
                ScriptManagerImpl.failureLine(e, NAME, false));
    }

    @Test
    public void aRuntimeErrorNamesTheInnermostLineAndFunction() throws ScriptException {
        ScriptException e = runError("def reward(d):\n    return d['missing']\n\nreward({})\n");

        assertEquals("Script q100000s failed: KeyError: 'missing' (line 2, in reward)",
                ScriptManagerImpl.failureLine(e, NAME, false));
    }

    @Test
    public void aJavaExceptionFromACalledMethodIsARuntimeError() throws ScriptException {
        ScriptException e = runError("from java.util import Objects\nObjects.requireNonNull(None, 'no npc')\n");

        assertEquals("Script q100000s failed: java.lang.NullPointerException: no npc (line 2)",
                ScriptManagerImpl.failureLine(e, NAME, false));
    }
}
