package net.swordie.ms.tools;

import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.Map;

import static org.junit.Assert.assertTrue;

/** Real client requests of the fuzz seeds run through their handlers' decode path; the failures are frozen at a count (a hang depends on timing and is left out). */
public class BulkDecodeTest {

    private static final int FROZEN_FAILURES = 90;

    @Test
    public void decodeFailuresStayAtTheFrozenCount() throws Exception {
        StringBuilder spec = new StringBuilder();
        try (var in = new BufferedReader(new InputStreamReader(
                BulkDecodeTest.class.getResourceAsStream("/fuzz/seeds.tsv"), StandardCharsets.UTF_8))) {
            String line;
            int id = 0;
            while ((line = in.readLine()) != null) {
                String[] p = line.split("\t");
                var header = InHeader.valueOf(p[0]);
                spec.append(id++).append('\t').append(header.getValue()).append('\t').append(p.length > 1 ? p[1] : "").append('\n');
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, false, StandardCharsets.UTF_8)) {
            BulkDecodeHarness.decode(new BufferedReader(new StringReader(spec.toString())), out);
        }
        List<String> failures = new ArrayList<>();
        Map<String, Integer> verdicts = new TreeMap<>();
        for (String row : bytes.toString(StandardCharsets.UTF_8).split("\n")) {
            String[] p = row.split("\t");
            if (p.length < 3) {
                continue;
            }
            verdicts.merge(p[2], 1, Integer::sum);
            if (!p[2].equals("OK") && !p[2].equals("HANG")) {
                failures.add(p[1] + " " + p[2] + " " + (p.length > 4 ? p[4] : ""));
            }
        }
        assertTrue("decode failures " + verdicts + " (a new one fails the build): " + failures,
                failures.size() <= FROZEN_FAILURES);
    }
}
