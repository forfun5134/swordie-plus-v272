package net.swordie.ms.enums

enum class DebuffObjectType(private val v: Int) {

    SleepGas(1);

    fun getVal(): Int = v

    fun getByVal(`val`: Int): DebuffObjectType? = values().firstOrNull { it.getVal().toInt() == `val` }
}
