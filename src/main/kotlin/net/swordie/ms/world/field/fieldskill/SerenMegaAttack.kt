package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/**
 * Chosen Seren's Ray of Light (field skill 100024, v271 decoder 0x14314b6e0): a row of rays, one of them the safe
 * one. If a ray touches anyone, every client plays the white-out and takes refMob's attack.
 */
class SerenMegaAttack(
    slv: Int,
    private val rays: Int,
    private val safeRay: Int,
    private val delay: Int,
    private val whiteOut: Int,
    private val refMob: Int,
    private val attackMobs: IntArray,
) : FieldSkill(FieldSkillID.SerenMegaAttack, slv) {

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(rays)
        outPacket.encodeInt(safeRay)
        outPacket.encodeInt(delay)
        outPacket.encodeInt(whiteOut)
        outPacket.encodeInt(0)
        outPacket.encodeInt(refMob)
        outPacket.encodeInt(0) // refMobAttack
        outPacket.encodeInt(1) // attackMobAction
        outPacket.encodeInt(attackMobs.size)
        for (mob in attackMobs) {
            outPacket.encodeInt(mob)
        }
    }
}
