package net.swordie.ms.client.character;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** GMS keeps Fame between -99,999 and 99,999. */
public class FameCapTest {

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
