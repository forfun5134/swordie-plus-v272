package net.swordie.ms.enums

enum class AndroidLookRequestType(private val value: Int) {

    OtherLook(0);

    fun getValue(): Int = value

    fun getByValue(value: Int): AndroidLookRequestType? = values().firstOrNull { it.getValue() == value }
}
