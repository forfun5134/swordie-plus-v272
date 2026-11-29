package net.swordie.ms.client.character.union;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** 102198 rank is the character's champion rank: Quest.wz 102187 (Rank A trial) checks rank=1, 102190 rank=4. */
public class ChampionRankRecordTest {

    private static final int B = 1, SS = 4;

    @Test
    public void theRecordCarriesTheSlotRankOfThisCharacter() {
        ChampionModule.Slot[] slots = new ChampionModule.Slot[ChampionModule.MAX_SLOTS];
        slots[0] = slot(11, 0);
        slots[3] = slot(22, B);
        slots[5] = slot(33, SS);
        assertEquals(0, ChampionModule.championRank(slots, 11));
        assertEquals(B, ChampionModule.championRank(slots, 22));
        assertEquals(SS, ChampionModule.championRank(slots, 33));
    }

    @Test
    public void aCharacterWithoutASlotHasNoRank() {
        ChampionModule.Slot[] slots = new ChampionModule.Slot[ChampionModule.MAX_SLOTS];
        slots[1] = slot(11, B);
        assertEquals(-1, ChampionModule.championRank(slots, 12));
    }

    @Test
    public void eachTrialPastBWantsTheRankItStartsFrom() {
        for (int rank = B; rank < ChampionModule.TRIAL_QUESTS.length; rank++) {
            assertEquals(102187 + rank - B, ChampionModule.TRIAL_QUESTS[rank]);
        }
    }

    private static ChampionModule.Slot slot(int charId, int rank) {
        ChampionModule.Slot s = new ChampionModule.Slot();
        s.charId = charId;
        s.rank = rank;
        return s;
    }
}
