package net.swordie.ms.util;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Generated files that git tracks are written only when their bytes change, as UTF-8 in the file's own line endings. */
public class WriteTextIfChangedTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    public void newFileIsUtf8WithCrLf() throws Exception {
        Path file = tmp.getRoot().toPath().resolve("Cash.txt");
        assertTrue(Util.writeTextIfChanged(file, "5002831 - Lil Übel\n\n"));
        assertArrayEquals(utf8("5002831 - Lil Übel\r\n\r\n"), Files.readAllBytes(file));
    }

    @Test
    public void sameContentIsNotRewritten() throws Exception {
        Path file = tmp.getRoot().toPath().resolve("Etc.txt");
        Files.write(file, utf8("4210012 - Eternal Fiancé Ring\r\n\r\n"));
        FileTime old = FileTime.from(Instant.ofEpochMilli(1_000_000_000_000L));
        Files.setLastModifiedTime(file, old);
        assertFalse(Util.writeTextIfChanged(file, "4210012 - Eternal Fiancé Ring\n\n"));
        assertFalse(Util.writeTextIfChanged(file, "4210012 - Eternal Fiancé Ring\r\n\r\n"));
        assertEquals(old, Files.getLastModifiedTime(file));
    }

    @Test
    public void lfFileKeepsLf() throws Exception {
        Path file = tmp.getRoot().toPath().resolve("Use.txt");
        Files.write(file, utf8("2000004 - Elixir\n\n"));
        FileTime old = FileTime.from(Instant.ofEpochMilli(1_000_000_000_000L));
        Files.setLastModifiedTime(file, old);
        assertFalse(Util.writeTextIfChanged(file, "2000004 - Elixir\n\n"));
        assertEquals(old, Files.getLastModifiedTime(file));
        assertTrue(Util.writeTextIfChanged(file, "2000004 - Elixir\n2000005 - Power Elixir\n\n"));
        assertArrayEquals(utf8("2000004 - Elixir\n2000005 - Power Elixir\n\n"), Files.readAllBytes(file));
    }

    @Test
    public void changedContentIsWritten() throws Exception {
        Path file = tmp.getRoot().toPath().resolve("Eqp.txt");
        Files.write(file, utf8("1803151 - Lil ?bel's Staff\r\n\r\n"));
        assertTrue(Util.writeTextIfChanged(file, "1803151 - Lil Übel's Staff\n\n"));
        assertArrayEquals(utf8("1803151 - Lil Übel's Staff\r\n\r\n"), Files.readAllBytes(file));
    }
}
