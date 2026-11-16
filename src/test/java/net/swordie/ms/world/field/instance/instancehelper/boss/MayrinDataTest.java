package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

public class MayrinDataTest {
    @Test
    public void bothDifficultiesLoadWithTheDataNumbers() {
        var modes = MayrinData.modes();
        Assert.assertEquals(2, modes.size());
        var normal = modes.get(0);
        var hard = modes.get(1);
        Assert.assertEquals(270, normal.level());
        Assert.assertEquals(280, hard.level());
        Assert.assertEquals(993297400, normal.fight());
        Assert.assertEquals(993298400, hard.fight());
        Assert.assertEquals(8882105, normal.boss2());
        Assert.assertEquals(8882205, hard.boss2());
        Assert.assertEquals(30, normal.rewardCount());
        Assert.assertEquals(60, hard.rewardCount());
        Assert.assertEquals(10_000_000L, hard.rewardMeso());
    }

    @Test
    public void fightStaysClosedWhileHpAndPositionsAreMissing() {
        for (var m : MayrinData.modes().values()) {
            Assert.assertFalse(m.name(), m.open());
            Assert.assertEquals(0, m.hp());
        }
    }

    @Test
    public void mapsBelongToTheirDifficulty() {
        Assert.assertEquals(0, MayrinData.modeOf(993297200).difficulty());
        Assert.assertEquals(1, MayrinData.modeOf(993298600).difficulty());
        Assert.assertNull(MayrinData.modeOf(993297000));
        Assert.assertEquals(993297400, MayrinData.modeOfFight(993297400).fight());
        Assert.assertNull(MayrinData.modeOfFight(993297200));
    }

    @Test
    public void bothDifficultiesShareOneWeeklyClear() {
        Assert.assertSame(BossCooldown.Mayrin, BossCooldown.byTemplateId(8882110));
        Assert.assertSame(BossCooldown.Mayrin, BossCooldown.byTemplateId(8882210));
        Assert.assertEquals(BossCooldown.Limit.WEEKLY, BossCooldown.Mayrin.getLimit());
    }

    @Test
    public void mapsAndMobsExistInTheV272Data() throws Exception {
        GameDataAssume.wz();
        Path xml = Path.of(ServerConstants.WZ_DIR);
        for (var m : MayrinData.modes().values()) {
            for (int map : new int[]{m.lobby(), m.waiting(), m.fight(), m.reward()}) {
                String dir = "Map" + String.valueOf(map).charAt(0);
                Assert.assertTrue(map + "", Files.exists(xml.resolve("Map.wz/Map/" + dir + "/" + map + ".img.xml")));
            }
            for (int mob : new int[]{m.boss(), m.boss2(), m.altar(), m.relic()}) {
                Assert.assertTrue(mob + "", Files.exists(xml.resolve("Mob.wz/" + String.format("%07d", mob) + ".img.xml")));
            }
        }
    }
}
