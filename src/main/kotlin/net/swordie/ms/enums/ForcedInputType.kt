package net.swordie.ms.enums

/**
 * Created by Asura on 5-9-2018.
 */
enum class ForcedInputType(private val v: Int) {

    Stop(0),
    WalkLeft(1),
    WalkRight(2),
    ClimbUp(3),
    ClimbDown(4),
    JumpLeft(5),
    JumpRight(6),
    JumpUp(7),
    JumpDown(8);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): ForcedInputType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
