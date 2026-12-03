package net.swordie.ms.enums

/**
 * Created on 12/13/2017.
 */
enum class CharSelectType(private val v: Byte) {

    InAlba(39),
    ClientAlreadyRunning(55),
    HavingTroubleLoggingIn(67);

    fun getVal(): Byte = v
}
