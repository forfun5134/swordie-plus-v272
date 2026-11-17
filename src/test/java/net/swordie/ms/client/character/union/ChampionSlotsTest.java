package net.swordie.ms.client.character.union;

import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class ChampionSlotsTest {

    private static final int A = 2, S = 3;

    private List<Integer> unlockRanks;

    @Before
    public void setup() {
        WzObject<?, ?> grades = new WzFile("src/test/resources/legion-v272/Etc.wz").getChild("unionChampion.img")
                .getChildByPath("info/slotUnlockChampionGrade");
        unlockRanks = new ArrayList<>();
        for (WzObject<?, ?> grade : grades) {
            unlockRanks.add(((WzProperty<?>) grade).getIntValue());
        }
    }

    @Test
    public void twoSlotsAreOpenFromTheStart() {
        assertEquals(2, ChampionModule.openSlots(slots(), unlockRanks));
    }

    @Test
    public void eachSlotWantsAsManyChampionsAsItsNumberAtItsRank() {
        assertEquals(3, ChampionModule.openSlots(slots(A, A), unlockRanks));
        assertEquals(4, ChampionModule.openSlots(slots(A, A, A), unlockRanks));
        assertEquals(4, ChampionModule.openSlots(slots(S, S, S, A), unlockRanks));
    }

    @Test
    public void theFifthSlotOpensWithFourChampionsAtRankS() {
        assertEquals(5, ChampionModule.openSlots(slots(S, S, S, S), unlockRanks));
        assertEquals(5, ChampionModule.openSlots(slots(S, S, S, S, S), unlockRanks));
    }

    @Test
    public void aSlotHoldingAChampionStaysOpen() {
        assertEquals(3, ChampionModule.openSlots(slots(A, 0, 0), unlockRanks));
        ChampionModule.Slot[] gap = slots(0, 0);
        gap[3] = new ChampionModule.Slot();
        assertEquals(4, ChampionModule.openSlots(gap, unlockRanks));
    }

    private static ChampionModule.Slot[] slots(int... ranks) {
        ChampionModule.Slot[] slots = new ChampionModule.Slot[ChampionModule.MAX_SLOTS];
        for (int i = 0; i < ranks.length; i++) {
            slots[i] = new ChampionModule.Slot();
            slots[i].charId = i + 1;
            slots[i].rank = ranks[i];
        }
        return slots;
    }
}
