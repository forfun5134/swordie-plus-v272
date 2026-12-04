package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life
import net.swordie.ms.util.Position
import org.apache.logging.log4j.LogManager

/**
 * @author Sjonnie
 * Created on 8/16/2018.
 */
class MovementInfo : Encodable {
    private var encodedGatherDuration: Int = 0
    private var oldPos: Position? = null
    private var oldVPos: Position? = null
    private var movements: MutableList<Movement> = ArrayList()
    private var keyPadState: Byte = 0
    private var unkInt: Int = 0
    private var keyPads: ByteArray = ByteArray(0)

    constructor(oldPos: Position?, oldVPos: Position?) {
        this.oldPos = oldPos
        this.oldVPos = oldVPos
    }

    constructor(inPacket: InPacket) {
        decode(inPacket)
    }

    fun applyTo(chr: Char) {
        for (m in getMovements()) {
            m.applyTo(chr)
        }
    }

    fun applyTo(life: Life) {
        for (m in getMovements()) {
            m.applyTo(life)
        }
    }

    fun decode(inPacket: InPacket) {
        encodedGatherDuration = inPacket.decodeInt()
        unkInt = inPacket.decodeInt()
        oldPos = inPacket.decodePosition()
        oldVPos = inPacket.decodePosition()
        movements = parseMovement(inPacket)
        keyPadState = inPacket.decodeByte()
        keyPads = ByteArray(keyPadBytes())
        for (i in keyPads.indices) {
            keyPads[i] = inPacket.decodeByte()
        }
    }

    private fun keyPadBytes(): Int = ((keyPadState.toInt() and 0xFF) + 1) / 2

    override fun encode(outPacket: OutPacket) {
        encode(outPacket, false)
    }

    fun encode(outPacket: OutPacket, passive: Boolean) {
        encodeWithoutKeyPads(outPacket)
        // v265 sends the key pad part with every path
        outPacket.encodeByte(keyPadState)
        outPacket.encodeArr(if (keyPads.size == keyPadBytes()) keyPads else ByteArray(keyPadBytes()))
    }

    /** The path alone: MOB_MOVE's reader (CMob::OnMove) skips the key pad count and nibbles. */
    fun encodeWithoutKeyPads(outPacket: OutPacket) {
        outPacket.encodeInt(encodedGatherDuration)
        outPacket.encodeInt(unkInt)
        outPacket.encodePosition(oldPos)
        outPacket.encodePosition(oldVPos)
        outPacket.encodeShort(movements.size.toShort())
        for (m in movements) {
            m.encode(outPacket)
        }
    }

    fun getKeyPadState(): Byte = keyPadState

    fun getMovements(): MutableList<Movement> = movements

    companion object {
        private val log = LogManager.getLogger()

        /**
         * The v271 element grammar, from the client's path encoder 0x140dce130 (v265 0x140bf8ac0). The type numbers moved
         * (some types were removed and added), and every element with the common tail (move action, elapse, forced stop)
         * now has a fifth tail byte (read by the classes). Same field shapes per class as v265.
         */
        private fun parseMovement(inPacket: InPacket): MutableList<Movement> {
            val res = ArrayList<Movement>()
            val size = inPacket.decodeShort()
            for (i in 0 until size.toInt()) {
                val type = inPacket.decodeByte()
                when (type.toInt() and 0xFF) {
                    // x, y, vx, vy, fh, [foot for 15/17/108], x offset, y offset, short, tail (108: an int first)
                    0, 8, 15, 17, 19,
                    72, 73, 74, 75, 76, 77,
                    93, 107, 108 ->
                        res.add(MovementNormal(inPacket, type))

                    // vx, vy, [foot for 21/22], [x/y offset for 63], tail
                    1, 2, 18, 21, 22, 24,
                    63, 65, 66, 67, 68, 69, 70, 98 ->
                        res.add(MovementJump(inPacket, type))

                    // x, y, fh, int, tail
                    3, 4, 5, 6, 7, 9, 10, 11, 13, 26, 27,
                    55, 56, 57, 83, 84, 85, 88, 110 ->
                        res.add(MovementTeleport(inPacket, type))

                    12 -> // one byte, no tail
                        res.add(MovementStatChange(inPacket, type))

                    14, 16, // vx, vy, foot, tail
                    28 -> // x, y, fh, tail (same shape)
                        res.add(MovementStartFallDown(inPacket, type))

                    // x, y, vx, vy, tail
                    23, 29, 101, 102 ->
                        res.add(MovementFlyingBlock(inPacket, type))

                    // int, tail
                    31, 32, 44 ->
                        res.add(MovementNew1(inPacket, type))

                    52 -> // x, y, vx, vy, short, tail
                        res.add(MovementOffsetX(inPacket, type))

                    59, 71 -> // x, y, vx, vy, fh, tail
                        res.add(MovementAngle(inPacket, type))

                    else ->
                        // the tail only (92: an int first; 80/82: their own block, no tail); the encoder's default case
                        res.add(MovementAction(inPacket, type))
                }
            }
            return res
        }
    }
}
