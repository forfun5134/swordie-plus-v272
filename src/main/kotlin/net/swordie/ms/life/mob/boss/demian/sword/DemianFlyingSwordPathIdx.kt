package net.swordie.ms.life.mob.boss.demian.sword

/** The indexes of the paths a flying sword follows (PathInfo of the sword's data). */
enum class DemianFlyingSwordPathIdx(private val v: Short) {
    Creation(0),
    Bouncing1(1),
    Bouncing2(2),
    Targeting(8);

    fun getVal(): Short = v

    companion object {
        /** @return the path with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Short): DemianFlyingSwordPathIdx? = entries.firstOrNull { it.getVal() == `val` }
    }
}
