package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 7/21/2018.
 */
enum class MonsterCollectionResultType(private val v: Int) {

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

    fun getVal(): Int = v
}
