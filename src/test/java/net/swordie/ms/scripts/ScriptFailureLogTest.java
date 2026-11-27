package net.swordie.ms.scripts;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.MockUtil;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.script.Compilable;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/** A script that fails logs its failure line and stack trace with packet logging off; a stopped script logs none. */
public class ScriptFailureLogTest {

    private static final String NAME = "q100000s";

    private final ScriptEngine engine = new ScriptEngineManager().getEngineByName(ScriptManagerImpl.SCRIPT_ENGINE_NAME);
    private final boolean debug = Server.DEBUG;
    private final List<String> errors = new CopyOnWriteArrayList<>();
    private final AbstractAppender appender = new AbstractAppender("script-failure-test", null, null, true,
            Property.EMPTY_ARRAY) {
        @Override
        public void append(LogEvent event) {
            if (event.getLevel() == Level.ERROR) {
                errors.add(event.getMessage().getFormattedMessage());
            }
        }
    };
    private ScriptManagerImpl sm;

    @Before
    public void setUp() {
        Server.DEBUG = false;
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        sm = new ScriptManagerImpl(chr);
        appender.start();
        ((Logger) ScriptManagerImpl.log).addAppender(appender);
    }

    @After
    public void restore() {
        ((Logger) ScriptManagerImpl.log).removeAppender(appender);
        appender.stop();
        Server.DEBUG = debug;
    }

    private String fail(ScriptException e) throws Exception {
        Method failed = ScriptManagerImpl.class.getDeclaredMethod("scriptFailed", ScriptException.class, String.class,
                ScriptType.class, boolean.class);
        failed.setAccessible(true);
        return (String) failed.invoke(sm, e, NAME, ScriptType.Quest, false);
    }

    @Test
    public void aFailedScriptLogsWhyWithoutPacketLogging() throws Exception {
        var compiled = ((Compilable) engine).compile("x = 1\ny = undefined_name\n");
        ScriptException e = assertThrows(ScriptException.class, () -> compiled.eval(engine.createBindings()));
        assertEquals("error", fail(e));
        assertEquals(List.of("Script q100000s failed: NameError: name 'undefined_name' is not defined (line 2)",
                "ScriptManagerImpl.runScript"), errors);
    }

    @Test
    public void aStoppedScriptLogsNoFailure() throws Exception {
        ScriptException e = new ScriptException(new NullPointerException(ScriptManagerImpl.INTENDED_NPE_MSG));
        assertTrue(fail(e).startsWith("stopped"));
        assertTrue(errors.isEmpty());
    }
}
