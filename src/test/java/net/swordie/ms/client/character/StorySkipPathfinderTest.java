package net.swordie.ms.client.character;

import net.swordie.ms.constants.JobConstants.JobEnum;
import org.junit.Assert;
import org.junit.Test;

/**
 * A new Pathfinder is a beginner (job 0, no sub job) in its Partem tutorial, like an Explorer beginner. Skipping the
 * story there asked the Explorer class cards, whose Bowman card has only Marksman and Bowmaster (KB: Pathfinder story
 * skip offered no Pathfinder). The tutorial's map tells the class instead.
 */
public class StorySkipPathfinderTest {

    private static final int PARTEM_RUINS_INTERIOR_1 = 910090301; // the tutorial's first map, where the skip is asked
    private static final int SANGRI_LA = 993166002; // the Explorer tutorial's boat

    @Test
    public void theSkipInThePartemTutorialIsAPathfinder() {
        Assert.assertEquals(Integer.valueOf(JobEnum.PATHFINDER_4.getJobId()),
                StorySkipModule.classOfTutorialField(PARTEM_RUINS_INTERIOR_1));
        Assert.assertEquals(Integer.valueOf(JobEnum.PATHFINDER_4.getJobId()),
                StorySkipModule.classOfTutorialField(910090314)); // Karuppa Town, the tutorial's last map
    }

    @Test
    public void anExplorerTutorialStillGetsTheClassCards() {
        Assert.assertNull(StorySkipModule.classOfTutorialField(SANGRI_LA));
        Assert.assertNull(StorySkipModule.classOfTutorialField(910090300)); // Perion's Deserted Research Lab
        Assert.assertNotNull(StorySkipModule.cardsFor(JobEnum.BOWMAN.getJobId(), 0));
    }
}
