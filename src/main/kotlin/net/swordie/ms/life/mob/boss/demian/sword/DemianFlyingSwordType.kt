package net.swordie.ms.life.mob.boss.demian.sword

/** Which of Demian's flying swords a node belongs to. */
enum class DemianFlyingSwordType(private val v: Byte) {
    MainSword(0),

    /** Smaller 2nd sword that is spawned if 7/7 stigma is reached. */
    SecondSword(1);

    fun getVal(): Byte = v

    companion object {
        /** @return the sword with this value, or null */
        @JvmStatic
        fun getValBy(`val`: Int): DemianFlyingSwordType? = entries.firstOrNull { it.getVal() == `val`.toByte() }
    }
}
