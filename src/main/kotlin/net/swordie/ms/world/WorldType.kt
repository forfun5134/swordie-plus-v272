package net.swordie.ms.world

/** The kind of world a channel belongs to. */
enum class WorldType {
    PcBang,
    Normal,
    Reboot,
    Burning,
    Lab;

    fun isDropRestricted(): Boolean = this == Reboot || this == Lab

    /** @return whether a world of this type is a Heroic world (world.type=heroic) */
    fun isHeroic(): Boolean = this == Reboot
}
