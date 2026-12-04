package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 2/13/2019.
 */
enum class UiScript(private val v: Int) {

    DamageSkinHelp(12),
    UnionRaidStart(17),
    FamiliarHelp(35),
    Guild(50);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): UiScript? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
