package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/** Guardian Angel Slime: Magma Slimes thrown from the boss's hands (field skill 100023). */
class GuardianSlimeMagmaThrow(
    slv: Int,
    private val magmaId: Int,
    private val throwsXYV: Array<IntArray>,
) : FieldSkill(FieldSkillID.GuardianSlimeMagmaThrow, slv) {

    /** @param throwsXYV x, y, vx, vy per throw */
    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(magmaId)
        for (v in HEADER) {
            outPacket.encodeInt(v)
        }
        outPacket.encodeInt(throwsXYV.size)
        for (t in throwsXYV) {
            outPacket.encodeShort(t[0])
            outPacket.encodeShort(t[1])
            outPacket.encodeShort(t[2])
            outPacket.encodeShort(t[3])
            outPacket.encodeShort(THROW_TIME)
        }
    }

    companion object {
        // values GMS sends for this level
        private val HEADER = intArrayOf(1, 3000, 40, 240, 1440, 210)
        private const val THROW_TIME = 3000
    }
}
