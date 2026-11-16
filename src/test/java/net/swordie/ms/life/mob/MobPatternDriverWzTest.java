package net.swordie.ms.life.mob;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzProperty;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * What the pattern driver reads from Mob.wz. The trees show the rules; the real-data tests (skipped without a wz
 * folder) use v271 values and prove the server's own wz folder is what gets read.
 */
public class MobPatternDriverWzTest {

    private static WzProperty<?> dir(String name, WzProperty<?>... children) {
        WzProperty<?> dir = new WzProperty<>(name, null, WzProperty.Type.SUB_PROPERTY, true);
        for (WzProperty<?> child : children) {
            dir.addChild(child);
        }
        return dir;
    }

    private static WzProperty<?> num(String name, int value) {
        return new WzProperty<>(name, value, WzProperty.Type.COMPRESSED_INTEGER);
    }

    private static WzProperty<?> str(String name, String value) {
        return new WzProperty<>(name, value, WzProperty.Type.STRING);
    }

    private static void assumeWzFolder() {
        Assume.assumeTrue("no wz folder", Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Mob"))
                || Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Mob.wz")));
    }

    @Test
    public void animationLengthAddsItsFramesDelays() {
        var mob = dir("mob", dir("stand", dir("0", num("delay", 120)), dir("1", num("delay", 90))));
        Assert.assertEquals(210, MobPatternDriver.animLengthOf(mob, "stand"));
    }

    @Test
    public void delaysDeeperThanAFrameDontCount() {
        var mob = dir("mob", dir("attack1",
                dir("0", num("delay", 100)),
                dir("info", dir("effect", dir("0", num("delay", 999))))));
        Assert.assertEquals(100, MobPatternDriver.animLengthOf(mob, "attack1"));
    }

    @Test
    public void animationWithoutDelaysIsNotFound() {
        var mob = dir("mob", dir("stand", dir("0", num("z", 1))));
        Assert.assertEquals(-1, MobPatternDriver.animLengthOf(mob, "stand"));
    }

    @Test
    public void animationLeafEntriesAreSkipped() {
        var mob = dir("mob", dir("stand", num("zigzag", 1), dir("0", num("delay", 70))));
        Assert.assertEquals(70, MobPatternDriver.animLengthOf(mob, "stand"));
    }

    @Test
    public void missingAnimationIsNotFound() {
        Assert.assertEquals(-1, MobPatternDriver.animLengthOf(dir("mob"), "attack9"));
    }

    @Test
    public void patternSysHasCategoryAndDifficulty() {
        var mob = dir("mob", dir("info", dir("patternSys", num("category", 1000), num("difficulty", 2))));
        Assert.assertArrayEquals(new int[]{1000, 2}, MobPatternDriver.patternSysOf(mob));
    }

    @Test
    public void patternSysWithoutDifficultyIsDifficultyZero() {
        var mob = dir("mob", dir("info", dir("patternSys", num("category", 1000))));
        Assert.assertArrayEquals(new int[]{1000, 0}, MobPatternDriver.patternSysOf(mob));
    }

    @Test
    public void patternSysNeedsACategory() {
        var mob = dir("mob", dir("info", dir("patternSys", num("category", 0), num("difficulty", 2))));
        Assert.assertEquals(0, MobPatternDriver.patternSysOf(mob).length);
    }

    @Test
    public void noPatternSysOutsideInfo() {
        var mob = dir("mob", dir("info"), dir("patternSys", num("category", 1000)));
        Assert.assertEquals(0, MobPatternDriver.patternSysOf(mob).length);
    }

    @Test
    public void linkIsReadFromInfo() {
        Assert.assertEquals("2400256", MobPatternDriver.linkOf(dir("mob", dir("info", str("link", "2400256")))));
    }

    @Test
    public void noLinkOutsideInfo() {
        Assert.assertNull(MobPatternDriver.linkOf(dir("mob", dir("info"), str("link", "2400256"))));
    }

    @Test
    public void realBossHasItsPatternSys() {
        assumeWzFolder();
        Assert.assertArrayEquals(new int[]{1000, 0}, MobPatternDriver.patternSys(8881100));
        Assert.assertArrayEquals(new int[]{1000, 1}, MobPatternDriver.patternSys(8881150));
    }

    @Test
    public void realMobWithoutPatternSysHasNone() {
        assumeWzFolder();
        Assert.assertEquals(0, MobPatternDriver.patternSys(100000).length);
    }

    @Test
    public void realMobThatDoesntExistHasNoPatternSys() {
        assumeWzFolder();
        Assert.assertEquals(0, MobPatternDriver.patternSys(9999998).length);
    }

    @Test
    public void realAnimationLength() {
        assumeWzFolder();
        Assert.assertEquals(1440, MobPatternDriver.animLength(8881100, "stand"));
    }

    @Test
    public void realAnimationIsFollowedThroughInfoLink() {
        assumeWzFolder();
        // 2400260 has no attack1 of its own: info/link 2400256 has it, 16 frames, 1920 ms
        Assert.assertEquals(1920, MobPatternDriver.animLength(2400260, "attack1"));
    }

    @Test
    public void realMissingAnimationIsNotFound() {
        assumeWzFolder();
        Assert.assertEquals(-1, MobPatternDriver.animLength(8881100, "noSuchAction"));
    }
}
