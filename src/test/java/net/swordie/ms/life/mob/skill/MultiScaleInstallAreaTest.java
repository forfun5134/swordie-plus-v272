package net.swordie.ms.life.mob.skill;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;
import org.mockito.InOrder;

import java.awt.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.longThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verus Hilla's poison mist (Skill.wz MobSkill 248 multiScaleInstallArea): a 400 x 400 area per cast at a random spot
 * in info lt/rb, below info randomDelay, one of the four scale patterns, and the Mold's previous mist removed after
 * the new one is shown.
 */
public class MultiScaleInstallAreaTest {

    private static final short SKILL = 248;
    private static final int MOLD_OBJECT_ID = 0xA23F63;
    private static final int MOLD_LEVEL = 250;

    private static final List<List<MultiScaleInstallArea.Step>> PATTERNS = List.of(
            steps(80, 50), steps(100, 50), steps(100, 80), steps(100, 30));

    private static List<MultiScaleInstallArea.Step> steps(int first, int last) {
        return List.of(new MultiScaleInstallArea.Step(4000, first, ""), new MultiScaleInstallArea.Step(4000, last, "end"));
    }

    private static MultiScaleInstallArea levelOne() {
        return new MultiScaleInstallArea(200, 50, 1500, new Position(-1000, -150), new Position(1000, 300), PATTERNS);
    }

    private static Mob mold() {
        Mob mob = mock(Mob.class);
        when(mob.getObjectId()).thenReturn(MOLD_OBJECT_ID);
        when(mob.getLevel()).thenReturn(MOLD_LEVEL);
        when(mob.getPosition()).thenReturn(new Position(0, 266));
        return mob;
    }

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

    private static WzProperty<?> vector(String name, int x, int y) {
        return new WzProperty<>(name, new Point(x, y), WzProperty.Type.VECTOR);
    }

    @Test
    public void eachCastIsOneRoundAreaInTheSkillsBox() {
        Mob mob = mold();
        for (int i = 0; i < 200; i++) {
            AffectedArea aa = MobSkillModule.multiScaleArea(mob, SKILL, (short) 1, new MobSkillInfo(), levelOne());
            Rect r = aa.getRect();
            Position c = aa.getPosition();
            Assert.assertEquals(400, r.getRight() - r.getLeft());
            Assert.assertEquals(400, r.getBottom() - r.getTop());
            Assert.assertEquals(c.getX(), r.getLeft() + 200);
            Assert.assertEquals(c.getY(), r.getTop() + 200);
            Assert.assertTrue("x " + c.getX(), c.getX() >= -1000 && c.getX() <= 1000);
            Assert.assertTrue("y " + c.getY(), c.getY() >= -150 && c.getY() <= 300);
            Assert.assertTrue("delay " + aa.getDelay(), aa.getDelay() >= 0 && aa.getDelay() < 15);
            Assert.assertEquals(8000, aa.getDuration());
            Assert.assertEquals(MOLD_LEVEL, aa.getMobLv());
            Assert.assertEquals(MOLD_OBJECT_ID, aa.getMobOwnerOID());
            Assert.assertTrue(aa.isMobOwnedAA());
            Assert.assertEquals(200, aa.getMultiScale().radius());
            Assert.assertEquals(50, aa.getMultiScale().scale());
            Assert.assertTrue(PATTERNS.contains(aa.getMultiScale().steps()));
        }
    }

    @Test
    public void aLevelWithoutABoxPutsTheAreaOnTheMob() {
        var data = new MultiScaleInstallArea(200, 0, 2000, null, null, PATTERNS);
        AffectedArea aa = MobSkillModule.multiScaleArea(mold(), SKILL, (short) 2, new MobSkillInfo(), data);
        Assert.assertEquals(0, aa.getPosition().getX());
        Assert.assertEquals(266, aa.getPosition().getY());
        Assert.assertTrue(aa.getDelay() < 20);
    }

    @Test
    public void thePreviousMistGoesAfterTheNewOneIsShown() {
        Mob mob = mold();
        AffectedArea old = AffectedArea.getMobAAWithoutRect(mob, SKILL, (short) 1, new MobSkillInfo());
        old.setObjectId(2830);
        AffectedArea otherMobs = AffectedArea.getMobAAWithoutRect(mob, SKILL, (short) 1, new MobSkillInfo());
        otherMobs.setObjectId(2831);
        otherMobs.setMobOwnerOID(MOLD_OBJECT_ID + 1);
        Field field = mock(Field.class);
        when(field.getAffectedAreas()).thenReturn(Set.of(old, otherMobs));

        MobSkillModule.placeMultiScaleArea(mob, SKILL, (short) 1, new MobSkillInfo(), field, levelOne());

        InOrder order = inOrder(field);
        order.verify(field).spawnAffectedArea(any(AffectedArea.class), eq(0));
        order.verify(field).removeLife(2830, false);
        verify(field, never()).removeLife(2831, false);
    }

    private static MobSkillInfo withInterval(int seconds) {
        MobSkillInfo msi = new MobSkillInfo();
        msi.putMobSkillStat(MobSkillStat.interval, String.valueOf(seconds));
        return msi;
    }

    @Test
    public void theNextMistComesOnTheTickAfterThisOneRunsOut() {
        AffectedArea aa = MobSkillModule.multiScaleArea(mold(), SKILL, (short) 1, new MobSkillInfo(), levelOne());
        long shown = aa.getDelay() * 100L + aa.getDuration();
        for (int i = 0; i < 200; i++) {
            long next = MultiScaleInstallArea.nextAreaIn(aa);
            Assert.assertTrue("next " + next + " shown " + shown, next >= shown && next < shown + 1000);
        }
    }

    @Test
    public void aFollowUpWaitsTheIntervalOnlyWhenItOutlastsTheMist() {
        MultiScaleInstallArea.Shape shape = levelOne().pickShape();
        for (int i = 0; i < 200; i++) {
            short hard = levelOne().pickFollowUpDelay(shape, 10_000);
            short normal = levelOne().pickFollowUpDelay(shape, 20_000);
            Assert.assertTrue("hard " + hard, hard >= 0 && hard < 15);
            Assert.assertTrue("normal " + normal, normal >= 200 && normal < 215);
        }
    }

    @Test
    public void theControllerIsNotOfferedTheMistBeforeTheNextOne() {
        Mob mob = mold();
        Field field = mock(Field.class);
        when(field.getAffectedAreas()).thenReturn(Set.of());
        long before = System.currentTimeMillis();

        AffectedArea aa = MobSkillModule.placeMultiScaleArea(mob, SKILL, (short) 1, withInterval(10), field, levelOne(), false);

        long shown = aa.getDelay() * 100L + aa.getDuration();
        verify(mob).putSkillCooldown(eq((int) SKILL), eq(1), longThat(t -> t >= before + shown + 1000));
    }

    @Test
    public void theMoldCastsTheNextMistItself() {
        Mob mob = mold();
        AffectedArea last = AffectedArea.getMobAAWithoutRect(mob, SKILL, (short) 3, new MobSkillInfo());
        last.setObjectId(4363);
        Field field = mock(Field.class);
        when(field.getAffectedAreas()).thenReturn(Set.of(last));
        when(field.getLifeByObjectID(MOLD_OBJECT_ID)).thenReturn(mob);
        when(mob.getHp()).thenReturn(1L);

        MobSkillModule.nextMultiScaleArea(mob, SKILL, (short) 3, withInterval(20), field, levelOne(), last);

        verify(field).spawnAffectedArea(argThat(aa -> aa.getDelay() >= 200 && aa.getDelay() < 215), eq(0));
        verify(field).removeLife(4363, false);
        verify(mob).putSkillCooldown(eq((int) SKILL), eq(3), anyLong());
    }

    @Test
    public void theChainEndsWithTheMold() {
        Mob mob = mold();
        AffectedArea last = AffectedArea.getMobAAWithoutRect(mob, SKILL, (short) 1, new MobSkillInfo());
        last.setObjectId(2830);
        Field field = mock(Field.class);
        when(field.getAffectedAreas()).thenReturn(Set.of(last));

        MobSkillModule.nextMultiScaleArea(mob, SKILL, (short) 1, withInterval(10), field, levelOne(), last);

        verify(field).removeLife(2830, false);
        verify(field, never()).spawnAffectedArea(any(AffectedArea.class), eq(0));
    }

    @Test
    public void aReplacedMistStartsNoSecondChain() {
        Mob mob = mold();
        AffectedArea last = AffectedArea.getMobAAWithoutRect(mob, SKILL, (short) 1, new MobSkillInfo());
        Field field = mock(Field.class);
        when(field.getAffectedAreas()).thenReturn(Set.of());
        when(field.getLifeByObjectID(MOLD_OBJECT_ID)).thenReturn(mob);

        MobSkillModule.nextMultiScaleArea(mob, SKILL, (short) 1, withInterval(10), field, levelOne(), last);

        verify(field, never()).spawnAffectedArea(any(AffectedArea.class), eq(0));
        verify(mob, never()).putSkillCooldown(anyInt(), anyInt(), anyLong());
    }

    @Test
    public void aLevelIsReadFromItsWzNodes() {
        var skill = dir("248.img", dir("level", dir("1", dir("multiScaleInstallArea",
                dir("areaInfo", dir("0", dir("info", num("radius", 200), num("scale", 50)),
                        dir("scaleInfo",
                                dir("0", dir("0", num("time", 4000), num("scale", 80)),
                                        dir("1", num("time", 4000), num("scale", 50),
                                                new WzProperty<>("tile", "end", WzProperty.Type.STRING)))))),
                dir("info", num("randomDelay", 1500), vector("lt", -1000, -150), vector("rb", 1000, 300)))),
                dir("4", num("interval", 10))));
        Map<Integer, MultiScaleInstallArea> levels = MultiScaleInstallArea.levelsOf(SKILL, skill);
        Assert.assertEquals(Set.of(248001), levels.keySet());
        MultiScaleInstallArea one = levels.get(248001);
        Assert.assertEquals(200, one.getRadius());
        Assert.assertEquals(List.of(steps(80, 50)), one.getPatterns());
    }

    @Test
    public void theMoldsLevelsAreReadFromTheWzFolder() {
        Assume.assumeTrue("no wz folder", Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Skill"))
                || Files.isDirectory(Path.of(ServerConstants.WZ_DIR, "Skill.wz")));
        for (int level : new int[]{1, 2, 3}) {
            MultiScaleInstallArea data = MultiScaleInstallArea.get(SKILL, level);
            Assert.assertNotNull("level " + level, data);
            Assert.assertEquals(200, data.getRadius());
            Assert.assertEquals(PATTERNS, data.getPatterns());
        }
        Position center = MultiScaleInstallArea.get(SKILL, 1).pickCenter(null);
        Assert.assertNotNull("level 1 has its lt/rb box", center);
        Assert.assertNull("level 2 has no box", MultiScaleInstallArea.get(SKILL, 2).pickCenter(null));
    }
}
