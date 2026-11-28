package net.swordie.ms.constants;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Will's phase change (die_willP1 / die_willP2) goes to the next phase map of the same mode. */
public class WillNextFieldTest {

    private static final int PROBE_HOME = 180010003;

    @Test
    public void eachPhaseLeadsToTheNextOfItsMode() {
        for (int[] fields : BossConstants.WILL_FIELDS) {
            assertEquals(fields[1], BossConstants.getWillNextField(fields[0]));
            assertEquals(fields[2], BossConstants.getWillNextField(fields[1]));
            assertEquals(0, BossConstants.getWillNextField(fields[2]));
        }
    }

    @Test
    public void willOutsideHisMapsGoesNowhere() {
        assertEquals(0, BossConstants.getWillNextField(PROBE_HOME));
    }

    @Test
    public void everyNextPhaseMapIsInTheData() {
        GameDataAssume.wz();
        for (int[] fields : BossConstants.WILL_FIELDS) {
            for (int i = 0; i < fields.length - 1; i++) {
                int next = BossConstants.getWillNextField(fields[i]);
                Path map = Path.of(ServerConstants.WZ_DIR, "Map.wz", "Map", "Map" + next / 100_000_000, next + ".img.xml");
                assertTrue("no map " + next, Files.isRegularFile(map));
            }
        }
    }
}
