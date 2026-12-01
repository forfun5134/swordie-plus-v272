package net.swordie.ms.client;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/** No script calls an Account method that doesn't exist: such a call fails when an NPC is opened. */
public class ScriptAccountCallsTest {

    private static final Pattern ACCOUNT_CALL = Pattern.compile("getAccount[(][)][.]([A-Za-z0-9_]+)[(]");

    @Test
    public void scriptsOnlyCallAccountMethodsThatExist() throws IOException {
        List<String> accountMethods = Arrays.stream(Account.class.getMethods()).map(m -> m.getName())
                .collect(Collectors.toList());
        List<String> missing = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Paths.get("scripts"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".py")).collect(Collectors.toList())) {
                Matcher m = ACCOUNT_CALL.matcher(Files.readString(file));
                while (m.find()) {
                    if (!accountMethods.contains(m.group(1))) {
                        missing.add(file + " calls Account." + m.group(1));
                    }
                }
            }
        }
        assertTrue(missing.toString(), missing.isEmpty());
    }
}
