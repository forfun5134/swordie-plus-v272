package net.swordie.ms.client.character;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class HeroicGiftRewardsTest {
    @Test public void fourStagesHaveFixedMesosAndOrderedBoxes() {
        var stages = HeroicGiftRewards.stages();
        assertEquals(List.of(2434258, 2434259, 2434260, 2434261), stages.stream().map(HeroicGiftRewards.Stage::boxId).toList());
        assertEquals(List.of(30,100,150,200), stages.stream().map(HeroicGiftRewards.Stage::minimumLevel).toList());
        assertEquals(List.of(50_000_000L,50_000_000L,100_000_000L,200_000_000L), stages.stream().map(HeroicGiftRewards.Stage::mesos).toList());
        assertEquals(List.of(0,0,0,0), stages.stream().map(HeroicGiftRewards.Stage::nextBoxId).toList());
        assertEquals(501044, HeroicGiftRewards.acquisitionQuestId());
        assertNull(HeroicGiftRewards.forBox(2434939));
    }
    @Test public void ownerRulesAreOneCouponAndOnlyRockExpires() {
        for (var stage : HeroicGiftRewards.stages()) {
            int coupons = stage.items().stream().filter(i -> i.itemId()==2350000).mapToInt(HeroicGiftRewards.RewardItem::quantity).sum();
            assertEquals(stage.number()==2 || stage.number()==3 ? 1 : 0, coupons);
            for (var item : stage.items()) assertEquals(item.itemId()==5040015 ? 7*86_400_000L : 0, item.durationMillis());
        }
        assertEquals(List.of(30,5), HeroicGiftRewards.forBox(2434261).items().stream().map(HeroicGiftRewards.RewardItem::quantity).toList());
    }
}
