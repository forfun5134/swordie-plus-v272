package net.swordie.ms.client.character;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;

public class FastTravelFavoritesTest {

    private static final Map<Integer, int[]> GUIDE = Map.of(
            8, new int[]{0, 104020000},
            9, new int[]{0, 100000000},
            232, new int[]{-1, 100000000},
            2000, new int[]{0, 800000000});

    @Test
    public void slotsAreNumberedInTheOrderSaved() {
        Assert.assertEquals("0=0/100000000;1=0/800000000",
                FastTravelFavorites.recordValue(List.of(9, 2000), GUIDE));
        Assert.assertEquals("0=0/104020000;1=-1/100000000",
                FastTravelFavorites.recordValue(List.of(8, 232), GUIDE));
    }

    @Test
    public void unknownRowsAreSkippedAndAnEmptySaveClears() {
        Assert.assertEquals("0=0/100000000", FastTravelFavorites.recordValue(List.of(77, 9), GUIDE));
        Assert.assertEquals("", FastTravelFavorites.recordValue(List.of(), GUIDE));
    }
}
