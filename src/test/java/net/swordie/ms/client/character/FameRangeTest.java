package net.swordie.ms.client.character;

import org.junit.Assert;
import org.junit.Test;

/** Fame past a short's range stays what it is (it used to wrap at 32,767). */
public class FameRangeTest {

    @Test
    public void fameAbove32767IsKept() {
        CharacterStat cs = new CharacterStat(true);
        cs.setPop(40_000);
        Assert.assertEquals(40_000, cs.getPop());
    }

    @Test
    public void fameBelowMinus32768IsKept() {
        CharacterStat cs = new CharacterStat(true);
        cs.setPop(-40_000);
        Assert.assertEquals(-40_000, cs.getPop());
    }
}
