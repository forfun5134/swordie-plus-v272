package net.swordie.ms.client.minigames.castlecolumn

/** The stages of a castle column update. */
enum class CastleColumnUpdateType(private val v: Int) {
    Start(1),
    MoveBlock(2),
    Finish(3);

    fun getVal(): Int = v
}
