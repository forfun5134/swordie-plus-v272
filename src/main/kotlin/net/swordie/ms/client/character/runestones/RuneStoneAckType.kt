package net.swordie.ms.client.character.runestones

/** What the client says when a rune is touched (RUNE_STONE_ACK). */
enum class RuneStoneAckType(private val v: Int) {
    RequestArrows(1),
    CantUseAnotherRuneYet(2),
    CantUseAnotherRuneYet2(3),

    TooStrongForYouToHandle_Rune(5),
    TooStrongForYouToHandle_Lure(6),
    YouCannotActivateTheRuneRightNow(7),
    TooFarAway(8),
    SecureShowArrows(9);

    fun getVal(): Int = v
}
