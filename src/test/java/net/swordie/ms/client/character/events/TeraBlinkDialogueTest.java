package net.swordie.ms.client.character.events;

import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.events.RunOverrides;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Spiegelmann's mission lines: the shipped table names only moments his script speaks, for missions that exist.
 */
public class TeraBlinkDialogueTest {
    private final BurningEventData shipped = BurningEventData.load();

    private static final int LAST_MISSION = 20;
    private static final Set<String> MOMENTS = Set.of("say", "offer", "guide_ask", "guide", "no", "met", "remind",
            "done");
    private static final String OBJECTIVE_REMINDER = "remind:";
    /** the missions the video shows starting with a Yes/No */
    private static final int[] OFFERED = {0, 10, 16, 19, 20};
    private static final int POTION_MISSION = 1;

    @Test
    public void everyRowIsAMomentTheScriptSpeaksForAMissionThatExists() {
        for (DataTable.Row row : DataTable.read(TeraBlinkDialogue.TABLE).rows()) {
            int mission = row.i("mission");
            String moment = row.str("moment").trim();
            assertTrue("line " + row.line(), mission >= 0 && mission <= LAST_MISSION);
            assertFalse("line " + row.line(), row.str("text").isBlank());
            assertTrue("line " + row.line(), row.has("source"));
            if (moment.startsWith(OBJECTIVE_REMINDER)) {
                assertNotNull("line " + row.line(),
                        TeraObjective.byKey(moment.substring(OBJECTIVE_REMINDER.length())));
            } else {
                assertTrue("line " + row.line() + ": " + moment, MOMENTS.contains(moment));
            }
        }
    }

    @Test
    public void aMissionAsksAtMostOneQuestionBeforeItStarts() {
        for (int mission = 0; mission <= LAST_MISSION; mission++) {
            int offers = TeraBlinkDialogue.lines(shipped, mission, "offer").size();
            int guides = TeraBlinkDialogue.lines(shipped, mission, "guide_ask").size();
            assertTrue("mission " + mission, offers + guides <= 1);
        }
        for (int mission : OFFERED) {
            assertEquals("mission " + mission, 1, TeraBlinkDialogue.lines(shipped, mission, "offer").size());
        }
    }

    @Test
    public void lineBreaksAreRealOnesAndAMissingMomentIsEmpty() {
        assertTrue(TeraBlinkDialogue.lines(shipped, POTION_MISSION, "remind").get(0).contains("\r\n"));
        assertTrue(TeraBlinkDialogue.lines(shipped, POTION_MISSION, "met").isEmpty());
    }

    @Test
    public void aRunsLinesReplaceTheMomentWhole() {
        BurningEventData view = shipped.with(RunOverrides.of(Map.of(), Map.of("13:remind", List.of("Keep going.")), null));
        assertEquals(List.of("Keep going."), TeraBlinkDialogue.lines(view, 13, "remind"));
        assertEquals(TeraBlinkDialogue.lines(shipped, 13, "guide"), TeraBlinkDialogue.lines(view, 13, "guide"));
    }
}
