package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class CreationAreaWarning(slv: Int) : FieldSkill(FieldSkillID.CreationAreaWarning, slv) {

    override fun encode(outPacket: OutPacket) {
        // Empty
    }
}
