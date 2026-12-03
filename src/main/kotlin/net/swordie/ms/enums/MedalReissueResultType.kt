package net.swordie.ms.enums

/**
 * Created on 28-9-2018.
 * @author Asura
 */
enum class MedalReissueResultType(private val v: Byte) {

    Success(0),
    NoMoney(1),
    NoSlot(2),
    AlreadyHas(3),
    Unknown(4);

    fun getVal(): Byte = v
}
