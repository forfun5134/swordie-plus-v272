package net.swordie.ms.enums

/**
 * OPEN_URL's type: without a url the client shows this type's notice instead (client 0x14548bcf0).
 */
enum class OpenUrlType(private val v: Byte) {

    Broadcast(1),
    Guide(2);

    fun getVal(): Byte = v
}
