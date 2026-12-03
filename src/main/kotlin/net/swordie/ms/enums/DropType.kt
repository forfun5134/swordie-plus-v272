package net.swordie.ms.enums

/**
 * Created on 2/21/2018.
 */
enum class DropType(private val v: Byte) {

    Mesos(0),
    Item(1);

    fun getVal(): Byte = v
}
