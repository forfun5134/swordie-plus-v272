package net.swordie.ms.client.character.runestones;

import net.swordie.ms.constants.SkillConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A wrong rune arrow ends the try with the short cooldown GMS shows (Adele Skills.txt 13:02:56: r=80002303 t=3000). */
public class RuneStoneFailedArrowTest {

    @Test
    public void aWrongArrowIsOneThatDiffersFromTheSetAtThatIndex() {
        int[] set = {2, 3, 0, 0};
        assertFalse(RuneStone.isWrongArrow(set, 0, 2));
        assertTrue(RuneStone.isWrongArrow(set, 0, 1));
        assertTrue(RuneStone.isWrongArrow(set, 3, 3));
    }

    @Test
    public void noSetOrAnIndexOutsideItIsNotJudged() {
        assertFalse(RuneStone.isWrongArrow(null, 0, 1));
        assertFalse(RuneStone.isWrongArrow(new int[]{2, 3}, 2, 1));
        assertFalse(RuneStone.isWrongArrow(new int[]{2, 3}, -1, 1));
    }

    @Test
    public void theFailedRuneCooldownIsTheShortSealedRunePowerShownForThreeSeconds() {
        assertEquals(80002303, RuneStone.FAILED_RUNE_POWER);
        assertEquals(3000, RuneStone.FAILED_RUNE_COOLDOWN_MS);
        assertTrue(SkillConstants.isShowCooltimeInBuffBarSkill(RuneStone.FAILED_RUNE_POWER));
        assertTrue(SkillConstants.isInternalCooltime(RuneStone.FAILED_RUNE_POWER));
    }

    @Test
    public void everyRuneArrowSetHasFourArrowsInTheClientsRange() {
        for (RuneStoneArrows set : RuneStoneArrows.values()) {
            assertEquals(4, set.getArrows().length);
            for (int a : set.getArrows()) {
                assertTrue(a >= 0 && a <= 3);
            }
        }
    }
}
