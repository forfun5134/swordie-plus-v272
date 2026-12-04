package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/**
 * Kaling's Vengeful Spirits (field skill 100029, client 0x142b865c0). Points are skipped while no monster of the
 * type's refMobID is in the map, then hit as that monster's attack. The serial is kept with each point.
 */
class KalingSpiritParade(
    slv: Int,
    private val serial: Int,
    private val startDelay: Int,
    private val types: Array<IntArray>,
    private val points: Array<IntArray>,
) : FieldSkill(FieldSkillID.KalingSpiritParade, slv) {

    /**
     * @param types  {lt.x, lt.y, rb.x, rb.y, delay, attackCount, refMobID, refMobAttack} per type
     * @param points {x, y, delay, type} per point
     */
    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(serial)
        outPacket.encodeInt(startDelay)
        outPacket.encodeInt(types.size)
        for (i in types.indices) {
            outPacket.encodeInt(i)
            for (v in types[i]) {
                outPacket.encodeInt(v)
            }
        }
        outPacket.encodeInt(points.size)
        for (p in points) {
            for (v in p) {
                outPacket.encodeInt(v)
            }
        }
    }
}
