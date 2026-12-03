package net.swordie.ms.life.mob.boss.lucid

/** The nine butterflies Lucid can send, by colour and size. */
enum class ButterflyType(private val v: Int) {
    PurpleBig(0),
    PurpleMed(1),
    PurpleSmall(2),
    PinkBig(3),
    PinkMed(4),
    PinkSmall(5),
    BlueBig(6),
    BlueMed(7),
    BlueSmall(8);

    fun getVal(): Int = v
}
