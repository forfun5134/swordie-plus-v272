package net.swordie.ms.world.field

/** http://mapleref.wikia.com/wiki/Portal */
enum class PortalType(private val v: Byte) {
    StartPoint(0),
    PortalInvisible(1),
    PortalVisible(2),
    PortalCollision(3),
    PortalChangable(4),
    PortalChangableInvisible(5),
    TownPortalPoint(6),
    PortalScript(7),
    PortalScriptInvisible(8),
    PortalCollisionScript(9),
    PortalHidden(10),
    PortalScriptHidden(11),
    PortalCollisionJump(12),
    PortalCollisionCustom(13),
    PortalCollisionInvisibleChangable(14), // ?

    /** On map ID 910800200 (USA Pinball map) */
    PortalUnk(15), // ?

    /** On map ID 992047000 (Oz 47th floor) */
    PortalUnk2(16), // ?

    /** touch to move to tn in the same map (horizontalImpact set) */
    PortalCollisionTeleport(17),

    /** touch to be launched by horizontalImpact/verticalImpact */
    PortalCollisionJumpPad(18);

    fun getVal(): Byte = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getTypeByInt(i: Int): PortalType? = entries.firstOrNull { it.getVal() == i.toByte() }
    }
}
