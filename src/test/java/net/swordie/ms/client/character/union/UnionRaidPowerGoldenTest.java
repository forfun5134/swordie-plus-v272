package net.swordie.ms.client.character.union;

import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** Etc.wz mapleUnion.img RaidInfo/attackPower/Level brackets, and Raid Power taking the highest Legion Power members. */
public class UnionRaidPowerGoldenTest {
    @Test
    public void levelMultiplierBracketEdges() {
        int[][] edges = {{60, 5}, {99, 5}, {100, 4}, {139, 4}, {140, 7}, {179, 7}, {180, 8}, {199, 8}, {200, 10},
                {209, 10}, {210, 11}, {219, 11}, {220, 115}, {229, 115}, {230, 12}, {239, 12}, {240, 125}, {249, 125},
                {250, 13}, {259, 13}, {260, 135}, {269, 135}, {270, 14}, {279, 14}, {280, 145}, {289, 145},
                {290, 15}, {299, 15}, {300, 155}};
        for (int[] e : edges) {
            double want = e[1] >= 100 ? e[1] / 100.0 : e[1] / 10.0;
            assertEquals("level " + e[0], want, GameConstants.getUnionMultiplier(e[0]), 1e-9);
        }
    }

    @Test
    public void raidMembersAreTheHighestPower() {
        List<Integer> powers = List.of(5, 90, 40, 70, 10);
        assertEquals(List.of(90, 70, 40), Union.highestPower(powers, Integer::longValue, 3));
        assertEquals(5, Union.highestPower(powers, Integer::longValue, 9).size());
        assertEquals(List.of(), Union.highestPower(powers, Integer::longValue, 0));
    }
}
