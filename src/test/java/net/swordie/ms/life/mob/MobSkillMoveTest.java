package net.swordie.ms.life.mob;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.Position;
import org.junit.Assume;
import org.junit.Test;

import java.awt.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.random.RandomGenerator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Where Qiongqi 8880900's 274 level 2 (Mob.wz skill 1) flies: GMS picked a point at the far end each time (Bosses
 * 20261023.txt 17:19:19-17:21:31).
 */
public class MobSkillMoveTest {

    // Mob.wz 8880900 info/skill/1/positionList
    private static final List<Position> QIONGQI_POINTS = List.of(new Position(-430, -258), new Position(430, 91),
            new Position(1654, 91), new Position(1654, -258));

    private static WzProperty<?> dir(String name, WzProperty<?>... children) {
        WzProperty<?> dir = new WzProperty<>(name, null, WzProperty.Type.SUB_PROPERTY, true);
        for (WzProperty<?> child : children) {
            dir.addChild(child);
        }
        return dir;
    }

    private static WzProperty<?> vec(String name, int x, int y) {
        return new WzProperty<>(name, new Point(x, y), WzProperty.Type.VECTOR);
    }

    private static RandomGenerator pick(int index) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return index;
            }

            @Override
            public int nextInt(int bound) {
                return index;
            }
        };
    }

    @Test
    public void fromTheRightItGoesToTheLeftEnd() {
        // 17:19:19.624 at 1193,106 -> -430
        assertEquals(-430, MobSkillMove.farthest(QIONGQI_POINTS, new Position(1193, 106), pick(0)).getX());
    }

    @Test
    public void fromTheLeftItGoesToEitherRightEndPoint() {
        // 17:19:39.889 at -244,-212 -> 1654,-212; 17:20:44.447 at -290,-212 -> 1654,106
        assertEquals(new Position(1654, 91), MobSkillMove.farthest(QIONGQI_POINTS, new Position(-244, -212), pick(0)));
        assertEquals(new Position(1654, -258),
                MobSkillMove.farthest(QIONGQI_POINTS, new Position(-290, -212), pick(1)));
    }

    @Test
    public void noPointsNoMove() {
        assertNull(MobSkillMove.farthest(List.of(), new Position(0, 0), pick(0)));
    }

    @Test
    public void thePositionListIsReadInOrder() {
        var image = dir("8880900.img", dir("info", dir("skill",
                dir("0", dir("positionList", vec("0", -544, -309))),
                dir("1", dir("positionList", vec("0", -430, -258), vec("1", 430, 91), vec("2", 1654, 91),
                        vec("3", 1654, -258))))));
        assertEquals(QIONGQI_POINTS, MobSkillMove.positionListOf(image, 1));
        assertTrue(MobSkillMove.positionListOf(image, 2).isEmpty());
    }

    @Test
    public void qiongqisListComesFromTheServersWz() {
        Assume.assumeTrue("no wz folder", Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Mob"))
                || Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Mob.wz")));
        assertEquals(QIONGQI_POINTS, MobSkillMove.positionList(8880900, 1));
    }
}
