package net.swordie.ms;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** server.properties edits keep every other line, comment, the order and the line ends. */
public class ServerPropertiesFileTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String FILE = "# Ports\r\nnet.loginPort=8484\r\n\r\n# Sign-ups\r\n#web.registration=true\r\n"
            + "web.accountsPerHour = 3\r\ndb.password=hunter22\r\n";

    private static Map<String, String> changes(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }

    private static Properties parse(String text) throws Exception {
        Properties p = new Properties();
        p.load(new StringReader(text));
        return p;
    }

    @Test
    public void replacesInPlaceAndKeepsTheRest() {
        String out = ServerPropertiesFile.apply(FILE, changes("web.accountsPerHour", "5"));
        assertEquals(FILE.replace("web.accountsPerHour = 3", "web.accountsPerHour=5"), out);
    }

    @Test
    public void newKeysGoAtTheEndWithTheFilesLineEnds() {
        assertEquals(FILE + "web.registration=false\r\n",
                ServerPropertiesFile.apply(FILE, changes("web.registration", "false")));
        String lf = FILE.replace("\r\n", "\n");
        assertEquals(lf + "web.registration=false\n", ServerPropertiesFile.apply(lf, changes("web.registration", "false")));
        assertEquals("a=1\nb=2\n", ServerPropertiesFile.apply("a=1", changes("b", "2")).replace("\r\n", "\n"));
        assertEquals("b=2\r\n", ServerPropertiesFile.apply("", changes("b", "2")));
    }

    @Test
    public void nullRemovesTheLine() {
        String out = ServerPropertiesFile.apply(FILE, changes("net.loginPort", null));
        assertEquals(FILE.replace("net.loginPort=8484\r\n", ""), out);
        assertEquals(FILE, ServerPropertiesFile.apply(FILE, changes("web.registration", null)));
    }

    @Test
    public void duplicatesAndContinuationsBecomeOneLine() throws Exception {
        String text = "a=1\nlist=x,\\\n  y,\\\n  z\nb=2\na=3\n";
        String out = ServerPropertiesFile.apply(text, changes("list", "q", "a", "9"));
        assertEquals("a=9\nlist=q\nb=2\n", out);
        assertEquals("9", parse(out).getProperty("a"));
    }

    @Test
    public void valuesReadBackAsWritten() throws Exception {
        Map<String, String> c = new HashMap<>();
        c.put("data.wzDir", "C:\\Games\\Maple wz");
        c.put("text.label", " caf\u00e9 # not a comment");
        Properties p = parse(ServerPropertiesFile.apply("", c));
        assertEquals("C:\\Games\\Maple wz", p.getProperty("data.wzDir"));
        assertEquals(" caf\u00e9 # not a comment", p.getProperty("text.label"));
    }

    @Test
    public void aFailedMoveLeavesNoTempFile() throws Exception {
        Path file = tmp.getRoot().toPath().resolve("server.properties");
        Files.createDirectories(file.resolve("in-the-way"));
        assertThrows(IOException.class, () -> ServerPropertiesFile.write(file, Map.of("a.b", "1")));
        assertFalse(Files.exists(file.resolveSibling("server.properties.tmp")));
    }

    @Test
    public void writeIsAtomicAndKeepsOneBackup() throws Exception {
        Path file = tmp.getRoot().toPath().resolve("server.properties");
        Files.writeString(file, FILE, StandardCharsets.ISO_8859_1);
        ServerPropertiesFile.write(file, changes("net.loginPort", "9000"));
        ServerPropertiesFile.write(file, changes("net.loginPort", "9001"));
        Path backup = file.resolveSibling("server.properties" + ServerPropertiesFile.BACKUP_SUFFIX);
        assertEquals(FILE, Files.readString(backup, StandardCharsets.ISO_8859_1));
        assertEquals(FILE.replace("8484", "9001"), Files.readString(file, StandardCharsets.ISO_8859_1));
        assertFalse(Files.exists(file.resolveSibling("server.properties.tmp")));
        assertEquals("hunter22", ServerPropertiesFile.read(file).getProperty("db.password"));
    }

    @Test
    public void writeMakesTheFileWhenThereIsNone() throws Exception {
        Path file = tmp.getRoot().toPath().resolve("server.properties");
        ServerPropertiesFile.write(file, changes("game.deathPenalty", "true"));
        assertEquals("true", ServerPropertiesFile.read(file).getProperty("game.deathPenalty"));
        assertFalse(Files.exists(file.resolveSibling("server.properties" + ServerPropertiesFile.BACKUP_SUFFIX)));
        assertNull(ServerPropertiesFile.read(tmp.getRoot().toPath().resolve("none.properties")).getProperty("a"));
        assertTrue(ServerPropertiesFile.keyOf("  # a=1") == null && "a.b".equals(ServerPropertiesFile.keyOf("a.b: 2")));
    }
}
