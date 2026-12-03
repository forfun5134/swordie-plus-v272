package net.swordie.ms.enums

/**
 * Created by Asura on 10-8-2018.
 */
enum class MiniRoomAction(
    internal var v: Int
) {

    PlaceItem(0),
    PlaceItem_2(1),
    PlaceItem_3(2),
    PlaceItem_4(3),
    SetMesos(4),
    SetMesos_2(5),
    SetMesos_3(6),
    SetMesos_4(7),
    ConfirmTrade(8),
    TradeConfirm(9),
    TradeConfirm2(10),
    TradeConfirm3(11),
    TradeConfirmRemoteResponse(14),
    TradeRestraintItem(15),
    TradeState(16),
    TradeStateCheck(17),
    CreateMiniRoom(18),
    Accept(21),
    EnterMiniRoom(23),
    InviteRequest(24),
    Decline(25),
    ChatSystem(26),
    Chat(27),
    ChatUser(28),
    Avatar(30),
    Exit(31),
    CheckSSN2(34),
    Balloon(29),
    GameTieReq(66),
    GameTieRes(67),
    GameGiveUpReq(68),
    OmokRetreatReq(70),
    OmokRetreatRes(71),
    GameExitAfterGame(72),
    GameCancelExitAfterGame(73),
    GameUserReady(74),
    GameUserCancelReady(75),
    GameUserBoot(76),
    GameUserStart(77),
    GameResult(78),
    GameTimeOver(79),
    OmokPutStoneChecker(80),
    OmokPutStoneCheckerErr(81),
    MemoryTurnUpCard(84);

    fun getVal(): Byte = v.toByte()
    fun isCreateMiniRoomAction(): Boolean = this == CreateMiniRoom
    fun isCommonAction(): Boolean = isCreateMiniRoomAction() || this == Accept || this == EnterMiniRoom || this == InviteRequest || this == Decline || this == Chat || this == Avatar || this == Exit
    fun isMiniGameAction(): Boolean = getVal() >= GameTieReq.getVal() && getVal() <= MemoryTurnUpCard.getVal()
    fun isTradingRoomAction(): Boolean = getVal() >= PlaceItem.getVal() && getVal() <= TradeStateCheck.getVal()

    companion object {
        @JvmStatic
        fun getByVal(value: Byte): MiniRoomAction? = values().firstOrNull { it.v == value.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
    }
}
