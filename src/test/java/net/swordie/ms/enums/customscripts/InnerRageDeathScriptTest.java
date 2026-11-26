package net.swordie.ms.enums.customscripts;

import net.swordie.ms.ServerConstants;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Calm Before the Storm (23221, the Demon Avenger 4th job): the hand-in is at Mastema (2151009), who stands hidden in
 * the Resistance HQ (310010000). Defeating Inner Rage (9001058) sends the player there, as the Demon Slayer's past self
 * does for True Awakening (23219); before, the player was left in the fight room with nothing to hand in to.
 */
public class InnerRageDeathScriptTest {

    private static final int INNER_RAGE = 9001058;

    private static String script(String folder, String name) throws IOException {
        return Files.readString(Path.of(ServerConstants.SCRIPT_DIR, folder, name + ".py"), StandardCharsets.UTF_8);
    }

    @Test
    public void innerRageHasADeathScript() {
        assertEquals("die_innerRage", CustomMobDeathScript.getScriptNameByTemplateId(INNER_RAGE));
    }

    @Test
    public void theDeathScriptSendsThePlayerToMastema() throws IOException {
        assertTrue(script("field", "die_innerRage").contains("warpInstanceOut(310010000)"));
    }

    @Test
    public void theQuestStartsInTheGmsFightMap() throws IOException {
        // 924020020: onUserEnter da_JobChange4 (spawns Inner Rage), forcedReturn 310010000
        assertTrue(script("quest", "q23221s").contains("warpInstanceIn(924020020"));
    }
}
