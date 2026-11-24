package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.events.BurningEventEnrollment.Candidate;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

import static org.junit.Assert.*;

/** Who may enroll in which track, from the character's facts alone: no database. */
public class BurningEventEnrollmentTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int ZERO = JobEnum.ZERO.getJobId();
    private static final int PINK_BEAN = JobEnum.PINK_BEAN_1.getJobId();
    private static final IntPredicate NO_QUESTS = q -> false;
    private static final IntPredicate ZERO_STORY_DONE = q -> q == BurningEventTestProfile.ZERO_PREREQUISITE_QUEST;
    private static final int ITEM_PREREQUISITE_QUEST_ID = BurningEventTestProfile.ITEM_PREREQUISITE_QUEST;
    private static final IntPredicate ITEM_PREREQUISITE_DONE = q -> q == ITEM_PREREQUISITE_QUEST_ID;
    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant END = START.plus(Duration.ofDays(14));

    private BurningEventData profile;
    private BurningEventData withItem;
    private BurningEventData shipped;

    @Before
    public void setUp() throws Exception {
        profile = BurningEventTestProfile.write(folder.newFolder("profile").toPath());
        withItem = BurningEventTestProfile.writeWithItem(folder.newFolder("item").toPath());
        shipped = BurningEventData.load();
    }

    private static Candidate plain(int level, CreationEvidence evidence) {
        return new Candidate(level, HERO, false, false, NO_QUESTS, evidence);
    }

    /** @param burning whether a burn other than this run's holds the character (a world switch's, still going) */
    private static Candidate burning(int level, boolean burning) {
        return new Candidate(level, HERO, burning, false, NO_QUESTS, CreationEvidence.EXISTING);
    }

    private boolean eligible(Track track, Candidate candidate) {
        return BurningEventEnrollment.blocker(track, candidate, profile) == null;
    }

    private static BurningEventRun run() {
        return new BurningEventRun(1, new RunDraft("Burning", Set.of(1), Set.of(Track.HYPER_MAX), START, END, END, END,
                BurningEventData.PROFILE_ID), null, null, RunPhase.SCHEDULED, 0, "", START.minus(Duration.ofDays(1)));
    }

    @Test
    public void aMissingItemBurningQuestIsToldWithHowToGetToIt() {
        String told = BurningEventEnrollment.itemQuestNeeded(shipped);
        assertTrue(told, told.startsWith("Item Burning Plus opens once you complete "));
        assertTrue("the shipped hint says where the quest is", told.contains("5th Job Advancement"));
        assertFalse("a profile without a hint stops at the quest", BurningEventEnrollment.itemQuestNeeded(withItem)
                .contains("5th Job"));
    }

    @Test
    public void existingHyperCharactersEnrollFrom200To258() {
        for (CreationEvidence evidence : new CreationEvidence[]{CreationEvidence.EXISTING, CreationEvidence.UNKNOWN}) {
            assertFalse(evidence + " 199", eligible(Track.HYPER_MAX, plain(199, evidence)));
            assertTrue(evidence + " 200", eligible(Track.HYPER_MAX, plain(200, evidence)));
            assertTrue(evidence + " 258", eligible(Track.HYPER_MAX, plain(258, evidence)));
            assertFalse(evidence + " 259", eligible(Track.HYPER_MAX, plain(259, evidence)));
        }
    }

    @Test
    public void aNewCharacterEnrollsInHyperFromCreationTo258() {
        assertTrue(eligible(Track.HYPER_MAX, plain(1, CreationEvidence.NEW)));
        assertTrue(eligible(Track.HYPER_MAX, plain(9, CreationEvidence.NEW)));
        assertTrue(eligible(Track.HYPER_MAX, plain(10, CreationEvidence.NEW)));
        assertTrue(eligible(Track.HYPER_MAX, plain(150, CreationEvidence.NEW)));
        assertTrue(eligible(Track.HYPER_MAX, plain(258, CreationEvidence.NEW)));
        assertFalse(eligible(Track.HYPER_MAX, plain(259, CreationEvidence.NEW)));
    }

    @Test
    public void aLowLevelIsNeverEvidenceOfANewCharacter() {
        for (int level : new int[]{1, 10, 30, 31}) {
            assertFalse("unknown " + level, eligible(Track.HYPER_MAX, plain(level, CreationEvidence.UNKNOWN)));
            assertFalse("existing " + level, eligible(Track.HYPER_MAX, plain(level, CreationEvidence.EXISTING)));
        }
    }

    @Test
    public void beyondEnrollsFrom260To268WhateverTheCreation() {
        for (CreationEvidence evidence : CreationEvidence.values()) {
            assertFalse(evidence + " 259", eligible(Track.BEYOND, plain(259, evidence)));
            assertTrue(evidence + " 260", eligible(Track.BEYOND, plain(260, evidence)));
            assertTrue(evidence + " 268", eligible(Track.BEYOND, plain(268, evidence)));
            assertFalse(evidence + " 269", eligible(Track.BEYOND, plain(269, evidence)));
        }
    }

    @Test
    public void zeroNeedsItsStoryPrerequisite() {
        Candidate newZero = new Candidate(100, ZERO, false, false, NO_QUESTS,
                CreationEvidence.NEW);
        Candidate storyDone = new Candidate(100, ZERO, false, false, ZERO_STORY_DONE,
                CreationEvidence.NEW);
        Candidate existingDone = new Candidate(230, ZERO, false, false, ZERO_STORY_DONE,
                CreationEvidence.EXISTING);
        Candidate beyondDone = new Candidate(262, ZERO, false, false, ZERO_STORY_DONE,
                CreationEvidence.EXISTING);

        assertFalse(eligible(Track.HYPER_MAX, newZero));
        assertTrue(eligible(Track.HYPER_MAX, storyDone));
        assertTrue(eligible(Track.HYPER_MAX, existingDone));
        assertTrue(eligible(Track.BEYOND, beyondDone));
    }

    @Test
    public void theShippedProfileGatesZeroOnKingdomUnderAttack() {
        int act2 = 40914; // the client's own check (H-02)
        Candidate before = new Candidate(100, ZERO, false, false, q -> q != act2,
                CreationEvidence.NEW);
        Candidate after = new Candidate(100, ZERO, false, false, q -> q == act2,
                CreationEvidence.NEW);

        assertNotNull(BurningEventEnrollment.blocker(Track.HYPER_MAX, before, shipped));
        assertNull(BurningEventEnrollment.blocker(Track.HYPER_MAX, after, shipped));
        assertNull(BurningEventEnrollment.blocker(Track.BEYOND,
                new Candidate(262, ZERO, false, false, q -> q == act2,
                        CreationEvidence.EXISTING), shipped));
    }

    @Test
    public void aWorldSwitchBurnStillGoingBlocksEveryLevelingTrack() {
        assertFalse(eligible(Track.HYPER_MAX, burning(210, true)));
        assertFalse("one burn: a v272 Hyper burn past 260 is a Beyond burn", eligible(Track.BEYOND, burning(262, true)));
        assertTrue(eligible(Track.HYPER_MAX, burning(210, false)));
        assertTrue(eligible(Track.BEYOND, burning(262, false)));
        assertEquals("This character is burning already: one burn at a time.",
                BurningEventEnrollment.blocker(Track.HYPER_MAX, burning(210, true), profile));
    }

    @Test
    public void itemBurningIsForNewCharactersAndIndependentOfLegacyBurns() {
        Candidate burning = new Candidate(230, HERO, true, false, ITEM_PREREQUISITE_DONE,
                CreationEvidence.NEW);
        Candidate noQuest = new Candidate(230, HERO, false, false, NO_QUESTS,
                CreationEvidence.NEW);
        Candidate low = new Candidate(199, HERO, false, false, ITEM_PREREQUISITE_DONE,
                CreationEvidence.NEW);
        Candidate at200 = new Candidate(200, HERO, false, false, ITEM_PREREQUISITE_DONE,
                CreationEvidence.NEW);
        Candidate existing = new Candidate(230, HERO, false, false, ITEM_PREREQUISITE_DONE,
                CreationEvidence.EXISTING);
        Candidate unknown = new Candidate(230, HERO, false, false, ITEM_PREREQUISITE_DONE,
                CreationEvidence.UNKNOWN);

        assertNull(BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, burning, withItem));
        assertNotNull(BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, noQuest, withItem));
        assertNotNull(BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, low, withItem));
        assertNull(BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, at200, withItem));
        assertNotNull("made before the run", BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, existing, withItem));
        assertNotNull("no creation record", BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, unknown, withItem));
    }

    @Test
    public void zerosStoryPrerequisiteGatesItemBurningToo() {
        Candidate zero = new Candidate(230, ZERO, false, false, ITEM_PREREQUISITE_DONE,
                CreationEvidence.NEW);
        Candidate storyDone = new Candidate(230, ZERO, false, false,
                q -> q == ITEM_PREREQUISITE_QUEST_ID || q == BurningEventTestProfile.ZERO_PREREQUISITE_QUEST,
                CreationEvidence.NEW);

        assertNotNull(BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, zero, withItem));
        assertNull(BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, storyDone, withItem));
    }

    @Test
    public void excludedJobsAndRebornCharactersDoNotBurn() {
        assertFalse(eligible(Track.HYPER_MAX, new Candidate(220, PINK_BEAN, false, false,
                NO_QUESTS, CreationEvidence.EXISTING)));
        assertFalse(eligible(Track.HYPER_MAX, new Candidate(220, HERO, false, true,
                NO_QUESTS, CreationEvidence.EXISTING)));
        assertFalse(eligible(Track.BEYOND, new Candidate(262, HERO, false, true,
                NO_QUESTS, CreationEvidence.EXISTING)));
    }

    @Test
    public void teraBlinkHasNoEnrollmentOfItsOwn() {
        assertNotNull(BurningEventEnrollment.blocker(Track.TERA_BLINK, plain(10, CreationEvidence.NEW), profile));
    }

    @Test
    public void onlyACreationInsideTheRunIsNew() {
        BurningEventRun run = run();
        Instant now = START.plus(Duration.ofDays(2));

        assertEquals(CreationEvidence.UNKNOWN, CreationEvidence.of(null, run, now));
        assertEquals(CreationEvidence.EXISTING, CreationEvidence.of(START.minusMillis(1), run, now));
        assertEquals(CreationEvidence.NEW, CreationEvidence.of(START, run, now));
        assertEquals(CreationEvidence.NEW, CreationEvidence.of(now, run, now));
        // a record later than the server's own clock is not trusted
        assertEquals(CreationEvidence.UNKNOWN, CreationEvidence.of(now.plusSeconds(1), run, now));
        assertEquals(CreationEvidence.EXISTING, CreationEvidence.of(START.minus(Duration.ofDays(30)), run, now));
    }

    /** The test profile with its burn.max_characters rule set to that value. */
    private BurningEventData withMaxCharacters(String value) throws Exception {
        Path dir = folder.newFolder("limit" + value).toPath();
        BurningEventTestProfile.write(dir);
        Path rules = dir.resolve(BurningEventData.PROFILE_ID + "-rules.tsv");
        String text = Files.readString(rules);
        String rule = EventSettings.MAX_CHARACTERS + "\t1\t";
        assertTrue(text.contains(rule));
        Files.writeString(rules, text.replace(rule, EventSettings.MAX_CHARACTERS + "\t" + value + "\t"));
        return BurningEventData.read(dir, BurningEventData.PROFILE_ID);
    }

    @Test
    public void aLimitOutsideTheSettingsBoundsIsHeldToThem() throws Exception {
        BurningEventEnrollment.Limit none = BurningEventEnrollment.Limit.of(Track.HYPER_MAX, withMaxCharacters("0"));
        BurningEventEnrollment.Limit many = BurningEventEnrollment.Limit.of(Track.BEYOND, withMaxCharacters("9"));

        assertEquals(1, none.characters());
        assertEquals(BurningModule.MAX_BURNING_PER_ACCOUNT, many.characters());
        BurningEventEnrollment.Holder holder = new BurningEventEnrollment.Holder(Track.HYPER_MAX, 1, 0,
                BurningEventEnrollment.Enrollment.State.ENROLLED, true, "Holder");
        assertEquals("This login's Hyper Burning MAX character of this run is #bHolder#k.",
                BurningEventEnrollment.refusal(List.of(holder), Track.HYPER_MAX, 2, none, List.of()));
    }
}
