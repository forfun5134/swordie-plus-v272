package net.swordie.ms.life.mob.boss.demian.stigma

/** The stages of Demian's stigma hand-over. */
enum class StigmaDeliveryType(private val v: Int) {
    Start(0),
    Success(1),
    Cancel(2);

    fun getVal(): Int = v

    companion object {
        /** @return the stage with this value, or null */
        @JvmStatic
        fun getValBy(`val`: Int): StigmaDeliveryType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
