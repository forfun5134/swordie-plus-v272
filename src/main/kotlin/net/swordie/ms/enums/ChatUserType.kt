package net.swordie.ms.enums

/**
 * Created on 1/18/2018.
 */
enum class ChatUserType(private val v: Byte) {

    User(0),
    Admin(1);

    fun getVal(): Byte = v
}
