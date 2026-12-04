package net.swordie.ms.enums.customscripts

import net.swordie.ms.world.field.Portal

/** The portals that run a script of their own instead of their map data's, keyed by field and portal id. */
enum class CustomPortalScript(private val fieldId: Int, private val portalId: Int) {

    // NameOfScript(FieldId, PortalId)
    amoria_pq_stage2_exit(670010300, 8),
    chuchu_slurpy_tree_habitat_exit(450002250, 1),

    /** Asks before leaving while Gollux's Corrupted Heart is alive. */
    golluxHeartExit(863010700, 1);

    fun getFieldId(): Int = fieldId

    fun getPortalId(): Int = portalId

    companion object {
        /** Points [portal] at its custom script, when this portal has one. */
        @JvmStatic
        fun applyCustomScript(portal: Portal, fieldId: Int, portalId: Int) {
            values().firstOrNull { it.fieldId == fieldId && it.portalId == portalId }
                ?.let { portal.setScript(it.name) }
        }
    }
}
