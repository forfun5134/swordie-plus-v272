package net.swordie.ms.enums

/**
 * Created on 5/30/2018.
 */
enum class ObstacleAtomCreateType(private val v: Byte) {

    NORMAL(0),
    IN_ROW(1),
    TORNADO(2),
    MOB_SKILL(3),
    RADIAL(4),
    DIAGONAL(5),
    FIXED_POS(6),
    GLOOM_METEOR(9),
    // NO, seems to indicate end
    ;

    fun getVal(): Byte = v
}
