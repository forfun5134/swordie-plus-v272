package net.swordie.ms.life.drop;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;

/**
 * Stellar Detectives collect quests: each item drops from monsters around the player's level, only while its quest
 * runs, until the player holds the quest's count. Garbage in the Wind (59708) is the worked case.
 */
public class QuestLevelDropsTest {

    private static final int GARBAGE_IN_THE_WIND = 59708;
    private static final int LITTER = 4034895;

    // quest -> {item, count}: Traces of Mana, A Space-Gun for Hire, The Price of Knowledge, Tiger Trackers
    private static final Map<Integer, int[]> OTHER_COLLECT_QUESTS = Map.of(
            59714, new int[]{4034894, 20},
            59718, new int[]{4034897, 20},
            59719, new int[]{4034898, 30},
            59723, new int[]{4034893, 5});

    @Test
    public void litterDropsFromMonstersNearThePlayersLevelWhileTheQuestRuns() {
        List<QuestLevelDrops.Rule> rules = QuestLevelDrops.applicable(215, 220, q -> q == GARBAGE_IN_THE_WIND, i -> 3);
        Assert.assertEquals(1, rules.size());
        Assert.assertEquals(LITTER, rules.get(0).item());
    }

    @Test
    public void noLitterWithoutTheQuest() {
        Assert.assertTrue(QuestLevelDrops.applicable(215, 220, q -> false, i -> 0).isEmpty());
    }

    @Test
    public void noLitterOnceTenAreHeld() {
        Assert.assertTrue(QuestLevelDrops.applicable(215, 220, q -> q == GARBAGE_IN_THE_WIND, i -> 10).isEmpty());
    }

    @Test
    public void noLitterFromMonstersFarFromThePlayersLevel() {
        Assert.assertTrue(QuestLevelDrops.applicable(215, 204, q -> true, i -> 0).isEmpty());
        Assert.assertTrue(QuestLevelDrops.applicable(215, 236, q -> true, i -> 0).isEmpty());
        Assert.assertEquals(1, QuestLevelDrops.applicable(215, 205, q -> q == GARBAGE_IN_THE_WIND, i -> 0).size());
        Assert.assertEquals(1, QuestLevelDrops.applicable(215, 235, q -> q == GARBAGE_IN_THE_WIND, i -> 0).size());
    }

    @Test
    public void everyOtherCollectQuestDropsItsItemUntilTheCountIsHeld() {
        OTHER_COLLECT_QUESTS.forEach((quest, need) -> {
            List<QuestLevelDrops.Rule> rules = QuestLevelDrops.applicable(215, 220, q -> q == quest, i -> 0);
            Assert.assertEquals("quest " + quest, 1, rules.size());
            Assert.assertEquals("quest " + quest, need[0], rules.get(0).item());
            Assert.assertTrue("quest " + quest,
                    QuestLevelDrops.applicable(215, 220, q -> q == quest, i -> need[1]).isEmpty());
            Assert.assertEquals("quest " + quest, 1,
                    QuestLevelDrops.applicable(215, 220, q -> q == quest, i -> need[1] - 1).size());
        });
    }
}
