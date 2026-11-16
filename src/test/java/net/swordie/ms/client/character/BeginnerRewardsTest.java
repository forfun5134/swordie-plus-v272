package net.swordie.ms.client.character;

import org.junit.Test;
import static org.junit.Assert.*;

public class BeginnerRewardsTest {
    @Test public void verifiedPetAndBadgeHaveIndependentLifetimes() {
        var rewards=BeginnerRewards.rewards(61643);
        assertEquals(2,rewards.size());
        assertEquals(5002099,rewards.get(0).itemId());
        assertEquals(259_200_000L,rewards.get(0).durationMillis());
        assertEquals(1182286,rewards.get(1).itemId());
        assertEquals(0,rewards.get(1).durationMillis());
        assertEquals(33,rewards.get(0).minimumLevel());
        assertTrue(BeginnerRewards.rewards(-1).isEmpty());
    }
}
