package net.swordie.ms.enums

/**
 * Created by Asura on 21-7-2018.
 */
enum class MapTransferType(private val v: Byte) {

    DeleteListRecv(0),
    RegisterListRecv(1),
    DeleteListSend(2),
    RegisterListSend(3),
    Use(4),
    Unknown(5),
    TargetNotExist(6),
    TargetDied(7),
    NotAllowed(8),
    AlreadyInMap(9),
    RegisterFail(10);

    fun getVal(): Byte = v

    fun getByVal(`val`: Byte): MapTransferType? = values().firstOrNull { it.getVal().toInt() == `val`.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
}
