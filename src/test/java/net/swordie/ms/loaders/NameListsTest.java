package net.swordie.ms.loaders;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** The committed name lists are what a dat build writes from the game data: UTF-8, with no letters lost to '?'. */
public class NameListsTest {

    private static final String[] LISTS = {"Eqp", "Use", "Ins", "Etc", "Cash", "Skill", "Mob", "Npc", "Map"};
    private static final Pattern LOST_LETTER = Pattern.compile("\\?\\p{L}");

    private static String read(String name) throws Exception {
        Path file = Paths.get("resources", name + ".txt");
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(Files.readAllBytes(file))).toString();
        } catch (CharacterCodingException e) {
            fail(file + " is not UTF-8: " + e);
            return null;
        }
    }

    @Test
    public void listsAreUtf8WithoutLostLetters() throws Exception {
        List<String> bad = new ArrayList<>();
        for (String name : LISTS) {
            for (String line : read(name).split("\r?\n")) {
                if (line.indexOf('�') >= 0 || LOST_LETTER.matcher(line).find()) {
                    bad.add(name + ": " + line);
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    @Test
    public void accentedNamesKeepTheirLetters() throws Exception {
        assertTrue(List.of(read("Cash").split("\r?\n")).contains("5002831 - Lil Übel"));
        assertTrue(List.of(read("Etc").split("\r?\n")).contains("4210012 - Eternal Fiancé Ring"));
    }
}
