package net.swordie.ms.enums;

/**
 * @author Sjonnie
 * Created on 7/21/2018.
 */
public enum MonsterCollectionResultType {
    CollectionCompletionRewardSuccess(0),
    CollectionCompletionRewardError(1),
    CompleteCollectionBeforeClaim(2),
    FullInventory(3),
    AlreadyClaimedReward(4),
    CompleteCollectionBeforeClaim2(5),
    TryAgainInAMoment(6),
    CannotDoRightNow(7),
    ExploreBegin(8),
    ExplorationBoxSuccess(9),
    NotEnoughExplorationSlots(10),
    NoMonstersForExploring(11),
    AllMonstersExploring(12),
    NewMonsterAdded(13),
    CantOpenMonsterCollection(14),
    MedalAlreadyObtained(15),
    ExplorationRewardLimit(18);

    private final int val;

    MonsterCollectionResultType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
