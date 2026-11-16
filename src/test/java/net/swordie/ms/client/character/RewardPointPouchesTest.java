package net.swordie.ms.client.character;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
public class RewardPointPouchesTest {
    @Test public void approvedDefaultHasEqualWeightForEachListedOutcome(){
        int[][] amounts={{5,8,10,12,15},{20,25,30,35,40,45},{40,45,50,55,60},{110,120,130,140,150,160,170,180,190,200}};
        for(int tier=0;tier<4;tier++){
            var distribution=RewardPointPouches.distribution(2434933+tier);assertNotNull(distribution);
            assertEquals(amounts[tier].length,distribution.totalWeight());
            for(int ticket=0;ticket<amounts[tier].length;ticket++)assertEquals(amounts[tier][ticket],distribution.pick(ticket));
            assertEquals(amounts[tier][amounts[tier].length-1],distribution.maximum());
        }
    }
    @Test public void adjustedWeightsHaveExactBoundariesAndInvalidWeightsFail(){
        var distribution=new RewardPointPouches.Distribution(List.of(new RewardPointPouches.Outcome(5,3),new RewardPointPouches.Outcome(15,1)));
        assertEquals(5,distribution.pick(0));assertEquals(5,distribution.pick(2));assertEquals(15,distribution.pick(3));
        assertThrows(IllegalArgumentException.class,()->distribution.pick(4));assertThrows(IllegalArgumentException.class,()->distribution.pick(-1));
        assertThrows(IllegalArgumentException.class,()->new RewardPointPouches.Distribution(List.of(new RewardPointPouches.Outcome(5,0))));
    }
}
