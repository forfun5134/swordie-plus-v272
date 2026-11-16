package net.swordie.ms.life.mob.skill;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzProperty;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * Which mob summon levels (Skill.wz MobSkill 200/201) only work once per monster. The trees show the rules; the
 * real-data test (skipped without a wz folder) uses every v271 level and proves the server's wz folder is what's read.
 */
public class MobSkillSummonOnceTest {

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

    @Test
    public void levelsMarkedSummonOnceAreFound() {
        var skill = dir("200.img", dir("level",
                dir("1", num("summonOnce", 1)),
                dir("2", num("hp", 5)),
                dir("3", num("summonOnce", 1))));
        Assert.assertEquals(Set.of(200001, 200003), MobSkillModule.summonOnceLevelsOf(200, skill));
    }

    @Test
    public void summonOnceZeroDoesntCount() {
        var skill = dir("201.img", dir("level", dir("7", num("summonOnce", 0))));
        Assert.assertEquals(Set.of(), MobSkillModule.summonOnceLevelsOf(201, skill));
    }

    @Test
    public void summonOnceOutsideALevelsOwnEntriesDoesntCount() {
        var skill = dir("200.img", num("summonOnce", 1), dir("level",
                dir("4", dir("deeper", num("summonOnce", 1)))));
        Assert.assertEquals(Set.of(), MobSkillModule.summonOnceLevelsOf(200, skill));
    }

    @Test
    public void nonNumericLevelNamesAreSkipped() {
        var skill = dir("200.img", dir("level", dir("note", num("summonOnce", 1))));
        Assert.assertEquals(Set.of(), MobSkillModule.summonOnceLevelsOf(200, skill));
    }

    @Test
    public void skillWithoutLevelsHasNone() {
        Assert.assertEquals(Set.of(), MobSkillModule.summonOnceLevelsOf(200, dir("200.img")));
    }

    @Test
    public void realLevelsAreReadFromTheWzFolder() {
        Assume.assumeTrue("no wz folder", Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Skill"))
                || Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Skill.wz")));
        Assert.assertEquals(Set.of(
                200222, 200224, 200251, 200256, 200267,
                201031, 201037, 201043, 201088, 201103, 201104,
                201116, 201117, 201118, 201119, 201120, 201161
        ), MobSkillModule.summonOnceLevels());
    }
}
