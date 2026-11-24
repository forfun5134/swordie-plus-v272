package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;

/** An advancement done on completing a Kinesis quest gives the job and the items its start script gives. */
public class KinesisAdvanceOnCompleteTest {

    private static final int[] KINESIS_QUESTS = {22770, 22800, 22850};
    private static final Pattern GIVE_ITEM = Pattern.compile("sm[.]giveItem[(]([0-9]+)[)]");
    private static final Pattern JOB_ADVANCE = Pattern.compile("sm[.]jobAdvance[(]([0-9]+)[)]");

    private static int[] row(int questId) {
        return Arrays.stream(ClassQuestSetupModule.ADVANCE_ON_COMPLETE).filter(a -> a[0] == questId).findFirst()
                .orElseThrow(() -> new AssertionError("no row for quest " + questId));
    }

    private static Set<Integer> all(Pattern pattern, String script) {
        Set<Integer> found = new TreeSet<>();
        Matcher m = pattern.matcher(script);
        while (m.find()) {
            found.add(Integer.parseInt(m.group(1)));
        }
        return found;
    }

    @Test
    public void eachRowMatchesItsStartScript() throws IOException {
        for (int questId : KINESIS_QUESTS) {
            String script = Files.readString(Path.of(ServerConstants.SCRIPT_DIR, "quest", "q" + questId + "s.py"),
                    StandardCharsets.UTF_8);
            int[] row = row(questId);
            assertEquals("job of " + questId, all(JOB_ADVANCE, script), Set.of(row[2]));
            Set<Integer> items = new TreeSet<>();
            for (int i = 3; i < row.length; i++) {
                items.add(row[i]);
            }
            assertEquals("items of " + questId, all(GIVE_ITEM, script), items);
        }
    }

    @Test
    public void typeSGivesThePsyLimiterNotTheQueenMedal() {
        assertEquals(1_353_203, row(22850)[3]);
        assertEquals(4, row(22850).length);
    }
}
