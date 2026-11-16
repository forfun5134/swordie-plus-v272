package net.swordie.ms.connection.packet;

import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs every row of src/test/resources/golden/*.tsv: name, GMS log ref (file and time), opcode, expected hex,
 * builder key, arguments (i:int, s:text, b:flag, separated by ;), then an optional known divergence: a reason and our
 * current hex. The expected column stays the GMS bytes; a row with a divergence asserts that we still differ from them
 * in the documented way, and fails once we match ("divergence fixed: remove the marker") or differ some other way.
 * A new packet is one row; a new kind of packet also needs a builder in GoldenBuilders. Rows starting with # are skipped.
 */
public class GoldenRowsTest {

    private static final int COLUMNS = 5;
    private static final int ARGS = 5;
    private static final int DIVERGES = 6;
    private static final int OURS = 7;

    @Test
    public void everyRowMatches() throws IOException, URISyntaxException {
        Path dir = Paths.get(GoldenRowsTest.class.getResource("/golden").toURI());
        List<String> failures = new ArrayList<>();
        int rows = 0;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*.tsv")) {
            for (Path file : files) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    if (line.isBlank() || line.startsWith("#")) {
                        continue;
                    }
                    rows++;
                    String problem = check(line);
                    if (problem != null) {
                        failures.add(file.getFileName() + ": " + problem);
                    }
                }
            }
        }
        Assert.assertTrue("no golden rows found", rows > 0);
        Assert.assertTrue(failures.size() + " of " + rows + " rows failed:\n" + String.join("\n", failures), failures.isEmpty());
    }

    private static String check(String line) {
        String[] c = line.split("\t", -1);
        if (c.length < COLUMNS) {
            return "row has " + c.length + " columns, needs " + COLUMNS + ": " + line;
        }
        String name = c[0];
        String expected = c[3].replaceAll("\s+", "").toUpperCase();
        try {
            int opcode = Integer.decode(c[2].trim());
            String lead = String.format("%02X%02X", opcode & 0xff, (opcode >> 8) & 0xff);
            if (!expected.startsWith(lead)) {
                return name + ": expected bytes don't start with opcode " + c[2] + " (" + lead + ")";
            }
            List<Object> args = c.length > ARGS ? parseArgs(c[ARGS]) : List.of();
            String actual = PacketBytes.hex(GoldenBuilders.build(c[4].trim(), args)).replace(" ", "");
            return verdict(name, expected, actual, c);
        } catch (RuntimeException e) {
            return name + ": " + e;
        }
    }

    static String verdict(String name, String expected, String actual, String[] c) {
        String reason = c.length > DIVERGES ? c[DIVERGES].trim() : "";
        if (reason.isEmpty()) {
            return expected.equals(actual) ? null : name + ": expected " + expected + " but built " + actual;
        }
        if (expected.equals(actual)) {
            return name + ": divergence fixed: remove the marker (" + reason + ")";
        }
        String ours = c.length > OURS ? c[OURS].replaceAll("\s+", "").toUpperCase() : "";
        if (!ours.isEmpty() && !ours.equals(actual)) {
            return name + ": known divergence (" + reason + ") changed: GMS " + expected + ", documented " + ours + ", built " + actual;
        }
        return null;
    }

    private static List<Object> parseArgs(String text) {
        List<Object> args = new ArrayList<>();
        if (text.isBlank()) {
            return args;
        }
        for (String token : text.split(";(?=[isb]:)", -1)) {
            String value = token.substring(2);
            switch (token.charAt(0)) {
                case 'i' -> args.add(Integer.decode(value));
                case 's' -> args.add(value);
                case 'b' -> args.add(Boolean.parseBoolean(value));
                default -> throw new IllegalArgumentException("argument " + token + " needs an i:, s: or b: prefix");
            }
        }
        return args;
    }
}
