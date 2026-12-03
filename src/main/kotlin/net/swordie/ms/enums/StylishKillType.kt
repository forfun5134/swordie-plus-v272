package net.swordie.ms.enums

/**
 * Created by Asura on 10-5-2018.
 */
enum class StylishKillType(private val v: Byte) {

    MULTI_KILL(0),
    COMBO(1);

    fun getVal(): Byte = v

    fun getByVal(`val`: Byte): StylishKillType? = values().firstOrNull { it.getVal().toInt() == `val`.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
}
