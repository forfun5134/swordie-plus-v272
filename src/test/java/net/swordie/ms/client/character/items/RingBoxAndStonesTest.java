package net.swordie.ms.client.character.items;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Jade Boss Ring Selection Boxes and mixed grindstones. */
public class RingBoxAndStonesTest {
    private static ItemBoxRewards.Reward ring(int id, double weight, int stars) {
        return new ItemBoxRewards.Reward(id, 1, 0, "", weight, stars, "");
    }

    @Test
    public void levelChoiceOffersEachRingOnce() {
        ItemBoxRewards.Box box = new ItemBoxRewards.Box(2832934, "chooselevel", List.of(
                ring(1113098, 1.05, 1), ring(1113098, 0.87, 2), ring(1113098, 0.19, 3),
                ring(1113329, 1.05, 1), ring(1113329, 0.87, 2)));
        assertTrue(box.isChoice());
        List<ItemBoxRewards.Reward> offered = ItemBoxRewards.rewardsFor(null, box);
        assertEquals(2, offered.size());
        assertEquals(1113098, offered.get(0).itemId());
        assertEquals(1113329, offered.get(1).itemId());
    }

    @Test
    public void grindstoneTwinsGoBothWays() {
        assertEquals(2539002, RingPolish.twinOf(2539001));
        assertEquals(2539001, RingPolish.twinOf(2539002));
        assertEquals(0, RingPolish.twinOf(2539005));
    }
}
