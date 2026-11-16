package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.requirement.QuestStartItemRequirement;
import net.swordie.ms.client.character.quest.requirement.QuestStartJobRequirement;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.junit.Assert;
import org.junit.Test;

import java.util.Set;

/** A job medal quest's start check: its job list decides; a medal it lists without a count is the reward. */
public class JobMedalModuleTest {

    private static final int JUNIOR_ADVENTURER = 1142108;

    private static QuestInfo juniorAdventurer() {
        return medalQuest(JUNIOR_ADVENTURER, 0);
    }

    private static QuestInfo medalQuest(int medalId, int count) {
        QuestInfo qi = new QuestInfo();
        qi.setMedalItemId(medalId);
        QuestStartJobRequirement jobs = new QuestStartJobRequirement();
        jobs.addJobReq((short) 110);
        jobs.addJobReq((short) 112);
        qi.addRequirement(jobs);
        QuestStartItemRequirement medal = new QuestStartItemRequirement();
        medal.setId(medalId);
        medal.setQuantity(count);
        qi.addRequirement(medal);
        return qi;
    }

    private static Char withJob(int job) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    @Test
    public void aListedJobStartsItWithoutTheMedal() {
        Assert.assertTrue(JobMedalModule.meetsStart(withJob(112), juniorAdventurer()));
    }

    @Test
    public void anotherClassDoesNot() {
        Assert.assertFalse(JobMedalModule.meetsStart(withJob(1110), juniorAdventurer()));
    }

    @Test
    public void aMedalTheStoryGivesIsNotGivenHere() {
        // Quest.wz 29925 Aran in Memory, v272 37236-37240: the medal with count 1, given by the class's quests
        Assert.assertFalse(JobMedalModule.meetsStart(withJob(112), medalQuest(JUNIOR_ADVENTURER, 1)));
    }

    @Test
    public void theTableNeedsTheJobTheLevelAndAStoryMedalInHand() {
        JobMedalModule.MedalQuest junior = new JobMedalModule.MedalQuest(29901, JUNIOR_ADVENTURER, 30, false,
                Set.of(110, 112));
        Char hero = withJob(112);
        hero.getAvatarData().getCharacterStat().setLevel(30);
        Assert.assertTrue(JobMedalModule.mayStart(hero, junior));
        hero.getAvatarData().getCharacterStat().setLevel(29);
        Assert.assertFalse(JobMedalModule.mayStart(hero, junior));
        hero.getAvatarData().getCharacterStat().setLevel(30);
        JobMedalModule.MedalQuest story = new JobMedalModule.MedalQuest(29901, JUNIOR_ADVENTURER, 0, true,
                Set.of(112));
        Assert.assertFalse(JobMedalModule.mayStart(hero, story));
        Assert.assertFalse(JobMedalModule.mayStart(withJob(1110), junior));
    }

    @Test
    public void aQuestWithoutAJobListIsNoJobMedal() {
        QuestInfo qi = new QuestInfo();
        qi.setMedalItemId(JUNIOR_ADVENTURER);
        Assert.assertFalse(JobMedalModule.meetsStart(withJob(112), qi));
    }
}
