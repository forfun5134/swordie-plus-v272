package net.swordie.ms.loaders;

import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class HexaCoreDataTest {

    @Before
    public void v272Data() {
        GameDataAssume.wz();
        Assume.assumeTrue("the game data is older than v272",
                HexaCoreData.getSolErdaSlotMax(290) > HexaCoreData.getSolErdaSlotMax(260));
    }

    @Test
    public void theSolErdaCapGrowsWithTheLevel() {
        assertEquals(20, HexaCoreData.getSolErdaSlotMax(260));
        assertEquals(20, HexaCoreData.getSolErdaSlotMax(274));
        assertEquals(25, HexaCoreData.getSolErdaSlotMax(275));
        assertEquals(25, HexaCoreData.getSolErdaSlotMax(289));
        assertEquals(30, HexaCoreData.getSolErdaSlotMax(290));
        assertEquals(30, HexaCoreData.getSolErdaSlotMax(300));
    }

    @Test
    public void belowTheFirstStepTheFirstCapHolds() {
        assertEquals(20, HexaCoreData.getSolErdaSlotMax(1));
    }
}
