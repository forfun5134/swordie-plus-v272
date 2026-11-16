package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.jobs.anima.DragonVeinAbsorption.Spirit;
import net.swordie.ms.client.jobs.anima.DragonVeinAbsorption.Vein;
import net.swordie.ms.client.jobs.anima.Lara.VeinType;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** Which attribute Dragon Vein Absorption takes. */
public class DragonVeinAbsorptionTest {

    private static final Position CAST = new Position(100, 0);

    @Test
    public void nearestEruptedVeinWins() {
        var veins = List.of(new Vein(VeinType.WIND_VEIN, new Position(600, 0)),
                new Vein(VeinType.SUN_VEIN, new Position(140, -20)),
                new Vein(VeinType.WATER_VEIN, new Position(-300, 0)));
        Assert.assertEquals(VeinType.SUN_VEIN, DragonVeinAbsorption.pick(CAST, veins, VeinType.WATER_VEIN, null));
    }

    @Test
    public void veinBeatsLastEruption() {
        var veins = List.of(new Vein(VeinType.WIND_VEIN, new Position(2000, 0)));
        Assert.assertEquals(VeinType.WIND_VEIN, DragonVeinAbsorption.pick(CAST, veins, VeinType.WATER_VEIN, null));
    }

    @Test
    public void ordinaryDragonVeinsAreNotAttributes() {
        var veins = List.of(new Vein(VeinType.DRAGON_VEIN, new Position(100, 0)));
        Assert.assertEquals(VeinType.WATER_VEIN, DragonVeinAbsorption.pick(CAST, veins, VeinType.WATER_VEIN, null));
    }

    @Test
    public void noVeinTakesTheLastEruption() {
        Assert.assertEquals(VeinType.WIND_VEIN,
                DragonVeinAbsorption.pick(CAST, List.of(), VeinType.WIND_VEIN, VeinType.SUN_VEIN));
    }

    @Test
    public void nothingErupted_followsSunRiverWind() {
        Assert.assertEquals(VeinType.SUN_VEIN, DragonVeinAbsorption.pick(CAST, List.of(), null, null));
        Assert.assertEquals(VeinType.WATER_VEIN, DragonVeinAbsorption.pick(CAST, List.of(), null, VeinType.SUN_VEIN));
        Assert.assertEquals(VeinType.WIND_VEIN, DragonVeinAbsorption.pick(CAST, List.of(), null, VeinType.WATER_VEIN));
        Assert.assertEquals(VeinType.SUN_VEIN, DragonVeinAbsorption.pick(CAST, List.of(), null, VeinType.WIND_VEIN));
    }

    @Test
    public void noCastPositionStillTakesAVein() {
        var veins = List.of(new Vein(VeinType.WIND_VEIN, new Position(0, 0)));
        Assert.assertEquals(VeinType.WIND_VEIN, DragonVeinAbsorption.pick(null, veins, null, null));
    }

    @Test
    public void eruptionsMapToTheirSpirit() {
        Assert.assertEquals(Spirit.RIVER, Spirit.byEruption(Lara.HEXA_ERUPTION_HEAVING_RIVER));
        Assert.assertEquals(Spirit.WIND, Spirit.byEruption(Lara.ERUPTION_WHIRLWIND_ACTIVE_1));
        Assert.assertEquals(Spirit.SUN, Spirit.byEruption(Lara.ERUPTION_SUNRISE_WELL_ACTIVE_2));
        Assert.assertNull(Spirit.byEruption(Lara.ESSENCE_SPRINKLE));
        for (VeinType vein : DragonVeinAbsorption.VEIN_ORDER) {
            Assert.assertEquals(vein, Spirit.byVein(vein).vein);
        }
    }
}
