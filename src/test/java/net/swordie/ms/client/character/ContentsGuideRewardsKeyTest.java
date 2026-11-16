package net.swordie.ms.client.character;

import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assume;
import org.junit.Test;

import java.util.Map;
import java.util.SortedMap;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ContentsGuideRewardsKeyTest {

    private static final int HILLA_HARD = 8870100;
    private static final int PINK_BEAN_CHAOS = 8820212;
    private static final int CYGNUS_NORMAL = 8850011;

    @Test
    public void aBossRewardGoesToTheRowTheGameDataGivesItsMob() {
        GameDataAssume.wz();
        Map<Integer, Integer> rowOfMob = EtcData.getContentsGuideBossRows();
        Assume.assumeFalse(rowOfMob.isEmpty());
        SortedMap<Integer, int[]> rewards = ContentsGuideRewards.forJob(0);
        assertArrayEquals(new int[]{1162009}, rewards.get(rowOfMob.get(HILLA_HARD)));
        assertArrayEquals(new int[]{1022232, 1132272, 1162025}, rewards.get(rowOfMob.get(PINK_BEAN_CHAOS)));
        assertFalse(rewards.containsKey(rowOfMob.get(CYGNUS_NORMAL)));
    }

    @Test
    public void everyRewardMobHasARowInTheGameData() {
        GameDataAssume.wz();
        Map<Integer, Integer> rowOfMob = EtcData.getContentsGuideBossRows();
        Assume.assumeFalse(rowOfMob.isEmpty());
        for (int mob : new int[]{HILLA_HARD, PINK_BEAN_CHAOS, 8800102, 8880000, 8880725, 8880726, 8800022, 9390602}) {
            assertTrue("mob " + mob, rowOfMob.containsKey(mob));
        }
    }
}
