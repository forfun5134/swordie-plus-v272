package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
}
