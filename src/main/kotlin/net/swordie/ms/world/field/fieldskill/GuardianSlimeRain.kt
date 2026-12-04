package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/** Guardian Angel Slime: slime rain on the given points (field skill 100025). */
class GuardianSlimeRain(
    slv: Int,
    private val magmaId: Int,
    private val points: Array<IntArray>,
) : FieldSkill(FieldSkillID.GuardianSlimeRain, slv) {

    override fun encode(outPacket: OutPacket) {
        for (v in AREA) {
            outPacket.encodeInt(v)
        }
        outPacket.encodeInt(magmaId)
        for (v in TAIL) {
            outPacket.encodeInt(v)
        }
        outPacket.encodeByte(0)
        outPacket.encodeInt(points.size)
        for (p in points) {
            outPacket.encodeShort(p[0])
            outPacket.encodeShort(p[1])
        }
    }

    companion object {
        // lt -40,-16 rb 36,1 and delay 1440 match FieldSkill.img/100025; the rest is what GMS sends
        private val AREA = intArrayOf(-40, -16, 36, 1, 1440, 126, 53, 1)
        private val TAIL = intArrayOf(2, 1)
    }
}
