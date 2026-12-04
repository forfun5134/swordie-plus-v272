package net.swordie.ms.enums

/**
 * Created on 17-2-2019.
 *
 * @author Asura
 */
enum class ProgressMessageFontType(private val v: Int) {

    Normal(1),
    Bold(2),
    Normal2(3),
    Squished(4);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): ProgressMessageFontType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
