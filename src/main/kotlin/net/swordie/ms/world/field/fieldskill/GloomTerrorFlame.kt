package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class GloomTerrorFlame(slv: Int, private val mobId: Int) : FieldSkill(FieldSkillID.GloomTerrorFlame, slv) {

    /** mobId: the tentacle holder the flames are worked out from (GMS: int mob, int 0). */
    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(mobId)
        outPacket.encodeInt(0)
    }
}
