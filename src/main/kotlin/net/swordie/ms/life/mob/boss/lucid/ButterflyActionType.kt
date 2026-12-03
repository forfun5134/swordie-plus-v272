package net.swordie.ms.life.mob.boss.lucid

/** What Lucid's butterflies do next. */
enum class ButterflyActionType(private val v: Int) {
    Add(0),
    Move(1),
    Attack(2),
    Remove(3);

    fun getVal(): Int = v
}
