package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class LocalLaserAttackByIntervalLaser(slv: Int) : FieldSkill(FieldSkillID.LocalLaserAttackByIntervalLaser, slv) {

    override fun encode(outPacket: OutPacket) {
        // Empty
    }
}
