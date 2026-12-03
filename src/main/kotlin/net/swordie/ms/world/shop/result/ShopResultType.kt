package net.swordie.ms.world.shop.result

/** The result code a shop answer carries; some carry a number after them, which the packet writes. */
enum class ShopResultType(private val v: Int) {
    Buy(0),
    NotEnoughInStockMsg(1),
    NotEnoughMesosMsg(2),
    NotEnoughPointsMsg(3),
    RequireFloorEnterMsg(4), // int
    DoNotMeetReqsMsg(5),
    NotMeetQuestReqsMsg(6),
    ItemCannotBePurchasedMsg(7),
    CannotBePurchasedRnMsg(8),
    NotMeetRankMsg(9),
    FullInvMsg(10),
    Update(11), // *
    VendorNotEnoughInStockMsg(12),
    GeneralErrorMsg(13),
    CannotHoldMoreMesosMsg(14),
    MesoCapPerTransaction2mMsg(15),
    TooManyMesosMsg(16),
    Success(17),
    NotEnoughInStockMsg2(18),

    // 20 doesn't exist?
    NotEnoughMesosMsg2(20),
    NeedMoreItemsMsg(21),
    NotEnoughStarCoinsMsg(22),
    MustBeUnderLevelMsgInt(23),
    MustBeOverLevelMsgInt(24),
    ItemPurchaseDateExpiredMsg(25),
    ItemHasBeenOutstockedMsgInt(26),
    CanOnlyBeBoughtOneByOneMsg(27),
    CannotBeMovedMsg(28),
    ShopRestockedMsgInt(29),
    CanOnlyPurchaseXMoreMsgInt(30),
    InactiveIPThereforeNoTradeMsg1Int(32),
    DifferentIPSoNoTradeAfterXMinMsgInt(33),
    CannotBeUsedMsg(34),
    CannotBeDoneOnThisWorldMsgByte(35),
    ItemDetailsChangedMsg(36),
    Below15LimitMsg(37),

    No(-1);

    fun getVal(): Int = v
}
