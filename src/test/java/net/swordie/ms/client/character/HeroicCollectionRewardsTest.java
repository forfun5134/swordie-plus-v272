package net.swordie.ms.client.character;

import org.junit.Test;
import static org.junit.Assert.*;

public class HeroicCollectionRewardsTest {
    @Test public void approvedProfileHasExactlyThreeGroupsAndBoxOnlyMesos(){
        for(int tier=0;tier<4;tier++){
            var exploration=HeroicCollectionRewards.roll(tier,false,2,bound->0);
            assertEquals(0,exploration.mesos());assertEquals(3,exploration.items().size());
            assertEquals(2434933+tier,exploration.items().get(0).item());
            var box=HeroicCollectionRewards.roll(tier,true,2,bound->0);
            assertEquals(new long[]{70000,300000,500000,1600000}[tier],box.mesos());
            assertEquals(exploration.items(),box.items());
        }
        var top=HeroicCollectionRewards.roll(3,true,2,bound->bound-1);
        assertEquals(3200000,top.mesos());assertEquals(4000999,top.items().get(2).item());assertEquals(300,top.items().get(2).quantity());
        assertEquals(top,HeroicCollectionRewards.decode(HeroicCollectionRewards.encode(top)));
        assertThrows(IllegalArgumentException.class,()->HeroicCollectionRewards.roll(0,true,1.5,bound->0));
    }
}
