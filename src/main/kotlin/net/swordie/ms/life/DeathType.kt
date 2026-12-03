package net.swordie.ms.life

/** How a life dies; the client picks the animation from it. */
enum class DeathType(private val v: Byte) {
    STAY(0),
    ANIMATION_DEATH(1),
    EXPLODE(2), // self-destruct?
    INSTA_DEATH(3),
    DISAPPEAR(4),
    ANIMATION_DEATH_2(5),
    ANIMATION_DEATH_3(6),
    UNK7(7),
    UNK8(8),
    UNK9(9),
    UNK10(10);

    private constructor(v: Int) : this(v.toByte())

    fun getVal(): Byte = v
}
