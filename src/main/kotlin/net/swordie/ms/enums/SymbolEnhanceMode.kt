package net.swordie.ms.enums

/**
 * The first int of the symbol window's result packets.
 */
enum class SymbolEnhanceMode(private val v: Int) {

    Merge(0),
    LevelUp(1),
    AutoCombine(2);

    fun getVal(): Int = v
}
