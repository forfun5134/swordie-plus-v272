package net.swordie.ms.life.mob

/**
 * How a mob enters the client's view (Mob.appearType, read by CMob::Init). 0 and up are summon effect ids; the
 * negative values below are the fixed types.
 */
object MobAppearType {

    /** Already standing there: no entrance effect. */
    const val NORMAL: Byte = -1

    /** Fades in, as a fresh spawn. */
    const val REGEN: Byte = -2

    /** Takes a dead mob's place; the option is the dead mob's object id. */
    const val REVIVED: Byte = -3

    /** The client reads an option for this type as well; what it shows needs a GMS source. */
    const val WITH_OPTION: Byte = -6

    /** Whether CMob::Init reads an option int after this appear type. */
    @JvmStatic
    fun hasOption(appearType: Byte): Boolean =
        appearType >= 0 || appearType == REVIVED || appearType == WITH_OPTION
}
