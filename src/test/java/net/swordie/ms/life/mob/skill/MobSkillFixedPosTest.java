package net.swordie.ms.life.mob.skill;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import java.awt.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Summon levels with fixedPos (Skill.wz MobSkill 200/201) put each summoned mob at its own spot: Will phase 2's 201
 * levels 237/243 put an Abyssal Veil (8880306/8880308) at (-625, 200) and one at (625, 200).
 */
public class MobSkillFixedPosTest {

    private static WzProperty<?> dir(String name, WzProperty<?>... children) {
        WzProperty<?> dir = new WzProperty<>(name, null, WzProperty.Type.SUB_PROPERTY, true);
        for (WzProperty<?> child : children) {
            dir.addChild(child);
        }
        return dir;
    }

    private static WzProperty<?> spot(String name, int x, int y) {
        return new WzProperty<>(name, new Point(x, y), WzProperty.Type.VECTOR);
    }

    private static String text(List<Position> spots) {
        StringBuilder sb = new StringBuilder();
        for (Position p : spots) {
            sb.append('(').append(p.getX()).append(',').append(p.getY()).append(')');
        }
        return sb.toString();
    }

    @Test
    public void aLevelsSpotsAreReadInOrder() {
        var skill = dir("201.img", dir("level",
                dir("237", dir("fixedPos", spot("0", -625, 200), spot("1", 625, 200))),
                dir("238", dir("lt"))));
        Map<Integer, List<Position>> spots = MobSkillModule.fixedPositionsOf(201, skill);
        Assert.assertEquals(1, spots.size());
        Assert.assertEquals("(-625,200)(625,200)", text(spots.get(201237)));
    }

    @Test
    public void eachMobTakesItsOwnSpotWhenTheCountsMatch() {
        List<Position> spots = List.of(new Position(-625, 200), new Position(625, 200));
        Assert.assertEquals(-625, MobSkillModule.fixedSpot(spots, 0, 2).getX());
        Assert.assertEquals(625, MobSkillModule.fixedSpot(spots, 1, 2).getX());
    }

    @Test
    public void aSingleMobTakesOneOfTheListedSpots() {
        List<Position> spots = List.of(new Position(430, 152), new Position(-396, 136));
        Assert.assertTrue(spots.contains(MobSkillModule.fixedSpot(spots, 0, 1)));
    }

    @Test
    public void willsVeilSpotsAreReadFromTheWzFolder() {
        Assume.assumeTrue("no wz folder", Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Skill"))
                || Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Skill.wz")));
        Map<Integer, List<Position>> spots = MobSkillModule.fixedPositions();
        Assert.assertEquals("(-625,200)(625,200)", text(spots.get(201237)));
        Assert.assertEquals("(-625,200)(625,200)", text(spots.get(201243)));
    }
}
