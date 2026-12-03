package net.swordie.ms.life.mob

/** How a mob is tied to another mob's zone (mob enter pair list, MOB_REGISTER_REL_MOB_ZONE). */
enum class RelMobZoneType(private val v: Int) {
    SHADOW_ZONE(5);

    fun getVal(): Int = v
}
