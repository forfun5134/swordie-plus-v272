package net.swordie.ms.enums

/**
 * Created on 11/17/2017.
 */
enum class PicStatus(private val v: Byte) {

    CREATE_PIC(0),
    ENTER_PIC(1),
    IGNORE(2),
    OUTDATED(4);

    fun getVal(): Byte = v
}
