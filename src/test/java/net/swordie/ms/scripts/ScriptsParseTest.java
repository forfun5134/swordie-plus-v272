package net.swordie.ms.scripts;

import net.swordie.ms.util.Util;
import org.junit.BeforeClass;
import org.junit.Test;
import org.python.core.CompileMode;
import org.python.core.CompilerFlags;
import org.python.core.ParserFacade;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.script.ScriptEngineManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/** Every script under scripts/ parses with the server's Jython, read with the charset ScriptManagerImpl reads it with. */
public class ScriptsParseTest {

    private static final Path SCRIPTS = Path.of("scripts");

    @BeforeClass
    public static void startEngine() {
        assertNotNull(new ScriptEngineManager().getEngineByName(ScriptManagerImpl.SCRIPT_ENGINE_NAME));
    }

    @Test
    public void everyScriptParses() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(SCRIPTS)) {
            files = walk.filter(p -> p.toString().endsWith(".py")).collect(Collectors.toList());
        }
        assertFalse(files.isEmpty());
        List<String> failed = files.parallelStream()
                .map(ScriptsParseTest::parseError)
                .filter(Objects::nonNull)
                .sorted()
                .collect(Collectors.toList());
        assertEquals(String.join("\n", failed), 0, failed.size());
    }

    @Test
    public void aSyntaxErrorIsCaught() {
        assertNotNull(parseError("broken.py", "if x\n    sm.dispose()\n"));
    }

    private static String parseError(Path file) {
        try {
            return parseError(file.toString(), Util.readFile(file.toString(), Charset.defaultCharset()));
        } catch (IOException e) {
            throw new UncheckedIOException(file.toString(), e);
        }
    }

    private static String parseError(String name, String source) {
        try {
            ParserFacade.parse(source, CompileMode.exec, name, new CompilerFlags());
            return null;
        } catch (RuntimeException e) {
            return name + ": " + e;
        }
    }
}
