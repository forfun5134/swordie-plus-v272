package net.swordie.ms.connection

import net.swordie.ms.util.Util

/**
 * A packet on its way over a TCP socket: the raw bytes, plus the two things every MapleStory frame carries (its opcode
 * in the first two bytes, and whether the frame ends with an extra section).
 *
 * [InPacket] is what the client sent, [OutPacket] what the server sends. Both are `is Packet`, so the Netty pipeline
 * deals with one type, and the loggers and encoders take this one.
 *
 * The accessors stay `getData()`/`setData()`/`getHeader()`/`size()` rather than Kotlin properties: Java callers
 * (`Client.write(Packet)`, the Netty encoders, the packet log) read them, and the subclasses override them with a
 * growing buffer that a property could not keep in sync (a property initialiser in the base constructor would write
 * through the subclass override before the subclass has initialised its buffer).
 */
open class Packet(data: ByteArray) {

    private var data: ByteArray = data.copyOf()

    private var extraSection: Boolean = false

    /** How many bytes the frame holds. */
    open fun getLength(): Int = data.size

    /** The opcode in the first two bytes, little endian; 0xFFFF for a frame too short to have one. */
    open fun getHeader(): Int {
        if (data.size < 2) {
            return 0xFFFF
        }
        return (data[0].toInt() and 0xFF) + ((data[1].toInt() and 0xFF) shl 8)
    }

    /**
     * The bytes of the frame. This is a copy: the caller keeps it after the packet (and its buffer) is released back
     * to Netty.
     */
    open fun getData(): ByteArray = data.copyOf()

    /** Replaces the bytes of the frame. */
    open fun setData(newData: ByteArray) {
        data = newData.copyOf()
    }

    /** The frame as it stands, for the subclasses that keep a buffer of their own. */
    protected fun dataOf(): ByteArray = data

    override fun toString(): String = "[Pck] | " + Util.readableByteArray(data)

    // `open`: the Java class implemented Cloneable and declared `public Packet clone()`, which InPacket and OutPacket
    // overrode. Kotlin's Any.clone() is protected and final, so this has to be an explicit `open` member.
    public open fun clone(): Packet = Packet(dataOf()).also { it.setExtraSection(hasExtraSection()) }

    /** Whether the packet ends with an extra section the client reads apart from the main body (flagged in the frame). */
    fun hasExtraSection(): Boolean = extraSection

    protected fun setExtraSection(extraSection: Boolean) {
        this.extraSection = extraSection
    }

    /** Gives the frame's buffer back, when it has one. */
    open fun release() {}

    /** The size of the frame, or -1 when there is no data. */
    open fun size(): Int = getData().size

    companion object {
        /** Packets at least this big are encrypted with a 1452-byte first block (see `MapleCrypto`). */
        const val MAX_SHORT_PACKET_SIZE: Int = 0xFF00
    }
}
