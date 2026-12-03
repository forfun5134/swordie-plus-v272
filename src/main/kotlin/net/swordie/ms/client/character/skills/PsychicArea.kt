package net.swordie.ms.client.character.skills

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.Position

/**
 * A Kinesis psychic area, as the client's GW_PsychicArea struct reads it.
 *
 * The Java class had these as public fields and its callers assign and read them directly (JobSkillHandler,
 * UserLocal, FieldPacket), so they stay fields rather than Kotlin properties with accessors.
 */
class PsychicArea {

    @JvmField
    var action: Int = 0
    @JvmField
    var actionSpeed: Int = 0
    @JvmField
    var localPsychicAreaKey: Int = 0
    @JvmField
    var skillID: Int = 0
    @JvmField
    var slv: Short = 0
    @JvmField
    var duration: Int = 0
    @JvmField
    var isLeft: Boolean = false
    @JvmField
    var skeletonFilePathIdx: Short = 0
    @JvmField
    var skeletonAniIdx: Short = 0
    @JvmField
    var skeletonLoop: Short = 0
    @JvmField
    var start: Position? = null
    @JvmField
    var psychicAreaKey: Int = 0
    @JvmField
    var time: Int = 0
    @JvmField
    var success: Boolean = true

    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(success)
        outPacket.encodeInt(localPsychicAreaKey)
        outPacket.encodeInt(time)
        outPacket.encodeInt(skillID)
        outPacket.encodeShort(slv.toInt())
        outPacket.encodeInt(duration)
        outPacket.encodeByte(isLeft)
        outPacket.encodeShort(skeletonFilePathIdx.toInt())
        outPacket.encodeShort(skeletonAniIdx.toInt())
        outPacket.encodeShort(skeletonLoop.toInt())
        outPacket.encodePositionInt(start)
    }
}
