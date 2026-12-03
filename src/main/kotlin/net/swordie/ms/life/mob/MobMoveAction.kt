package net.swordie.ms.life.mob

/**
 * A mob's action as the move action byte carries it (CMob::Init, 272 move order reader 0x142347500): the action times
 * two, plus 1 when facing left.
 */
enum class MobMoveAction(private val action: Int) {
    MOVE(1),
    STAND(2);

    fun facing(left: Boolean): Byte = (action shl 1 or (if (left) 1 else 0)).toByte()
}
