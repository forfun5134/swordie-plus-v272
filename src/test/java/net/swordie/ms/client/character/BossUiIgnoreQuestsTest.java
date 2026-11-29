package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.requirement.QuestStartCompletionRequirement;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Assume;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * boss_ui_ignore_quests: on, the boss window's buttons and the entry behind them (the window's Enter and the entry NPCs,
 * both through BossPrereqModule) skip the bosses' story quests; off, both ask for them as on GMS.
 */
public class BossUiIgnoreQuestsTest {

    private static final int HELISEUM_FINAL_BATTLE = 38858;
    private static final int GOLLUX_PREQ = 17523;
    private static final int GOLLUX_FACE_OF_FEAR = 17534;
    private static final int LUCID_QUEST = 34330;
    private static final int WILL_QUEST = 37871;
    private static final int HERO = 112;
    private static final int ZERO = 10112;

    @After
    public void clear() {
        FeatureOverrides.clear();
    }

    private static Char character(boolean skipQuests, int job) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, false,
                Feature.BOSS_UI_IGNORE_QUESTS, skipQuests));
        Set<Char> chars = new HashSet<>();
        Account acc = new Account(7, WorldId.Bera.getVal()) {
            @Override
            public Set<Char> getCharacters() {
                return chars;
            }
        };
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(acc);
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(250);
        chr.getAvatarData().getCharacterStat().setJob(job);
        chars.add(chr);
        return chr;
    }

    @Test
    public void offTheEntryAsksForEachBosssStoryQuest() {
        Char chr = character(false, HERO);
        assertFalse(BossUiAccess.isBypassOn(chr));
        assertTrue(BossPrereqModule.needsPrereqs(chr));
        assertEquals(0, BossPrereqModule.getMissingQuest(chr, BossCooldown.Magnus)); // v272: level only
        assertEquals(LUCID_QUEST, BossPrereqModule.getMissingQuest(chr, BossCooldown.LucidHard));
        assertEquals(WILL_QUEST, BossPrereqModule.getMissingQuest(chr, BossCooldown.Will));
        assertFalse(BossUiAccess.getQuestsToShowCompleted(chr).contains(LUCID_QUEST));
        assertFalse(BossUiAccess.getQuestsToShowCompleted(chr).contains(WILL_QUEST));
    }

    @Test
    public void onTheEntryAsksForNoStoryQuest() {
        Char chr = character(true, HERO);
        assertTrue(BossUiAccess.isBypassOn(chr));
        assertFalse(BossPrereqModule.needsPrereqs(chr));
        assertEquals(0, BossPrereqModule.getMissingQuest(chr, BossCooldown.Magnus));
        assertEquals(0, BossPrereqModule.getMissingQuest(chr, BossCooldown.LucidHard));
        assertEquals(0, BossPrereqModule.getMissingQuest(chr, BossCooldown.Will));
    }

    @Test
    public void onTheWindowShowsTheStoryQuestsDone() {
        GameDataAssume.wz();
        List<Integer> shown = BossUiAccess.getQuestsToShowCompleted(character(true, HERO));
        assertTrue(shown.contains(HELISEUM_FINAL_BATTLE));
        assertTrue(shown.contains(LUCID_QUEST));
        assertTrue(shown.contains(WILL_QUEST));
    }

    @Test
    public void zeroNeedsItsOwnStoryOnlyWithTheSettingOff() {
        assertEquals(BossPrereqModule.ZERO_STORY,
                BossPrereqModule.getMissingQuest(character(false, ZERO), BossCooldown.Lucid));
        assertEquals(0, BossPrereqModule.getMissingQuest(character(true, ZERO), BossCooldown.Lucid));
        assertEquals(0, BossPrereqModule.getMissingQuest(character(false, ZERO), BossCooldown.Magnus));
    }

    @Test
    public void aDoneQuestStaysDoneEitherWay() {
        Char chr = character(false, HERO);
        chr.getQuestManager().getQuests().put(LUCID_QUEST, new Quest(LUCID_QUEST, QuestStatus.Completed));
        assertEquals(0, BossPrereqModule.getMissingQuest(chr, BossCooldown.Lucid));
        assertEquals(WILL_QUEST, BossPrereqModule.getMissingQuest(chr, BossCooldown.Will));
    }

    @Test
    public void bypassedBossPrereqSatisfiesFollowUpQuestRequirements() {
        GameDataAssume.wz();
        Char chr = character(true, HERO);
        QuestStartCompletionRequirement needDone = new QuestStartCompletionRequirement(GOLLUX_PREQ, (byte) 2);
        QuestStartCompletionRequirement needNotStarted = new QuestStartCompletionRequirement(GOLLUX_PREQ, (byte) 0);
        assertTrue(needDone.hasRequirements(chr));
        assertFalse(needNotStarted.hasRequirements(chr));
        Assume.assumeTrue("quests.dat not present", QuestData.getQuestInfoById(GOLLUX_FACE_OF_FEAR) != null);
        assertTrue(chr.getQuestManager().canStartQuest(GOLLUX_FACE_OF_FEAR));
    }

    @Test
    public void bypassedBossPrereqDoesNotApplyWhenOffUnderLevelOrInProgress() {
        GameDataAssume.wz();
        QuestStartCompletionRequirement needDone = new QuestStartCompletionRequirement(GOLLUX_PREQ, (byte) 2);
        QuestStartCompletionRequirement needNotStarted = new QuestStartCompletionRequirement(GOLLUX_PREQ, (byte) 0);

        Char off = character(false, HERO);
        assertFalse(needDone.hasRequirements(off));
        assertTrue(needNotStarted.hasRequirements(off));

        Char lowLevel = character(true, HERO);
        lowLevel.getAvatarData().getCharacterStat().setLevel(179);
        assertFalse(needDone.hasRequirements(lowLevel));
        assertTrue(needNotStarted.hasRequirements(lowLevel));

        Char inProgress = character(true, HERO);
        inProgress.getQuestManager().getQuests().put(GOLLUX_PREQ, new Quest(GOLLUX_PREQ, QuestStatus.Started));
        assertFalse(needDone.hasRequirements(inProgress));
        assertFalse(needNotStarted.hasRequirements(inProgress));
    }
}
