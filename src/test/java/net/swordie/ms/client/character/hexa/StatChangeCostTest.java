package net.swordie.ms.client.character.hexa;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class StatChangeCostTest {
    private static final int CORE = 50000000;
    private static final long CORE_COST = 10_000_000L;

    private static HexaStat stat() {
        HexaStat stat = new HexaStat(CORE);
        stat.setType(0, 0);
        stat.setType(1, 1);
        stat.setType(2, 2);
        return stat;
    }

    private static long charge(long asked, int... types) {
        HexaStat stat = stat();
        List<int[]> changes = List.of(new int[]{CORE, types[0], types[1], types[2]});
        return HexaModule.statChangeCharge(core -> core == CORE ? stat : null, changes, asked, new ArrayList<>());
    }

    @Test
    public void requestOfZeroMesoIsChargedTheNodeCost() {
        Assert.assertEquals(CORE_COST, charge(0, 3, 1, 2));
    }

    @Test
    public void negativeMesoIsChargedTheNodeCost() {
        Assert.assertEquals(CORE_COST, charge(-5, 3, 1, 2));
    }

    @Test
    public void clientFiguresAboveTheCostStay() {
        Assert.assertEquals(100_000_000L, charge(100_000_000L, 3, 1, 2));
    }

    @Test
    public void unchangedTypesCostNothing() {
        Assert.assertEquals(0, charge(0, 0, 1, 2));
    }

    @Test
    public void unknownCoreCostsNothingAndChangesNothing() {
        List<int[]> applied = new ArrayList<>();
        long charge = HexaModule.statChangeCharge(core -> null, List.<int[]>of(new int[]{CORE, 3, 1, 2}), 0, applied);
        Assert.assertEquals(0, charge);
        Assert.assertTrue(applied.isEmpty());
    }
}
