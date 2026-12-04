package net.swordie.ms.enums

/**
 * What BLACK_FLAME_OF_RESURRECTION_MODIFIED tells the client (the int that starts the packet).
 */
enum class MemorialFlameType(private val v: Int) {

    Applied(0),
    Window(1),
    Clear(2);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): MemorialFlameType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
