// Signature-only stand-in for net.swordie.ms.constants.MobConstants.
//
// The real file reads the mob templates and the voyage/field-event constants as it loads, which drags in the loader
// tree; the packets only ask it to name an animation, so only that is declared. A signature that drifts shows up at
// the call site.
package net.swordie.ms.constants

object MobConstants {
    @JvmStatic
    fun actionPath(templateId: Int, action: String): String = "Mob/$templateId.img/$action"

    /** A boss clear hands out its NX from its own drop rows, so the kill itself must not roll cubes. */
    @JvmStatic
    fun isBossClearNxMob(templateId: Int): Boolean = false
}
