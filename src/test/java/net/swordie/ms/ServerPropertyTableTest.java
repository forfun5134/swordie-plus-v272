package net.swordie.ms;

import net.swordie.ms.ServerPropertyTable.Setting;
import net.swordie.ms.ServerPropertyTable.Type;
import net.swordie.ms.client.character.TestCharacterKit;
import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** The launcher's server.properties table: only keys the server reads, no secrets, values checked by type. */
public class ServerPropertyTableTest {

    private static final Set<String> SECTIONS = Set.of("Network", "Accounts and admin", "Events", "Gameplay", "Updates",
            "Logs", "Web", "Other");
    private static final Pattern SECRET = Pattern.compile(
            "(?i)pass|token|secret|api_?key|servicekey|jdbc|webhook|keystore|https(cert|key)|^db\\.(url|user)");
    private static final Pattern PRIVATE_TOOL = Pattern.compile(
            "(?i)^(bots?|probe|codex|trace|driver|mcp|plus-?mcp|debug|switch)\\.|socialbot|harness");
    /**
     * Keys the server runs as a program, sends to clients or launchers as a file or download, fetches from, or writes
     * the database to: hand-edit only, an admin token must never choose them.
     */
    private static final Set<String> HAND_EDIT_ONLY = Set.of("control.mvn", "db.backup.mysqldump", "client.hookUrl",
            "client.hookSha256", "db.backup.dir", "data.datDir", "data.clientDir", "test.hotfixFile",
            "test.patternFile", "codex.ollamaUrl", "codex.gitLabUrl", "bots.journeyDir", "bots.probeDir");
    /** Names that point at a program, a file, a folder or a download; only these few may be in the table. */
    private static final Pattern RUN_OR_FILE = Pattern.compile(
            "(?i)(url|uri|dir|folder|file|path|exe|cmd|command|program|mvn|maven|mysqldump|hook|dll|sha256|script)");
    private static final Set<String> SAFE_RUN_OR_FILE = Set.of("data.wzDir", "ui.mapleGuidesUrl");

    private static Map<String, Setting> table() {
        return ServerPropertyTable.build(DataTable.read(ServerPropertyTable.TABLE));
    }

    @Test
    public void everyRowIsComplete() {
        Map<String, Setting> table = table();
        assertTrue(table.size() > 20);
        for (Setting s : table.values()) {
            assertTrue(s.key(), SECTIONS.contains(s.section()));
            assertFalse(s.key(), s.label().isEmpty());
            assertTrue(s.key(), s.description().endsWith("."));
            assertEquals(s.key(), s.type() == Type.CHOICE, !s.choices().isEmpty());
        }
        assertEquals(Type.LIST, table.get("test.allClassesAccounts").type());
        assertTrue(table.get("update.pullSource").simple());
    }

    @Test
    public void noSecretOrPrivateToolKeys() {
        for (String key : table().keySet()) {
            assertFalse(key + " looks like a secret", SECRET.matcher(key).find());
            assertFalse(key + " is for private tools", PRIVATE_TOOL.matcher(key).find());
            assertTrue(key + " is a test switch",
                    !key.startsWith("test.") || key.equals(TestCharacterKit.ACCOUNTS_SETTING));
        }
    }

    @Test
    public void noProgramFileOrDownloadKeys() {
        Map<String, Setting> table = table();
        for (String key : table.keySet()) {
            assertFalse(key + " is hand-edit only", HAND_EDIT_ONLY.contains(key));
            assertTrue(key + " names a program, file or download", !RUN_OR_FILE.matcher(key).find()
                    || SAFE_RUN_OR_FILE.contains(key));
        }
        assertEquals(Type.URL, table.get("ui.mapleGuidesUrl").type());
    }

    @Test
    public void everyKeyIsReadByTheServer() throws IOException {
        List<String> sources = new ArrayList<>();
        // the sources are Java and Kotlin (the Kotlin rewrite moves class after class into src/main/kotlin)
        for (String root : List.of("java", "kotlin")) {
            try (Stream<Path> files = Files.walk(Path.of("src", "main", root))) {
                for (Path p : files.filter(f -> f.toString().endsWith(".java") || f.toString().endsWith(".kt"))
                        .toList()) {
                    String text = Files.readString(p);
                    if (text.contains("ServerSettings.get")) {
                        sources.add(text);
                    }
                }
            }
        }
        for (String key : table().keySet()) {
            assertTrue(key + " isn't read through ServerSettings in src/main", isRead(key, sources));
        }
    }

    /** The key as one string literal, or as a literal prefix and suffix (ChallengerSeason's PREFIX + "season"). */
    private static boolean isRead(String key, List<String> sources) {
        for (String text : sources) {
            if (text.contains('"' + key + '"')) {
                return true;
            }
            for (int i = key.indexOf('.'); i > 0; i = key.indexOf('.', i + 1)) {
                if (text.contains('"' + key.substring(0, i + 1) + '"') && text.contains('"' + key.substring(i + 1) + '"')) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    public void valuesAreCheckedByType() {
        Setting bool = new Setting("a.flag", Type.BOOL, List.of(), "Other", false, false, "A", "A.");
        assertEquals("true", bool.normalize(" TRUE "));
        assertThrows(IllegalArgumentException.class, () -> bool.normalize("yes"));
        Setting num = new Setting("a.number", Type.INT, List.of(), "Other", false, false, "A", "A.");
        assertEquals("12", num.normalize("12"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> num.normalize("12x"));
        assertTrue(e.getMessage().contains("a.number"));
        assertThrows(IllegalArgumentException.class, () -> num.normalize("99999999999"));
        Setting big = new Setting("a.long", Type.LONG, List.of(), "Other", false, false, "A", "A.");
        assertEquals("99999999999", big.normalize("99999999999"));
        Setting choice = new Setting("a.mode", Type.CHOICE, List.of("log", "hold"), "Other", false, false, "A", "A.");
        assertEquals("hold", choice.normalize("hold"));
        assertThrows(IllegalArgumentException.class, () -> choice.normalize("drop"));
        Setting list = new Setting("a.list", Type.LIST, List.of(), "Other", false, false, "A", "A.");
        assertEquals("1,22,3", list.normalize(" 1, 22 ,,3 "));
        Setting text = new Setting("a.text", Type.TEXT, List.of(), "Other", false, false, "A", "A.");
        assertEquals("C:\\Games\\wz", text.normalize("C:\\Games\\wz"));
        assertThrows(IllegalArgumentException.class, () -> text.normalize("one\ntwo=3"));
        Setting url = new Setting("a.url", Type.URL, List.of(), "Other", false, false, "A", "A.");
        assertEquals("https://example.com/guide?x=1", url.normalize(" https://example.com/guide?x=1 "));
        assertEquals("HTTP://example.com", url.normalize("HTTP://example.com"));
        for (String bad : List.of("javascript:alert(1)", "file:///C:/x.exe", "ftp://example.com/a", "example.com",
                "https://", "https://bob:pw@example.com/", "")) {
            assertThrows(bad, IllegalArgumentException.class, () -> url.normalize(bad));
        }
    }
}
