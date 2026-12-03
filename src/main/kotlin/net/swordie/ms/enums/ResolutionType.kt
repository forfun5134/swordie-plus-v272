package net.swordie.ms.enums

/**
 * Created on 15/07/2020.
 *
 * @author Asura
 */
enum class ResolutionType(
    internal var v: Int
) {

    Resolution800(1),
    Resolution1024(2),
    Resolution1280(4),
    Resolution1366(3),
    Resolution1920(5);

    fun getVal(): Int = v
    override fun toString(): String = when (this) {
        Resolution800 -> "800"
        Resolution1024, Resolution1280 -> "1024"
        Resolution1366, Resolution1920 -> "1366"
        else -> "0"
    }

    companion object {
        @JvmStatic
        fun getByVal(value: Int): ResolutionType? = values().firstOrNull { it.v == value }
    }
}
