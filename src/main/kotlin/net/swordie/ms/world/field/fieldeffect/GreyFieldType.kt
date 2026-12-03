package net.swordie.ms.world.field.fieldeffect

/** What a grey field effect greys out. */
enum class GreyFieldType(private val v: Byte) {
    Field(0),
    Background(1),
    Platform(2),
    BackGroundObject(3),
    NPC(4),
    Player(5),
    Mob(6),
    Portal(7),
    Reactor(8);

    fun getVal(): Byte = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun byVal(`val`: Short): GreyFieldType? = entries.firstOrNull { it.getVal() == `val`.toByte() }
    }
}
