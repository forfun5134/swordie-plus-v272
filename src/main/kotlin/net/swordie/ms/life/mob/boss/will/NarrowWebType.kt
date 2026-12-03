package net.swordie.ms.life.mob.boss.will

/** What WILL's spider webs do. */
enum class NarrowWebType(private val v: Int) {
    Add(3),
    Remove(4),
    RemoveAll(5);

    fun getVal(): Int = v
}
