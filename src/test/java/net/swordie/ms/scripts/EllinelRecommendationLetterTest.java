package net.swordie.ms.scripts;

import net.swordie.ms.ServerConstants;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The class versions of Ellinel Fairy Academy whose Quest.wz Act 1 takes the Recommendation Letter (4032375, count -1)
 * get it when they start, as on GMS (Act 0 is empty), not from the shared end at Fanzy.
 */
public class EllinelRecommendationLetterTest {

    private static final int[] LETTER_QUESTS = {32150, 32152, 32153, 32154, 32155};
    private static final String LETTER = "RECOMMENDATION_LETTER = 4032375";
    private static final String GIVE = "sm.giveItem(RECOMMENDATION_LETTER)";
    private static final String START = "sm.startQuest(parentID)";

    private static String script(String name) throws IOException {
        return Files.readString(Path.of(ServerConstants.SCRIPT_DIR, "quest", name + ".py"), StandardCharsets.UTF_8);
    }

    @Test
    public void theStartGivesTheLetterBeforeTheQuestStarts() throws IOException {
        for (int quest : LETTER_QUESTS) {
            String start = script("q" + quest + "s");
            assertTrue(quest + " names the letter", start.contains(LETTER));
            int give = start.indexOf(GIVE);
            assertTrue(quest + " gives the letter", give >= 0);
            assertTrue(quest + " gives it before the start", give < start.indexOf(START));
        }
    }

    @Test
    public void theSharedEndGivesNoLetter() throws IOException {
        String end = script("_ellinel_fanzy_end");
        assertFalse(end.contains("giveItem"));
        assertFalse(end.contains("4032375"));
    }
}
