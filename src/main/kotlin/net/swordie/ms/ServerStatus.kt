package net.swordie.ms

/** The server's state on the world select screen. */
enum class ServerStatus(private val byteValue: Byte) {
    NORMAL(0),
    BUSY(1),
    FULL(2);

    fun getValue(): Byte = byteValue
}
