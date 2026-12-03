package net.swordie.ms.client.social.miniroom

/** The kinds of mini room the client can open. */
enum class MiniRoomType(private val v: Int) {
    OmokGame(1),
    MemoryGame(2),
    BattleRpsGame(3),
    TradingRoom(4),
    PersonalShop(5),
    EntrustedShop(6),
    CashTradingRoom(7),
    Wedding(8),
    EventTradingRoom(9),
    MultiYutGame(10),
    SignRoom(11),
    TenthAnniversaryBoardGame(12),
    BingoGame(13),
    OmokRenewal(14),
    MemoryGame2013(15),
    OneCardGameRoom(16),
    MultiYutGameUseSkill(17),
    UIRunnerMiniGame(18);

    fun getVal(): Int = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): MiniRoomType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
