package net.swordie.ms.client.character;

import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** GMS caps Honor EXP at 9,999,999 and Fame at -99,999..99,999. */
public class HonorFameCapTest {

    @Test
    public void honorExpStopsAtTheCap() {
        CharacterStat cs = new CharacterStat(false);
        cs.setHonorExp(GameConstants.MAX_HONOR_EXP + 5);
        assertEquals(9_999_999, cs.getHonorExp());
    }

    @Test
    public void honorExpNeverGoesBelowZero() {
        CharacterStat cs = new CharacterStat(false);
        cs.setHonorExp(-10);
        assertEquals(0, cs.getHonorExp());
    }

    @Test
    public void honorExpUnderTheCapIsKept() {
        CharacterStat cs = new CharacterStat(false);
        cs.setHonorExp(1_234_567);
        assertEquals(1_234_567, cs.getHonorExp());
    }

    @Test
    public void addingPastIntMaxStillStopsAtTheCap() {
        assertEquals(9_999_999, GameConstants.capHonorExp((long) Integer.MAX_VALUE + 9_999_999));
    }

    @Test
    public void fameStopsAtBothEnds() {
        CharacterStat cs = new CharacterStat(false);
        cs.setPop(100_000);
        assertEquals(99_999, cs.getPop());
        cs.setPop(-100_000);
        assertEquals(-99_999, cs.getPop());
        cs.setPop(42);
        assertEquals(42, cs.getPop());
    }
}
