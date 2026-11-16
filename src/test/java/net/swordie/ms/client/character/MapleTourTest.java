package net.swordie.ms.client.character;
import org.junit.Test;
import static org.junit.Assert.*;
public class MapleTourTest {
    @Test public void observedHighestDungeonRewardsAndOwnerRateMatch(){
        assertEquals(19_717_470L,MapleTour.quoteClear(206,1));
        assertEquals(22_658_750L,MapleTour.quoteClear(233,1));
        assertEquals(24_183_859L,MapleTour.quoteClear(247,1));
        assertEquals(24_510_668L,MapleTour.quoteClear(250,1));
        assertEquals(49_021_336L,MapleTour.quoteClear(300,2));
        assertEquals(39_434_940L,MapleTour.quoteClear(206,2));
        assertEquals(19_063_853L,MapleTour.quoteClear(200,1));
    }
    @Test public void unsupportedInputsNeverInventRewards(){
        for(int level:new int[]{0,105,199,301})assertThrows(IllegalArgumentException.class,()->MapleTour.quoteClear(level,2));
        for(double rate:new double[]{0,-1,1.5,Double.NaN,Double.POSITIVE_INFINITY,10001})assertThrows(IllegalArgumentException.class,()->MapleTour.quoteClear(250,rate));
    }
}
