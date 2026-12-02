package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bellona's table and what BellonaData reads from BossFieldSetInfo.img. The real-data tests (skipped unless
 * data.wzDir is a v272 export) pin the v272 values: maps, monsters, death counts, contexts.
 */
public class BellonaDataTest {

    private static final int EASY = 0, NORMAL = 1, HARD = 2;
    private static final int WAITING_ROOM_TYPE = 421;
    private static final int FIGHT_TYPE = 491;
    private static final int LEVEL = 280;
    private static final int PHASE1_CATEGORY = 1122;
    private static final int PHASE2_CATEGORY = 1123;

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

    private static WzProperty<?> value(String name, int def, int min, int max) {
        return dir(name, num("defaultValue", def), num("minValue", min), num("maxValue", max));
    }

    private static void assumeBellonaData() {
        Assume.assumeTrue("no v272 wz folder", Files.isRegularFile(
                Path.of(ServerConstants.WZ_DIR, "Mob.wz", "BossPattern", "BalanceSettings",
                        "BalanceSettings_BossBellona.img.xml")));
    }

    @Test
    public void theTableHasEasyNormalAndHardWithTheirOwnMaps() {
        Map<Integer, BellonaData.Mode> modes = BellonaData.modes();
        Assert.assertEquals(Set.of(EASY, NORMAL, HARD), modes.keySet());
        Assert.assertEquals("Easy", modes.get(EASY).name());
        Assert.assertEquals("Normal", modes.get(NORMAL).name());
        Assert.assertEquals("Hard", modes.get(HARD).name());
        Set<Integer> seen = new HashSet<>();
        for (BellonaData.Mode m : modes.values()) {
            for (int field : new int[]{m.waitingRoom(), m.intro1(), m.fight1(), m.intro2(), m.fight2(), m.reward()}) {
                Assert.assertTrue("map " + field + " is listed twice", seen.add(field));
                Assert.assertSame(m, BellonaData.modeOf(field));
            }
            Assert.assertSame(m, BellonaData.modeOfFight(m.fight1()));
            Assert.assertNull(BellonaData.modeOfFight(m.fight2()));
            Assert.assertNull(BellonaData.modeOfFight(m.waitingRoom()));
        }
    }

    @Test
    public void noDifficultyIsOpenWhileTheDataHasNoHpClockOrSpawnPoints() {
        for (BellonaData.Mode m : BellonaData.modes().values()) {
            Assert.assertFalse(m.name() + " is open: name the GMS source of its HP, clock and positions in the row's "
                    + "note and in plans/v272/bosses-272-bellona.md, then change this test", m.open());
        }
    }

    @Test
    public void aRowIsOpenOnlyWithEveryMissingValue() {
        var pos = new Position(1, 2);
        Assert.assertTrue(new BellonaData.Mode(0, "x", 1, 2, 3, 4, 5, 6, 10, 20, 30, pos, pos, pos).open());
        Assert.assertFalse(new BellonaData.Mode(0, "x", 1, 2, 3, 4, 5, 6, 0, 20, 30, pos, pos, pos).open());
        Assert.assertFalse(new BellonaData.Mode(0, "x", 1, 2, 3, 4, 5, 6, 10, 0, 30, pos, pos, pos).open());
        Assert.assertFalse(new BellonaData.Mode(0, "x", 1, 2, 3, 4, 5, 6, 10, 20, 0, pos, pos, pos).open());
        Assert.assertFalse(new BellonaData.Mode(0, "x", 1, 2, 3, 4, 5, 6, 10, 20, 30, null, pos, pos).open());
        Assert.assertFalse(new BellonaData.Mode(0, "x", 1, 2, 3, 4, 5, 6, 10, 20, 30, pos, null, pos).open());
        Assert.assertFalse(new BellonaData.Mode(0, "x", 1, 2, 3, 4, 5, 6, 10, 20, 30, pos, pos, null).open());
    }

    @Test
    public void aFieldSetGivesMonstersByIndexAndDifficulty() {
        var set = BellonaData.parse(dir("boss", dir("MobTemplateIDTable",
                dir("0", num("01", 20), num("00", 10), num("02", 30)), dir("3", num("00", 13)))));
        Assert.assertEquals(10, set.mob(0, EASY));
        Assert.assertEquals(20, set.mob(0, NORMAL));
        Assert.assertEquals(30, set.mob(0, HARD));
        Assert.assertEquals(13, set.mob(3, EASY));
        Assert.assertEquals(0, set.mob(3, HARD));
        Assert.assertEquals(0, set.mob(7, EASY));
    }

    @Test
    public void aUserContextTakesItsDifficultysValueElseCommon() {
        var set = BellonaData.parse(dir("boss", dir("Context",
                dir("FieldSetContext", dir("Gauge", dir("difficultyValue", value("Common", 0, 0, 1000)))),
                dir("UserContext",
                        dir("DeathCount", str("FuncType", "DeathCountKey"), dir("difficultyValue",
                                value("Common", 8, 0, 8), value("02", 5, 0, 5))),
                        dir("HitCount", dir("difficultyValue", value("Common", 0, 0, 100)))))));
        Assert.assertEquals(List.of(new BellonaData.Context("Gauge", 0, 0, 1000, null)), set.fieldContexts());
        Assert.assertEquals(8, set.deathCount(EASY));
        Assert.assertEquals(5, set.deathCount(HARD));
        Assert.assertEquals(List.of(new BellonaData.Context("DeathCount", 5, 0, 5, "DeathCountKey"),
                new BellonaData.Context("HitCount", 0, 0, 100, null)), set.userContexts(HARD));
    }

    @Test
    public void noNodeIsNoFieldSet() {
        Assert.assertNull(BellonaData.parse(null));
        var empty = BellonaData.parse(dir("boss"));
        Assert.assertEquals(0, empty.mob(0, EASY));
        Assert.assertEquals(0, empty.deathCount(EASY));
        Assert.assertTrue(empty.fieldContexts().isEmpty());
    }

    @Test
    public void realDeathCountsAre8And8And5() {
        assumeBellonaData();
        var set = BellonaData.fieldSet();
        Assert.assertEquals(8, set.deathCount(EASY));
        Assert.assertEquals(8, set.deathCount(NORMAL));
        Assert.assertEquals(5, set.deathCount(HARD));
        var death = set.userContexts(HARD).stream().filter(c -> c.key().equals(BellonaData.DEATH_COUNT)).findFirst();
        Assert.assertEquals("DeathCountKey", death.orElseThrow().role());
        Assert.assertEquals(List.of("DeathCount", "HitCount", "DeathCountDecTotal"),
                set.userContexts(EASY).stream().map(BellonaData.Context::key).toList());
    }

    @Test
    public void realFieldContextsAreTheGraphsEight() {
        assumeBellonaData();
        var byKey = new LinkedHashMap<String, BellonaData.Context>();
        for (var c : BellonaData.fieldSet().fieldContexts()) {
            byKey.put(c.key().trim(), c);
        }
        Assert.assertEquals(Set.of("Gauge", "Ecstasy", "MarkCount", "MarkRemainCount", "Phase",
                "ChargetPatternUnBlock", "InsaneViolence", "InsaneEnterCount"), byKey.keySet());
        Assert.assertEquals(new BellonaData.Context("Gauge", 0, 0, 1000, null), byKey.get("Gauge"));
        Assert.assertEquals(new BellonaData.Context(BellonaData.PHASE, 1, 1, 2, null), byKey.get(BellonaData.PHASE));
        Assert.assertEquals(3, byKey.get("MarkCount").max());
        Assert.assertEquals(5, byKey.get("MarkRemainCount").max());
    }

    @Test
    public void realMonstersMatchTheirPhaseAndDifficulty() throws Exception {
        assumeBellonaData();
        var set = BellonaData.fieldSet();
        int[][] expected = {{8882400, 8882405, 8882410}, {8882450, 8882455, 8882460}, {8882500, 8882505, 8882510}};
        for (int d = EASY; d <= HARD; d++) {
            Assert.assertEquals(expected[d][0], set.mob(BellonaData.MOB_PHASE1, d));
            Assert.assertEquals(expected[d][1], set.mob(BellonaData.MOB_PHASE2, d));
            Assert.assertEquals(expected[d][2], set.mob(BellonaData.MOB_REWARD, d));
            assertPatternSys(expected[d][0], PHASE1_CATEGORY, d);
            assertPatternSys(expected[d][1], PHASE2_CATEGORY, d);
            WzObject<?, ?> ark = image("Mob.wz", expected[d][2] + ".img");
            Assert.assertNotNull("Mob.wz has no " + expected[d][2], ark);
            Assert.assertEquals(1, intAt(ark, "info/explosiveReward"));
        }
    }

    /** One image, read alone: listing the whole export (Map.wz 24,000 files) took minutes under a loaded merge gate. */
    private static WzObject<?, ?> image(String wz, String path) {
        return WzFile.image(ServerConstants.WZ_DIR + "/" + wz, path);
    }

    private static void assertPatternSys(int mob, int category, int difficulty) {
        WzObject<?, ?> image = image("Mob.wz", mob + ".img");
        Assert.assertNotNull("Mob.wz has no " + mob, image);
        Assert.assertEquals(category, intAt(image, "info/patternSys/category"));
        Assert.assertEquals(difficulty, intAt(image, "info/patternSys/difficulty"));
        Assert.assertEquals(LEVEL, intAt(image, "info/level"));
        Assert.assertEquals("the data still has no HP for " + mob, 1, intAt(image, "info/maxHP"));
    }

    @Test
    public void realMapsAreTheWaitingRoomTheTwoFightsAndTheRewardMap() throws Exception {
        assumeBellonaData();

        String[] script = {"g_reset", "Bellona_1phase_direction", "enter_1phase_Bellona", "Bellona_2phase_direction",
                "enter_2phase_Bellona", ""};
        for (BellonaData.Mode m : BellonaData.modes().values()) {
            int[] fields = {m.waitingRoom(), m.intro1(), m.fight1(), m.intro2(), m.fight2(), m.reward()};
            for (int i = 0; i < fields.length; i++) {
                WzObject<?, ?> info = mapInfo(fields[i]);
                Assert.assertNotNull("Map.wz has no " + fields[i], info);
                Assert.assertEquals("onUserEnter of " + fields[i], script[i], stringAt(info, "onUserEnter"));
                Assert.assertEquals(LEVEL, intAt(info, "lvLimit"));
            }
            Assert.assertEquals(WAITING_ROOM_TYPE,
                    intAt(mapInfo(m.waitingRoom()), "fieldType"));
            for (int fight : new int[]{m.fight1(), m.fight2()}) {
                WzObject<?, ?> info = mapInfo(fight);
                Assert.assertEquals(FIGHT_TYPE, intAt(info, "fieldType"));
                Assert.assertEquals(m.name().toLowerCase(), stringAt(info, "mode"));
            }
            Assert.assertEquals(1, intAt(mapInfo(m.reward()), "rewardMap"));
        }
    }

    private static WzObject<?, ?> mapInfo(int field) {
        WzObject<?, ?> map = image("Map.wz", "Map/Map4/" + field + ".img");
        return map == null ? null : map.getChildByPath("info");
    }

    private static int intAt(WzObject<?, ?> node, String path) {
        return node.getChildByPath(path) instanceof WzProperty<?> p ? p.getIntValue() : Integer.MIN_VALUE;
    }

    private static String stringAt(WzObject<?, ?> node, String path) {
        return node.getChildByPath(path) instanceof WzProperty<?> p && p.getValue() != null
                ? p.getValue().toString() : null;
    }
}
