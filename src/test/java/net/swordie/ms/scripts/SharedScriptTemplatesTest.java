package net.swordie.ms.scripts;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Scripts that were one template with their own name or id run a shared body: each is only its notes, the values the
 * body reads (one line each) and the execfile.
 */
public class SharedScriptTemplatesTest {

    private record Template(String body, int users, List<String> values) {
    }

    private static final List<Template> TEMPLATES = List.of(
            new Template("item/_mount_coupon.py", 287, List.of("MOUNT")),
            new Template("item/_mount_coupon_body.py", 40, List.of("MOUNT")),
            new Template("item/_mount_skill_coupon.py", 258, List.of("mount", "MOUNT")),
            new Template("item/_damage_skin_coupon.py", 243, List.of("SKIN", "SKIN_NAME")),
            new Template("item/_soul_fragments.py", 47, List.of("souls", "FRAGMENT")),
            new Template("quest/_medal_quest.py", 72, List.of("medal")),
            new Template("quest/_haven_weekly.py", 45, List.of("ITEMS", "EXP")),
            new Template("npc/_afterland_lock.py", 12, List.of("NPC")));

    private static final Pattern EXECFILE = Pattern.compile("execfile\\(\"(scripts/[^\"]+)\"\\)");

    private static List<String> code(Path script) throws IOException {
        return Files.readAllLines(script).stream().map(String::strip)
                .filter(l -> !l.isEmpty() && !l.startsWith("#")).toList();
    }

    @Test
    public void eachUserGivesTheValuesAndRunsTheBody() throws IOException {
        for (Template t : TEMPLATES) {
            Path body = Path.of("scripts", t.body());
            assertTrue(body.toString(), Files.isRegularFile(body));
            String call = "execfile(\"scripts/" + t.body() + "\")";
            List<Path> users;
            try (Stream<Path> files = Files.list(body.getParent())) {
                users = files.filter(p -> p.toString().endsWith(".py"))
                        .filter(p -> !p.getFileName().toString().startsWith("_")).filter(p -> {
                    try {
                        return code(p).contains(call);
                    } catch (IOException e) {
                        throw new IllegalStateException(e);
                    }
                }).toList();
            }
            assertEquals(t.body(), t.users(), users.size());
            for (Path user : users) {
                List<String> lines = code(user);
                assertEquals(user.toString(), t.values().size() + 1, lines.size());
                for (int i = 0; i < t.values().size(); i++) {
                    assertTrue(user + ": " + lines.get(i), lines.get(i).startsWith(t.values().get(i) + " = "));
                }
                assertEquals(user.toString(), call, lines.get(t.values().size()));
            }
        }
    }

    @Test
    public void theBodiesReadTheirValues() throws IOException {
        for (Template t : TEMPLATES) {
            String text = String.join("\n", codeRun(Path.of("scripts", t.body())));
            for (String value : t.values()) {
                assertTrue(t.body() + " reads " + value, text.matches("(?s).*\\b" + value + "\\b.*"));
            }
        }
    }

    private static List<String> codeRun(Path script) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String line : code(script)) {
            Matcher m = EXECFILE.matcher(line);
            lines.addAll(m.matches() ? codeRun(Path.of(m.group(1))) : List.of(line));
        }
        return lines;
    }
}
