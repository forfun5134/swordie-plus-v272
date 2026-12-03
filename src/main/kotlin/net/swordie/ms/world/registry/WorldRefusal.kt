package net.swordie.ms.world.registry

/**
 * A world change the rules don't allow, or one made against an older record. Nothing was written, except by a refusal
 * whose details name the record's [REVISION] now.
 */
class WorldRefusal internal constructor(
    private val reasonValue: Reason,
    message: String?,
    details: Map<String, Any>,
) : Exception(message) {

    enum class Reason {
        STALE_REVISION,
        WORLD_NOT_FOUND,
        NAME_TAKEN,
        NAME_NOT_OFFERED,
        NAME_LOCKED,
        TYPE_LOCKED,
        HAS_HAD_CHARACTER,
        WORLD_RUNNING,
        CHANNELS_OUT_OF_RANGE,
        PORT_PROBLEM,
    }

    private val detailsValue: Map<String, Any> = java.util.Map.copyOf(details)

    fun reason(): Reason = reasonValue

    /** @return what the refusal is about (the world, the port, the limits), for the API's answer */
    fun details(): Map<String, Any> = detailsValue

    companion object {
        /** The detail a refusal that still recorded something carries: the record's revision after it. */
        const val REVISION: String = "revision"

        /** A refusal about one world, with its id as the only detail. */
        @JvmStatic
        fun of(reason: Reason, worldId: Int, message: String): WorldRefusal =
            WorldRefusal(reason, message, mapOf("worldId" to worldId))
    }
}
