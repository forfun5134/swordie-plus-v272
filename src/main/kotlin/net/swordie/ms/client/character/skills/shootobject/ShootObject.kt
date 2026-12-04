package net.swordie.ms.client.character.skills.shootobject

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.Position

/**
 * Created on 4-4-2019.
 *
 * @author Asura
 */
class ShootObject(
    private var owner: Char?,
    private var skillId: Int = 0,
    private var slv: Int = 0,
    private var id: Int = 0,
    private var direction: Short = 0,
    private var position: Position? = null,
    private var delay: Int = 0,
    private var flip: Boolean = false,
    private var isCrystal: Boolean = false,
    private var crystalPosition: Position? = null,
) {
    private var isUnk: Boolean = false
    private var unknownInt1: Int = 0
    private var unknownInt2: Int = 0
    private var unknownInt3: Int = 0
    private var index: Int = 0
    private var position2: Position? = null
    private var unkPosition: Position? = null

    constructor(owner: Char?, inPacket: InPacket) : this(owner) {
        skillId = inPacket.decodeInt()
        slv = inPacket.decodeInt()
        id = inPacket.decodeInt()
        // v265 order (client writer and the reference server): int, short direction, start and end position,
        // delay, flip, int, crystal, arrow, int
        unknownInt1 = inPacket.decodeInt()
        direction = inPacket.decodeShort()
        position = inPacket.decodePosition()
        position2 = inPacket.decodePosition()
        delay = inPacket.decodeInt()
        flip = inPacket.decodeByte().toInt() != 0
        unknownInt2 = inPacket.decodeInt()
        isCrystal = inPacket.decodeByte().toInt() != 0
        if (isCrystal()) {
            crystalPosition = inPacket.decodePositionInt()
        }
        isUnk = inPacket.decodeByte().toInt() != 0
        if (isUnk()) {
            unkPosition = inPacket.decodePositionInt()
        }
        unknownInt3 = inPacket.decodeInt()
        index = inPacket.decodeInt() // v271: the object's index in the request
        inPacket.decodeInt() // 272 0x1443dcb90 ends each object with the record tail int
    }

    fun getUnknownInt1(): Int = unknownInt1

    fun getUnknownInt2(): Int = unknownInt2

    fun getUnknownInt3(): Int = unknownInt3

    fun getPosition2(): Position? = position2

    fun encodeShootObjectRemote(outPacket: OutPacket) {
        outPacket.encodeInt(getSkillId())
        outPacket.encodeInt(getSlv())
        outPacket.encodeInt(getId())
        outPacket.encodeInt(unknownInt1)
        outPacket.encodeShort(getDirection())
        outPacket.encodePosition(getPosition()) // start
        outPacket.encodePosition(position2 ?: getPosition()) // end
        outPacket.encodeInt(getDelay())
        outPacket.encodeByte(isFlip())
        outPacket.encodeInt(unknownInt2)
        outPacket.encodeByte(isCrystal())
        if (isCrystal()) {
            outPacket.encodePositionInt(getCrystalPosition())
        }
        outPacket.encodeByte(isUnk())
        if (isUnk()) {
            outPacket.encodePositionInt(getUnkPosition())
        }
        outPacket.encodeInt(unknownInt3)
        outPacket.encodeInt(index) // v271 (0x140f147c0) reads a second int here
        outPacket.encodeInt(V272_RECORD_TAIL)
    }

    fun getOwner(): Char? = owner

    fun setOwner(owner: Char?) {
        this.owner = owner
    }

    fun getSkillId(): Int = skillId

    fun setSkillId(skillId: Int) {
        this.skillId = skillId
    }

    fun getSlv(): Int = slv

    fun setSlv(slv: Int) {
        this.slv = slv
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getDirection(): Short = direction

    fun setDirection(direction: Short) {
        this.direction = direction
    }

    fun getPosition(): Position? = position

    fun setPosition(position: Position?) {
        this.position = position
    }

    fun getDelay(): Int = delay

    fun setDelay(delay: Int) {
        this.delay = delay
    }

    // the Java accessor names are kept: Java callers use isFlip()/isCrystal()/isUnk()
    fun isFlip(): Boolean = flip

    fun setFlip(flip: Boolean) {
        this.flip = flip
    }

    fun isCrystal(): Boolean = isCrystal

    fun setCrystal(crystal: Boolean) {
        isCrystal = crystal
    }

    fun getCrystalPosition(): Position? = crystalPosition

    fun setCrystalPosition(crystalPosition: Position?) {
        this.crystalPosition = crystalPosition
    }

    fun isUnk(): Boolean = isUnk

    fun setUnk(unk: Boolean) {
        isUnk = unk
    }

    fun getUnkPosition(): Position? = unkPosition

    fun setUnkPosition(unkPosition: Position?) {
        this.unkPosition = unkPosition
    }

    companion object {
        /**
         * The int the v272 client reads after each shoot object (0x1410fb60d) and after the optional record before the
         * object list (0x1410fbeec); 271.5 had neither.
         */
        const val V272_RECORD_TAIL: Int = 0
    }
}
