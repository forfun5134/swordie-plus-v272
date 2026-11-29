package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * TestCharacterKit: only listed logins get it, a character made by !allclasses keeps its class waiting until a listed
 * login enters it, the classes already on an account (or waiting) are skipped, and the gear table reads as the kit
 * uses it (Legendary lines from Item.wz ItemOption 040041-040044, 040051, 040052).
 */
public class TestCharacterKitTest {
    private static final int DRIVER_LOGIN = 243;
    private static final int LEGENDARY_STR = 40041;
    private static final int LEGENDARY_LUK = 40044;
    private static final int LEGENDARY_ATTACK = 40051;
    private static final int LEGENDARY_MAGIC_ATTACK = 40052;
    private static final int SYMBOLS_PER_ROW = 6;
    private static final int CLASS_TYPES = 5;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Char character(int job) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    @Test public void onlyListedLoginsAreTestLogins() {
        assertTrue(TestCharacterKit.isListed(DRIVER_LOGIN, "243"));
        assertTrue(TestCharacterKit.isListed(DRIVER_LOGIN, " 12, 243 ,"));
        assertTrue(TestCharacterKit.isListed(DRIVER_LOGIN, "abc,243"));
        assertFalse(TestCharacterKit.isListed(DRIVER_LOGIN, ""));
        assertFalse(TestCharacterKit.isListed(DRIVER_LOGIN, "2430,24"));
        assertFalse(TestCharacterKit.isListed(DRIVER_LOGIN, "99999999999"));
        assertFalse(TestCharacterKit.isTestLogin(null));
    }

    @Test public void thePendingJobWaitsForAListedLogin() {
        Char chr = character(JobEnum.BEGINNER.getJobId());
        assertEquals(0, TestCharacterKit.pendingJob(chr));
        TestCharacterKit.markPending(chr, JobEnum.HERO.getJobId());
        assertEquals(JobEnum.HERO.getJobId(), TestCharacterKit.pendingJob(chr));
        TestCharacterKit.onLogin(chr); // no login listed in the defaults: nothing changes
        assertEquals(JobEnum.HERO.getJobId(), TestCharacterKit.pendingJob(chr));
        assertEquals(JobEnum.BEGINNER.getJobId(), chr.getJob());
        TestCharacterKit.markPending(chr, 0);
        assertEquals(0, TestCharacterKit.pendingJob(chr));
    }

    @Test public void classesOnTheAccountOrWaitingAreSkipped() {
        Char hero = character(JobEnum.HERO.getJobId());
        Char fighter = character(JobEnum.FIGHTER.getJobId());
        Char waiting = character(JobEnum.PHANTOM.getJobId());
        TestCharacterKit.markPending(waiting, JobEnum.PHANTOM_4.getJobId());
        Char beginner = character(JobEnum.BEGINNER.getJobId());
        long offered = CreatableClasses.entries().stream().filter(e -> !e.isParked()).count();
        List<CreatableClasses.Entry> missing = TestCharacterKit.missingClasses(List.of(hero, fighter, waiting, beginner));
        assertEquals(offered - 2, missing.size());
        assertTrue(missing.stream().noneMatch(e -> e.finalJob() == JobEnum.HERO.getJobId()));
        assertTrue(missing.stream().noneMatch(e -> e.finalJob() == JobEnum.PHANTOM_4.getJobId()));
        assertTrue(missing.stream().anyMatch(e -> e.finalJob() == JobEnum.PALADIN.getJobId()));
        assertTrue(missing.stream().noneMatch(CreatableClasses.Entry::isParked));
    }

    @Test public void potentialLinesFollowTheMainStat() {
        assertEquals(LEGENDARY_STR, TestCharacterKit.potentialLine(JobEnum.HERO.getJobId(), "stat"));
        assertEquals(LEGENDARY_LUK, TestCharacterKit.potentialLine(JobEnum.NIGHT_LORD.getJobId(), "stat"));
        assertEquals(LEGENDARY_ATTACK, TestCharacterKit.potentialLine(JobEnum.HERO.getJobId(), "att"));
        assertEquals(LEGENDARY_MAGIC_ATTACK, TestCharacterKit.potentialLine(JobEnum.BISHOP.getJobId(), "att"));
        assertEquals(0, TestCharacterKit.potentialLine(JobEnum.HERO.getJobId(), ""));
    }

    @Test public void theGearTableCoversEverySlotOnce() {
        List<TestCharacterKit.GearRow> rows = TestCharacterKit.gearRows();
        assertEquals("weapon", rows.get(0).part());
        assertEquals("name:Genesis", rows.get(0).items());
        long armor = rows.stream().filter(r -> "armor".equals(r.part())).count();
        assertEquals(7, armor);
        for (TestCharacterKit.GearRow r : rows) {
            if ("armor".equals(r.part())) {
                assertEquals(r.items(), CLASS_TYPES, r.items().split(",").length);
            }
            if (r.isSymbols()) {
                assertEquals(r.items(), SYMBOLS_PER_ROW, r.items().split(",").length);
            }
        }
        assertTrue(rows.stream().anyMatch(r -> r.slot() == BodyPart.Ring1.getVal()));
        assertTrue(rows.stream().anyMatch(r -> r.slot() == BodyPart.ExtendedPendant.getVal()));
    }

    @Test public void legionRanksAreTheLevelsOfMapleUnionMemberRank() {
        // Etc.wz mapleUnion.img/memberRank/basic 60 100 140 200 250, /zero 130 160 180 200 250
        int[] basic = {60, 100, 140, 200, 250};
        int[] zero = {130, 160, 180, 200, 250};
        String[] names = {"B", "A", "S", "SS", "SSS"};
        for (int rank = 0; rank < names.length; rank++) {
            TestCharacterKit.LevelTarget t = TestCharacterKit.parseLevel(names[rank].toLowerCase());
            assertEquals(names[rank], rank, t.rank());
            assertEquals(names[rank], basic[rank], t.levelFor(JobEnum.HERO.getJobId()));
            assertEquals(names[rank], zero[rank], t.levelFor(JobEnum.ZERO.getJobId()));
            assertEquals("Legion rank " + names[rank], t.label());
            assertEquals(rank, UnionMember.memberRankOfLevel(basic[rank], false));
            assertEquals(rank - 1, UnionMember.memberRankOfLevel(basic[rank] - 1, false));
            assertEquals(rank, UnionMember.memberRankOfLevel(zero[rank], true));
            assertEquals(rank - 1, UnionMember.memberRankOfLevel(zero[rank] - 1, true));
        }
        assertEquals("B 60, A 100, S 140, SS 200, SSS 250", TestCharacterKit.memberRanksText(false));
        assertEquals("B 130, A 160, S 180, SS 200, SSS 250", TestCharacterKit.memberRanksText(true));
    }

    @Test public void aLevelIsTakenFromTheJobPathLevelToTheCap() {
        TestCharacterKit.LevelTarget t = TestCharacterKit.parseLevel("140");
        assertEquals(-1, t.rank());
        assertEquals(140, t.levelFor(JobEnum.HERO.getJobId()));
        assertEquals(140, t.levelFor(JobEnum.ZERO.getJobId()));
        assertEquals("level 140", t.label());
        assertEquals(140, TestCharacterKit.parseLevel("lv140").level());
        assertEquals(140, TestCharacterKit.parseLevel("LV140").level());
        assertNull(TestCharacterKit.parseLevel("lv"));
        assertEquals(GameConstants.JOB_PATH_MIN_LEVEL,
                TestCharacterKit.parseLevel(String.valueOf(GameConstants.JOB_PATH_MIN_LEVEL)).level());
        assertEquals(GameConstants.MAX_CHAR_LEVEL,
                TestCharacterKit.parseLevel(String.valueOf(GameConstants.MAX_CHAR_LEVEL)).level());
        assertNull(TestCharacterKit.parseLevel(String.valueOf(GameConstants.JOB_PATH_MIN_LEVEL - 1)));
        assertNull(TestCharacterKit.parseLevel(String.valueOf(GameConstants.MAX_CHAR_LEVEL + 1)));
        assertNull(TestCharacterKit.parseLevel("-5"));
        assertNull(TestCharacterKit.parseLevel("99999999999"));
        assertNull(TestCharacterKit.parseLevel("SSSS"));
        assertNull(TestCharacterKit.parseLevel(""));
    }

    @Test public void allClassesArgumentsReadAsKitOrLevelThenWorldThenPrefix() {
        TestCharacterKit.AllClassesRequest bare = TestCharacterKit.parseAllClasses(new String[]{"allclasses"}, 45);
        assertNull(bare.target());
        assertEquals(45, bare.worldId());
        assertEquals(TestCharacterKit.DEFAULT_PREFIX, bare.prefix());

        TestCharacterKit.AllClassesRequest kit = TestCharacterKit.parseAllClasses(
                new String[]{"allclasses", "KIT", "0", "Drv"}, 45);
        assertNull(kit.target());
        assertEquals(0, kit.worldId());
        assertEquals("Drv", kit.prefix());

        TestCharacterKit.AllClassesRequest level = TestCharacterKit.parseAllClasses(
                new String[]{"allclasses", "200", "Drv"}, 45);
        assertEquals(200, level.target().level());
        assertEquals(45, level.worldId());
        assertEquals("Drv", level.prefix());

        TestCharacterKit.AllClassesRequest rank = TestCharacterKit.parseAllClasses(
                new String[]{"allclasses", "ss", "1"}, 45);
        assertEquals(3, rank.target().rank());
        assertEquals(1, rank.worldId());
        assertEquals(TestCharacterKit.DEFAULT_PREFIX, rank.prefix());

        assertNull(TestCharacterKit.parseAllClasses(new String[]{"allclasses", "Drv"}, 45));
        assertNull(TestCharacterKit.parseAllClasses(new String[]{"allclasses", "5"}, 45));
        assertNull(TestCharacterKit.parseAllClasses(new String[]{"allclasses", "100", "0", "TooLong"}, 45));
        assertNull(TestCharacterKit.parseAllClasses(new String[]{"allclasses", "100", "0", "Drv", "x"}, 45));
        assertNull(TestCharacterKit.parseAllClasses(new String[]{"allclasses", "100", "D-v"}, 45));
    }

    @Test public void theHelpListsTheJobAdvancementAndLegionLevels() {
        List<String> help = TestCharacterKit.allClassesHelp();
        assertEquals(3, help.size());
        assertTrue(help.get(0), help.get(0).startsWith("Usage: !allclasses [kit | <level 10-"));
        assertEquals("Job advancements: 10 (1st), 30 (2nd), 60 (3rd), 100 (4th), 200 (5th), 260 (6th). Dual Blade: "
                + "10 (1st), 20 (1.5th), 30 (2nd), 45 (2.5th), 60 (3rd), 100 (4th).", help.get(1));
        assertEquals("Legion ranks: B 60, A 100, S 140, SS 200, SSS 250. Zero: B 130, A 160, S 180, SS 200, SSS 250.",
                help.get(2));
    }

    @Test public void aLevelWaitsInTheRecordNextToTheJob() {
        Char chr = character(JobEnum.BEGINNER.getJobId());
        TestCharacterKit.markPending(chr, JobEnum.HERO.getJobId(), 140);
        assertEquals(JobEnum.HERO.getJobId(), TestCharacterKit.pendingJob(chr));
        assertEquals(140, TestCharacterKit.pendingLevel(chr));
        TestCharacterKit.onLogin(chr); // not a listed login: it keeps waiting
        assertEquals(140, TestCharacterKit.pendingLevel(chr));
        TestCharacterKit.markPending(chr, JobEnum.HERO.getJobId());
        assertEquals(JobEnum.HERO.getJobId(), TestCharacterKit.pendingJob(chr));
        assertEquals(0, TestCharacterKit.pendingLevel(chr));
        chr.getQuestManager().setHiddenRecord(GameConstants.TEST_KIT_QR, "112;140;9");
        assertEquals(0, TestCharacterKit.pendingJob(chr));
        assertEquals(0, TestCharacterKit.pendingLevel(chr));
    }

    @Test public void dualBladeAndCannoneerAreMadeWithTheirSubJobsAndFemaleOnlyClassesFemale() {
        assertEquals(1, JobConstants.LoginJob.DUAL_BLADE.getCreationSubJob());
        assertEquals(2, JobConstants.LoginJob.CANNONER.getCreationSubJob());
        assertEquals(0, JobConstants.LoginJob.EXPLORER.getCreationSubJob());
        assertEquals(0, JobConstants.LoginJob.ZERO.getCreationSubJob());
        assertEquals(1, CreatableClasses.genderOf(JobConstants.LoginJob.ANGELIC.name()));
        assertEquals(1, CreatableClasses.genderOf(JobConstants.LoginJob.SIA.name()));
        assertEquals(0, CreatableClasses.genderOf(JobConstants.LoginJob.MIHILE.name()));
        assertEquals(0, CreatableClasses.genderOf(JobConstants.LoginJob.EXPLORER.name()));
        assertEquals(0, CreatableClasses.genderOf("NOT_A_LOGIN_JOB"));
    }
}
