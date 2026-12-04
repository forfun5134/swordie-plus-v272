package net.swordie.ms.enums

/**
 * What GUIDE_FORCE_ATOM carries after its type and interaction object id.
 */
enum class GuideForceAtomType(private val v: Int) {

    Mob(0),
    Rect(1),
    CountRect(2),
    Path(3);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): GuideForceAtomType = values().firstOrNull { it.getVal().toInt() == `val` } ?: Mob
    }

}
