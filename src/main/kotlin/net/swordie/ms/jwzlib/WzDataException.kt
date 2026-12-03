package net.swordie.ms.jwzlib

/**
 * The wz folder can't serve a .wz: the message says what to do about it, so it's printed without a stack trace.
 *
 * The server catches this in the loaders to log one line and keep going (`EtcData`, `ForceAtomData`), which is why
 * the stack trace stays empty.
 */
class WzDataException(message: String) : IllegalStateException(message) {

    override fun fillInStackTrace(): Throwable = this

    override fun toString(): String = message ?: ""
}
