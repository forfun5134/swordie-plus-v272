package net.swordie.ms.enums

/**
 * How REMOVE_FORCE_ATOM picks the force atoms to remove (the int that starts the packet).
 */
enum class RemoveForceAtomType(private val v: Int) {

    ByKeyAndChar(1),
    ByKeyAndChar2(2),
    ByKeys(3);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): RemoveForceAtomType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
