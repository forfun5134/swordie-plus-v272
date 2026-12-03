package net.swordie.ms.life.mob.boss.verushilla

/** What a Verus Hilla death counter shows. */
enum class SkullDeathCountType(private val v: Int) {
    Red(0),
    Green(1),
    Gone(2);

    fun getVal(): Int = v
}
